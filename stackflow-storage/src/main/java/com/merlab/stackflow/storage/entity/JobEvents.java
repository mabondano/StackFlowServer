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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * Table {@code job_events} (D2.1, DISENO_CLASES_REST §3.7, called {@code JobEventEntity} there): the progress messages of
 * the jobs, {@code seq} unique per job. Events are only added, never changed.
 */
@Entity
@Table(name = "job_events")
public class JobEvents implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", referencedColumnName = "id", updatable = false)
    private JobQueue job;

    @Column(name = "seq", updatable = false)
    private long seq;

    @Basic(optional = false)
    @NotNull
    @Column(name = "ts", updatable = false)
    private Instant ts;

    @Size(max = 128)
    @Column(name = "node", updatable = false)
    private String node;

    @Size(max = 32)
    @Column(name = "status", updatable = false)
    private String status;

    @Size(max = 2048)
    @Column(name = "message", updatable = false)
    private String message;

    public JobEvents() {
    }

    public JobEvents(JobQueue job, long seq, Instant ts, String node, String status, String message) {
        this.job = job;
        this.seq = seq;
        this.ts = ts;
        this.node = node;
        this.status = status;
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public JobQueue getJob() {
        return job;
    }

    public long getSeq() {
        return seq;
    }

    public Instant getTs() {
        return ts;
    }

    public String getNode() {
        return node;
    }

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof JobEvents that && id != null && id.equals(that.id);
    }

    @Override
    public String toString() {
        return "JobEvents[id=" + id + ", seq=" + seq + ", status=" + status + "]";
    }
}
