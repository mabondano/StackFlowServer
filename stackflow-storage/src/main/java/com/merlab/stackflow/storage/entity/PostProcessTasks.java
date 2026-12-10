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
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/** Table {@code post_process_tasks} (D6.1): follow-up jobs that wait for the end of another job. */
@Entity
@Table(name = "post_process_tasks")
public class PostProcessTasks implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    /** The parent job. */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", referencedColumnName = "id", updatable = false)
    private JobQueue job;

    /** Type of the follow-up job. */
    @Column(name = "type", updatable = false)
    private String type;

    /** Payload of the follow-up job, JSON. */
    @Column(name = "params", updatable = false)
    private String params;

    @Column(name = "on_status", updatable = false)
    private String onStatus;

    @Column(name = "status")
    private String status;

    @Column(name = "started_job_id")
    private String startedJobId;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    public PostProcessTasks() {
    }

    public PostProcessTasks(JobQueue job, String type, String params, String onStatus, String status,
            Instant createdAt) {
        this.job = job;
        this.type = type;
        this.params = params;
        this.onStatus = onStatus;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public JobQueue getJob() {
        return job;
    }

    public String getType() {
        return type;
    }

    public String getParams() {
        return params;
    }

    public String getOnStatus() {
        return onStatus;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStartedJobId() {
        return startedJobId;
    }

    public void setStartedJobId(String startedJobId) {
        this.startedJobId = startedJobId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PostProcessTasks that && id != null && id.equals(that.id);
    }

    @Override
    public String toString() {
        return "PostProcessTasks[id=" + id + ", type=" + type + ", status=" + status + "]";
    }
}
