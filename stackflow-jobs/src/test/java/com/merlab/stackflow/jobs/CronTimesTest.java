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
package com.merlab.stackflow.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** {@link CronTimes} (D6.2). */
class CronTimesTest {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    private static Instant berlin(String local) {
        return LocalDateTime.parse(local).atZone(BERLIN).toInstant();
    }

    /** 11.12.2026 is a Friday. */
    @ParameterizedTest
    @CsvSource({
        "0 8 * * *,    2026-12-11T07:59:30, 2026-12-11T08:00",
        "0 8 * * *,    2026-12-11T08:00,    2026-12-12T08:00",
        "0 6 * * 1-5,  2026-12-11T09:00,    2026-12-14T06:00",
        "0 6 * * MON,  2026-12-11T09:00,    2026-12-14T06:00",
        "0 6 * * 0,    2026-12-11T09:00,    2026-12-13T06:00",
        "0 6 * * 7,    2026-12-11T09:00,    2026-12-13T06:00",
        "*/15 * * * *, 2026-12-11T09:01,    2026-12-11T09:15",
        "30 2 1 * *,   2026-12-11T09:00,    2027-01-01T02:30",
        "0 0 29 2 *,   2026-12-11T09:00,    2028-02-29T00:00"})
    void nextTime(String cron, String after, String expected) {
        assertEquals(berlin(expected), CronTimes.parse(cron, BERLIN).next(berlin(after)).orElseThrow());
    }

    /** 08:00 stays 08:00 in summer and in winter. */
    @Test
    void theHourIsLocalTime() {
        CronTimes times = CronTimes.parse("0 8 * * *", BERLIN);
        assertEquals(Instant.parse("2027-01-10T07:00:00Z"), times.next(Instant.parse("2027-01-10T00:00:00Z")).orElseThrow());
        assertEquals(Instant.parse("2027-07-10T06:00:00Z"), times.next(Instant.parse("2027-07-10T00:00:00Z")).orElseThrow());
    }

    /** On 28.03.2027 there is no 02:30, so it does not fire that day; on 31.10.2027 there are two, and it fires once. */
    @Test
    void clockChange() {
        CronTimes times = CronTimes.parse("30 2 * * *", BERLIN);
        assertEquals(berlin("2027-03-29T02:30"), times.next(berlin("2027-03-27T02:30")).orElseThrow());
        Instant october = times.next(berlin("2027-10-30T02:30")).orElseThrow();
        assertEquals(berlin("2027-10-31T02:30"), october);
        assertEquals(berlin("2027-11-01T02:30"), times.next(october).orElseThrow());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "hello", "60 * * * *", "0 24 * * *", "0 0 32 * *", "0 0 * 13 *", "0 0 * * 9", "* * * *",
        "* * * * * *", "@daily", "5-1 * * * *", "0 0 30 2 *"})
    void wrongValuesAreRefused(String cron) {
        ErrorDetail detail = assertThrows(ValidationFailedException.class, () -> CronTimes.parse(cron, BERLIN))
                .details().getFirst();
        assertEquals("cron", detail.field());
        assertFalse(detail.message().isBlank());
    }
}
