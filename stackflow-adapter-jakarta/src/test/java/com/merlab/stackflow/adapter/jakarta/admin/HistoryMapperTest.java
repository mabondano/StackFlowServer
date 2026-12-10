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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.contract.admin.HistoryDTO;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.storage.dao.HistoryFilter;
import com.merlab.stackflow.storage.entity.History;
import com.merlab.stackflow.storage.entity.Users;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** {@link HistoryMapper} (C5.4). */
class HistoryMapperTest {

    @Test
    void theParametersBecomeAFilter() {
        assertEquals(new HistoryFilter("PROJECT", "grace", Instant.parse("2026-12-10T00:00:00Z"),
                Instant.parse("2026-12-10T22:00:00Z")),
                HistoryMapper.toFilter("PROJECT", " grace ", "2026-12-10T00:00:00Z", "2026-12-11T00:00:00+02:00"));
        assertEquals(new HistoryFilter(null, null, null, null), HistoryMapper.toFilter(null, "", " ", null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"yesterday", "2026-12-10", "2026-13-01T00:00:00Z", "+12026-12-10T00:00:00Z"})
    void aBadTimeNamesItsParameter(String value) {
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> HistoryMapper.toFilter(null, null, null, value));
        assertEquals("to", e.details().get(0).field());
    }

    private static History entry(Users user) {
        History entry = new History(user, "grace", "PROJECT", 4L, "CREATE", "project Audio filters created");
        entry.setId(40L);
        entry.setDate(Instant.parse("2026-12-10T17:05:44Z"));
        return entry;
    }

    @Test
    void anEntryBecomesItsDto() {
        assertEquals(new HistoryDTO(40, 6L, "grace", "PROJECT", 4L, "CREATE", "project Audio filters created",
                "2026-12-10T17:05:44Z"), HistoryMapper.toDTO(entry(new Users(6L, "grace", "grace@merlab.local", "hash"))));
        HistoryDTO ofDeletedUser = HistoryMapper.toDTO(entry(null));
        assertNull(ofDeletedUser.userId());
        assertEquals("grace", ofDeletedUser.username());
    }
}
