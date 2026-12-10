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
package com.merlab.stackflow.storage.dao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.PostProcessTask;
import com.merlab.stackflow.domain.job.Schedule;
import com.merlab.stackflow.storage.entity.JobEvents;
import com.merlab.stackflow.storage.entity.JobQueue;
import com.merlab.stackflow.storage.entity.PostProcessTasks;
import com.merlab.stackflow.storage.entity.Schedules;
import com.merlab.stackflow.storage.entity.Users;
import java.util.Map;

/** Entities of the job tables ↔ classes of {@code domain.job} (D2.2). */
final class JobEntityMapper {

    /** Own mapper: the one of the REST API leaves out {@code null}, but a payload must come back as it was. */
    private static final ObjectMapper JSON = JsonMapper.builder()
            .findAndAddModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    private static final TypeReference<Map<String, Object>> OBJECT = new TypeReference<>() {
    };

    /** {@code schedules.status} of a schedule that is not paused. */
    static final String ACTIVE = "ACTIVE";

    private JobEntityMapper() {
    }

    /** @param owner the stored user of {@code createdBy}, or {@code null} */
    static JobQueue toEntity(Job job, Users owner) {
        JobQueue entity = new JobQueue();
        entity.setId(job.id().toString());
        entity.setType(job.type().name());
        entity.setStatus(job.status().name());
        entity.setPayloadJson(write(job.payload()));
        entity.setEngineRunId(job.engineRunId());
        entity.setCorrelationId(cut(job.correlationId(), 64));
        entity.setCreatedBy(owner);
        entity.setCreatedAt(job.createdAt());
        entity.setStartedAt(job.startedAt());
        entity.setFinishedAt(job.finishedAt());
        return entity;
    }

    static Job toDomain(JobQueue entity) {
        return new Job(JobId.parse(entity.getId()), JobType.valueOf(entity.getType()),
                JobStatus.valueOf(entity.getStatus()), payload(entity.getPayloadJson()), entity.getEngineRunId(),
                entity.getCorrelationId(), entity.getCreatedBy() == null ? null : entity.getCreatedBy().getUsername(),
                entity.getCreatedAt(), entity.getStartedAt(), entity.getFinishedAt());
    }

    static JobEvents toEntity(JobQueue job, long sequence, JobEvent event) {
        return new JobEvents(job, sequence, event.timestamp(), cut(event.node(), 128), cut(event.status(), 32),
                cut(event.message(), 2048));
    }

    static JobEvent toDomain(JobEvents entity) {
        return new JobEvent(entity.getSeq(), entity.getTs(), entity.getNode(), entity.getStatus(), entity.getMessage());
    }

    static PostProcessTask toDomain(PostProcessTasks entity) {
        Map<String, Object> payload = payload(entity.getParams());
        return new PostProcessTask(entity.getId(), JobId.parse(entity.getJob().getId()),
                JobType.valueOf(entity.getType()), payload == null ? Map.of() : payload,
                JobStatus.valueOf(entity.getOnStatus()), PostProcessTask.State.valueOf(entity.getStatus()),
                entity.getStartedJobId() == null ? null : JobId.parse(entity.getStartedJobId()), entity.getCreatedAt());
    }

    static Schedule toDomain(Schedules entity) {
        return new Schedule(entity.getId(), entity.getDescription(), entity.getCronExpression(),
                JobType.valueOf(entity.getJobType()), payload(entity.getPayloadJson()),
                ACTIVE.equals(entity.getStatus()), entity.getUser() == null ? null : entity.getUser().getUsername(),
                entity.getJobId() == null ? null : JobId.parse(entity.getJobId()), entity.getLastRunAt(),
                entity.getNextRunAt(), entity.getCreatedAt());
    }

    static void copy(Schedule schedule, Schedules entity) {
        entity.setDescription(schedule.name());
        entity.setCronExpression(schedule.cron());
        entity.setJobType(schedule.jobType().name());
        entity.setPayloadJson(write(schedule.payload()));
        entity.setStatus(status(schedule));
        entity.setJobId(schedule.lastJobId() == null ? null : schedule.lastJobId().toString());
        entity.setLastRunAt(schedule.lastFireAt());
        entity.setNextRunAt(schedule.nextFireAt());
    }

    static String status(Schedule schedule) {
        return schedule.enabled() ? ACTIVE : "PAUSED";
    }

    static String write(Object value) {
        try {
            return value == null ? null : JSON.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Not possible as JSON: " + value.getClass().getName(), e);
        }
    }

    static Object read(String json) {
        return json == null ? null : read(json, new TypeReference<Object>() {
        });
    }

    static String cut(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }

    private static Map<String, Object> payload(String json) {
        return json == null ? null : read(json, OBJECT);
    }

    private static <T> T read(String json, TypeReference<T> type) {
        try {
            return JSON.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("The database holds invalid JSON for a job", e);
        }
    }
}
