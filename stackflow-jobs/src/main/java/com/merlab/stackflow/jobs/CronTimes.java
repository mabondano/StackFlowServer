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

import com.cronutils.model.CronType;
import com.cronutils.model.definition.CronDefinitionBuilder;
import com.cronutils.model.time.ExecutionTime;
import com.cronutils.parser.CronParser;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/**
 * The times of a cron expression with the five Unix fields (D6.2): {@code minute hour day-of-month month day-of-week}, for
 * example {@code 0 8 * * *}, every day at 08:00.
 *
 * <p>A time that does not exist on the day the clocks go forward (02:00 to 02:59) is left out on that day.</p>
 */
public final class CronTimes {

    private static final CronParser PARSER = new CronParser(CronDefinitionBuilder.instanceDefinitionFor(CronType.UNIX));

    private final ExecutionTime times;
    private final ZoneId zone;

    private CronTimes(ExecutionTime times, ZoneId zone) {
        this.times = times;
        this.zone = zone;
    }

    /**
     * @param cron the expression
     * @param zone the hours are meant in this time zone
     * @throws ValidationFailedException (400, field {@code cron}) a wrong value, or a date that never comes, like 30 February
     */
    public static CronTimes parse(String cron, ZoneId zone) {
        CronTimes result;
        try {
            result = new CronTimes(ExecutionTime.forCron(PARSER.parse(cron).validate()), zone);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw wrong(e.getMessage());
        }
        if (result.next(Instant.now()).isEmpty()) {
            throw wrong("this date never comes");
        }
        return result;
    }

    /** The first time after {@code after}, never {@code after} itself. */
    public Optional<Instant> next(Instant after) {
        return times.nextExecution(after.atZone(zone)).map(time -> time.toInstant());
    }

    private static ValidationFailedException wrong(String reason) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("cron", reason)));
    }
}
