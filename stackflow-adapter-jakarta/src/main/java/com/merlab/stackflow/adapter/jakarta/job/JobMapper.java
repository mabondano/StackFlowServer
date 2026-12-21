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
package com.merlab.stackflow.adapter.jakarta.job;

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobEventDTO;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import com.merlab.stackflow.contract.job.JobResultDTO;
import com.merlab.stackflow.contract.job.PostProcessTaskDTO;
import com.merlab.stackflow.contract.job.ScheduleDTO;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.PostProcessTask;
import com.merlab.stackflow.domain.job.Schedule;
import com.merlab.stackflow.jobs.ScheduleService;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** {@code /jobs} (D4.2) and {@code /schedules} (D6.4): parameters → domain, {@code domain.job} → DTOs. Pure Java (R8). */
public final class JobMapper {

    private JobMapper() {
    }

    /** @throws NotFoundException (404) if the text is no job id: there is no such job either */
    public static JobId toId(String text) {
        try {
            return JobId.parse(text.trim());
        } catch (IllegalArgumentException e) {
            throw new NotFoundException("Job not found: " + text);
        }
    }

    /**
     * An empty parameter does not filter (Swagger UI may send one).
     *
     * @throws ValidationFailedException (400) if {@code type} or {@code status} is unknown
     */
    public static JobQuery toQuery(String type, String status, String correlationId, int offset, int limit) {
        return new JobQuery(value(JobType.class, "type", type), value(JobStatus.class, "status", status), null,
                correlationId == null || correlationId.isBlank() ? null : correlationId.trim(), offset,
                limit);
    }

    public static JobDTO toDTO(Job job) {
        return new JobDTO(job.id().toString(), job.type().name(), job.status().name(), text(job.createdAt()),
                text(job.startedAt()), text(job.finishedAt()), job.correlationId());
    }

    public static List<JobDTO> toDTOs(List<Job> jobs) {
        return jobs.stream().map(JobMapper::toDTO).toList();
    }

    /** @param after the sequence the client has asked with; it stays if there is nothing new */
    public static JobEventsDTO toEventsDTO(Job job, long after, List<JobEvent> events) {
        long next = events.isEmpty() ? after : events.get(events.size() - 1).sequence();
        return new JobEventsDTO(job.id().toString(), job.status().name(), next,
                events.stream().map(JobMapper::toEventDTO).toList());
    }

    /** @param result of a finished job; {@code null} if it was cancelled */
    public static JobResultDTO toResultDTO(Job job, JobResult result) {
        boolean failed = result != null && !result.success();
        return new JobResultDTO(job.id().toString(), job.type().name(), job.status().name(),
                result == null ? null : result.value(), failed ? toErrorDTO(job, result) : null, text(job.finishedAt()));
    }

    public static PostProcessTaskDTO toDTO(PostProcessTask task) {
        return new PostProcessTaskDTO(task.id(), task.jobType().name(), task.payload(), task.onStatus().name(),
                task.state().name(), task.startedJobId() == null ? null : task.startedJobId().toString(),
                text(task.createdAt()));
    }

    public static ScheduleDTO toDTO(Schedule schedule) {
        return new ScheduleDTO(schedule.id(), schedule.name(), schedule.cron(), schedule.jobType().name(),
                schedule.payload(), schedule.enabled(), text(schedule.lastFireAt()), text(schedule.nextFireAt()));
    }

    /** @param body already validated; the fields that only the server sets are ignored */
    public static ScheduleService.Settings toSettings(ScheduleDTO body) {
        return new ScheduleService.Settings(body.name(), body.cron(), JobType.valueOf(body.jobType()), body.payload(),
                body.active());
    }

    private static JobEventDTO toEventDTO(JobEvent event) {
        return new JobEventDTO(event.sequence(), text(event.timestamp()), event.node(), event.status(), event.message());
    }

    /** The HTTP status is the one a direct call would have had; 500 for codes that only jobs have. */
    private static ErrorDTO toErrorDTO(Job job, JobResult failure) {
        return toErrorDTO(failure.errorCode(), failure.errorMessage(), job.correlationId());
    }

    /** Why a job or a run of a scenario failed. */
    public static ErrorDTO toErrorDTO(String errorCode, String errorMessage, String correlationId) {
        int status = Arrays.stream(ErrorCode.values()).filter(code -> code.name().equals(errorCode))
                .findFirst().orElse(ErrorCode.INTERNAL_ERROR).httpStatus();
        String message = errorMessage == null || errorMessage.isBlank() ? errorCode : errorMessage;
        return new ErrorDTO(errorCode, status, message, correlationId, List.of());
    }

    private static <E extends Enum<E>> E value(Class<E> type, String field, String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return Arrays.stream(type.getEnumConstants()).filter(value -> value.name().equals(text.trim())).findFirst()
                .orElseThrow(() -> new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field,
                        "must be one of " + Arrays.stream(type.getEnumConstants()).map(Enum::name)
                                .collect(Collectors.joining(", "))))));
    }

    private static String text(Instant time) {
        return time == null ? null : time.toString();
    }
}
