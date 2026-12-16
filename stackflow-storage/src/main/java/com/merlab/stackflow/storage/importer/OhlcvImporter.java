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
package com.merlab.stackflow.storage.importer;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Trading candles from a CSV file (F3.3): {@code time, open, high, low, close} and, if the file has it,
 * {@code volume}, as a dataset with these columns. The time becomes milliseconds since 1970 (UTC): ISO-8601, a date,
 * {@code yyyy-MM-dd HH:mm[:ss]}, or a number of seconds or milliseconds. Options: {@code delimiter} as in CSV and
 * {@code timeColumn} (default: the column named time, timestamp, date or datetime). Names are found in any case.
 */
public class OhlcvImporter implements FileImporter {

    static final String TIME_COLUMN = "timeColumn";

    private static final List<String> PRICES = List.of("open", "high", "low", "close");
    private static final List<String> TIME_NAMES = List.of("time", "timestamp", "date", "datetime");
    private static final DateTimeFormatter SPACE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm[:ss][.SSS]");
    /** Below this a number is seconds, above it milliseconds (the year 5138 in seconds, 1973 in milliseconds). */
    private static final double SECONDS = 1e11;

    @Override
    public boolean supports(ImportFormat format) {
        return format == ImportFormat.OHLCV_CSV;
    }

    @Override
    public Set<String> options() {
        return Set.of(CsvImporter.DELIMITER, TIME_COLUMN);
    }

    @Override
    public StackElement read(InputStream content, ElementType target, Map<String, Object> options)
            throws IOException {
        if (target != ElementType.DATASET) {
            throw new ValidationFailedException("OHLCV candles become a dataset, not a " + target);
        }
        CsvImporter.RawCsv csv = CsvImporter.RawCsv.read(content, options);
        Map<String, Integer> at = new HashMap<>();
        for (int c = 0; c < csv.header().size(); c++) {
            at.putIfAbsent(csv.header().get(c).toLowerCase(Locale.ROOT), c);
        }
        String timeName = ImportOptions.text(options, TIME_COLUMN, null);
        Integer time = timeName != null ? at.get(timeName.toLowerCase(Locale.ROOT))
                : TIME_NAMES.stream().map(at::get).filter(c -> c != null).findFirst().orElse(null);
        if (time == null) {
            throw ImportOptions.invalid("options." + TIME_COLUMN, "no time column " + (timeName == null
                    ? "(time, timestamp, date or datetime)" : timeName) + " in " + csv.header());
        }
        List<String> columns = new ArrayList<>(List.of("time"));
        List<Integer> sources = new ArrayList<>(List.of(time));
        for (String price : PRICES) {
            Integer c = at.get(price);
            if (c == null) {
                throw new ValidationFailedException("The file has no column " + price + "; it has " + csv.header());
            }
            columns.add(price);
            sources.add(c);
        }
        if (at.containsKey("volume")) {
            columns.add("volume");
            sources.add(at.get("volume"));
        }
        List<List<Double>> rows = new ArrayList<>(csv.rows().size());
        for (int r = 0; r < csv.rows().size(); r++) {
            List<String> cells = csv.rows().get(r);
            List<Double> row = new ArrayList<>(columns.size());
            row.add(millis(cells.get(time), csv.lines().get(r)));
            for (int c = 1; c < columns.size(); c++) {
                row.add(Table.number(cells.get(sources.get(c)), csv.lines().get(r), columns.get(c)));
            }
            rows.add(row);
        }
        StackElement dataset = new Table(columns, rows).as(ElementType.DATASET, Map.of());
        Map<String, Object> meta = new HashMap<>(dataset.meta());
        meta.put("timeUnit", "ms");
        return new StackElement(ElementType.DATASET, null, dataset.value(), meta);
    }

    /** The time of a candle in milliseconds since 1970, UTC. */
    public static double millis(String text, int line) {
        String value = text.strip();
        try {
            double number = Double.parseDouble(value);
            return number < SECONDS ? number * 1000 : number;
        } catch (NumberFormatException ex) {
            // a date and time
        }
        try {
            if (value.endsWith("Z") || value.matches(".*[+-]\\d\\d:?\\d\\d$")) {
                return OffsetDateTime.parse(value).toInstant().toEpochMilli();
            }
            if (value.length() == 10) {
                return LocalDate.parse(value).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli();
            }
            LocalDateTime local = value.indexOf('T') > 0 ? LocalDateTime.parse(value) : LocalDateTime.parse(value, SPACE);
            return local.toInstant(ZoneOffset.UTC).toEpochMilli();
        } catch (DateTimeParseException ex) {
            throw new ValidationFailedException("Line " + line + ": the time '" + text + "' is neither ISO-8601, "
                    + "yyyy-MM-dd HH:mm:ss, a date, nor seconds or milliseconds since 1970");
        }
    }
}
