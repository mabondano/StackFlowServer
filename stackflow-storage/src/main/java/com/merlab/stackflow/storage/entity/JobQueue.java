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
package com.merlab.stackflow.storage.entity;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * Table {@code job_queue} (D2.1, DISENO_CLASES_REST §3.7, called {@code JobEntity} there): the jobs, waiting, running and
 * finished.
 *
 * <p>Changes from v1: the id is a UUID that the application sets; {@code payload} is {@code payloadJson} and {@code userId}
 * is {@code createdBy}; the columns of the job system are new ({@code V002}, {@code V008}).</p>
 */
@Entity
@Table(name = "job_queue")
public class JobQueue implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Basic(optional = false)
    @NotNull
    @Size(min = 36, max = 36)
    @Column(name = "id")
    private String id;

    @Basic(optional = false)
    @NotNull
    @Size(max = 32)
    @Column(name = "type", updatable = false)
    private String type;

    @Basic(optional = false)
    @NotNull
    @Size(max = 16)
    @Column(name = "status")
    private String status;

    @Column(name = "payload_json", length = Integer.MAX_VALUE, updatable = false)
    private String payloadJson;

    @Column(name = "result_json", length = Integer.MAX_VALUE)
    private String resultJson;

    @Size(max = 64)
    @Column(name = "error_code")
    private String errorCode;

    @Size(max = 1024)
    @Column(name = "error_message")
    private String errorMessage;

    @Size(max = 64)
    @Column(name = "engine_run_id")
    private String engineRunId;

    @Size(max = 64)
    @Column(name = "correlation_id", updatable = false)
    private String correlationId;

    /** {@code null} if the server created the job, or if the user was deleted since ({@code V009}). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", referencedColumnName = "id", updatable = false)
    private Users createdBy;

    @Basic(optional = false)
    @NotNull
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    /** Two threads never change the same job at once: the second one gets an {@code OptimisticLockException}. */
    @Version
    @Column(name = "version")
    private long version;

    /** Sequence of the last event; only the DAO changes it, with one atomic {@code UPDATE} (D2.2). */
    @Column(name = "event_seq", insertable = false, updatable = false)
    private long eventSeq;

    // columns of v1, optional

    @Size(max = 100)
    @Column(name = "entity_type")
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "priority")
    private Integer priority = 0;

    public JobQueue() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public void setPayloadJson(String payloadJson) {
        this.payloadJson = payloadJson;
    }

    public String getResultJson() {
        return resultJson;
    }

    public void setResultJson(String resultJson) {
        this.resultJson = resultJson;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getEngineRunId() {
        return engineRunId;
    }

    public void setEngineRunId(String engineRunId) {
        this.engineRunId = engineRunId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public Users getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Users createdBy) {
        this.createdBy = createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(Instant finishedAt) {
        this.finishedAt = finishedAt;
    }

    public long getVersion() {
        return version;
    }

    public long getEventSeq() {
        return eventSeq;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public void setEntityId(Long entityId) {
        this.entityId = entityId;
    }

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer priority) {
        this.priority = priority;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof JobQueue that && id != null && id.equals(that.id);
    }

    /** Without payload and result, which may be large or private. */
    @Override
    public String toString() {
        return "JobQueue[id=" + id + ", type=" + type + ", status=" + status + "]";
    }
}
