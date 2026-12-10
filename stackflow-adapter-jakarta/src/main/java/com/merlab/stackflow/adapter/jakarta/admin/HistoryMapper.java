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
package com.merlab.stackflow.adapter.jakarta.admin;

import com.merlab.stackflow.contract.admin.HistoryDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.storage.dao.HistoryFilter;
import com.merlab.stackflow.storage.entity.History;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

/** {@code /history} (C5.4): query parameters → {@link HistoryFilter}, {@link History} → {@link HistoryDTO}. Pure Java (R8). */
public final class HistoryMapper {

    private HistoryMapper() {
    }

    /**
     * An empty parameter does not filter (Swagger UI may send one).
     *
     * @throws ValidationFailedException (400) if {@code from} or {@code to} is not a time
     */
    public static HistoryFilter toFilter(String entity, String user, String from, String to) {
        return new HistoryFilter(text(entity), text(user), time("from", text(from)), time("to", text(to)));
    }

    public static HistoryDTO toDTO(History entry) {
        return new HistoryDTO(entry.getId(), entry.getUser() == null ? null : entry.getUser().getId(),
                entry.getUsername(), entry.getEntityType(), entry.getEntityId(), entry.getAction(),
                entry.getDescription(), entry.getDate() == null ? null : entry.getDate().toString());
    }

    public static List<HistoryDTO> toDTOs(List<History> entries) {
        return entries.stream().map(HistoryMapper::toDTO).toList();
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static Instant time(String field, String value) {
        if (value == null) {
            return null;
        }
        try {
            OffsetDateTime time = OffsetDateTime.parse(value);
            if (time.getYear() >= 1 && time.getYear() <= 9999) { // the years a database query can hold
                return time.toInstant();
            }
        } catch (DateTimeException e) {
            // same answer as for a year out of range
        }
        throw new ValidationFailedException("Request is invalid",
                List.of(new ErrorDetail(field, "must be an ISO-8601 time such as 2026-12-10T00:00:00Z")));
    }
}
