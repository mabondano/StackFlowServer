/*
 * Copyright 2026 Merly Abondano
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.merlab.stackflow.application.data;

import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.storage.data.DataManagerService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/** {@link QueryImportService} with plain JDBC (F4.4). */
@ApplicationScoped
public class QueryImportServiceBean implements QueryImportService {

    /** Rows the driver brings in one go. */
    static final int CHUNK = 1_000;

    private final DbConnectionService connections;
    private final DataManagerService data;

    @Inject
    public QueryImportServiceBean(DbConnectionService connections, DataManagerService data) {
        this.connections = connections;
        this.data = data;
    }

    @Override
    public String run(String username, boolean admin, long connectionId, String query, String datasetName,
            int maxRows, BooleanSupplier cancelled) {
        if (query == null || !query.matches(READ_QUERY)) {
            throw new ValidationFailedException("Only a query that starts with SELECT or WITH can import data");
        }
        if (maxRows < 1 || maxRows > MAX_ROWS) {
            throw new ValidationFailedException("maxRows must be between 1 and " + MAX_ROWS);
        }
        List<String> columns = new ArrayList<>();
        List<List<Double>> rows = new ArrayList<>();
        try (Connection connection = connections.open(username, admin, connectionId);
                Statement statement = connection.createStatement(ResultSet.TYPE_FORWARD_ONLY,
                        ResultSet.CONCUR_READ_ONLY)) {
            statement.setQueryTimeout(QUERY_SECONDS);
            statement.setMaxRows(maxRows);
            statement.setFetchSize(CHUNK);
            try (ResultSet result = statement.executeQuery(query)) {
                ResultSetMetaData meta = result.getMetaData();
                for (int c = 1; c <= meta.getColumnCount(); c++) {
                    columns.add(meta.getColumnLabel(c));
                }
                while (result.next()) {
                    if (rows.size() % CHUNK == 0 && cancelled.getAsBoolean()) {
                        throw new CancellationException("The import was cancelled after " + rows.size() + " rows");
                    }
                    List<Double> row = new ArrayList<>(columns.size());
                    for (int c = 1; c <= columns.size(); c++) {
                        row.add(number(result.getObject(c), rows.size() + 1, columns.get(c - 1)));
                    }
                    rows.add(row);
                }
            } finally {
                connection.rollback(); // read only: there is nothing to keep
            }
        } catch (SQLException ex) {
            throw new UnprocessableResultException("The database refused the query: " + ex.getMessage(), null);
        }
        if (rows.isEmpty()) {
            throw new UnprocessableResultException("The query gave no rows; no dataset was made", null);
        }
        List<List<Double>> targets = rows.stream().map(row -> List.<Double>of()).toList();
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("columns", columns);
        meta.put("origin", "DB");
        meta.put("format", "SQL");
        meta.put("connectionId", connectionId);
        return data.save(username, new StackElement(ElementType.DATASET, null,
                Map.of("inputs", rows, "targets", targets), meta), "dataset:" + datasetName);
    }

    /** One value of the database as a number. */
    static double number(Object value, int row, String column) {
        return switch (value) {
            case null -> Double.NaN;
            case Number number -> number.doubleValue();
            case Boolean bool -> bool ? 1 : 0;
            case java.sql.Timestamp time -> time.getTime();
            case java.sql.Date date -> date.toLocalDate().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli();
            case java.sql.Time time -> time.toLocalTime().toNanoOfDay() / 1_000_000.0;
            case LocalDateTime time -> time.toInstant(ZoneOffset.UTC).toEpochMilli();
            case LocalDate date -> date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli();
            case LocalTime time -> time.toNanoOfDay() / 1_000_000.0;
            case OffsetDateTime time -> time.toInstant().toEpochMilli();
            case String text -> parse(text, row, column);
            default -> throw new UnprocessableResultException("Row " + row + ", column " + column + " is a "
                    + value.getClass().getSimpleName() + ", not a number; choose numeric columns in the query", null);
        };
    }

    private static double parse(String text, int row, String column) {
        try {
            return Double.parseDouble(text.strip());
        } catch (NumberFormatException ex) {
            throw new UnprocessableResultException("Row " + row + ", column " + column + " is text, not a number: '"
                    + (text.length() > 40 ? text.substring(0, 40) + "…" : text) + "'; choose numeric columns in the "
                    + "query", null);
        }
    }
}
