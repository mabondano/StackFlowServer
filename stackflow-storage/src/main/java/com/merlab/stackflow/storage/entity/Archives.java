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

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;

/**
 * Table {@code archives} (G5.1, V018): how a scenario or a use case was before a change. Exactly one of
 * {@code scenarioId} and {@code useCaseId} is set; the database deletes the row together with that object.
 */
@Entity
@Table(name = "archives")
@NamedQueries({
    @NamedQuery(name = "Archives.find", query = "SELECT new Archives(a.id, a.scenarioId, a.useCaseId, a.version, "
            + "a.description, a.sizeBytes, a.userId, a.createdAt) FROM Archives a "
            + "WHERE a.scenarioId = :scenario OR a.useCaseId = :useCase ORDER BY a.version DESC"),
    @NamedQuery(name = "Archives.count",
            query = "SELECT COUNT(a) FROM Archives a WHERE a.scenarioId = :scenario OR a.useCaseId = :useCase"),
    @NamedQuery(name = "Archives.last",
            query = "SELECT MAX(a.version) FROM Archives a WHERE a.scenarioId = :scenario OR a.useCaseId = :useCase"),
    @NamedQuery(name = "Archives.prune", query = "DELETE FROM Archives a "
            + "WHERE (a.scenarioId = :scenario OR a.useCaseId = :useCase) AND a.version <= :version")})
public class Archives implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "scenario_id", updatable = false)
    private Long scenarioId;

    @Column(name = "use_case_id", updatable = false)
    private Long useCaseId;

    /** From 1 for each object; a deleted one is not used again. */
    @Column(name = "version", updatable = false)
    private int version;

    @Column(name = "description", updatable = false)
    private String description;

    /** The object in JSON; {@code null} in a list. */
    @Column(name = "content", updatable = false, length = Integer.MAX_VALUE)
    private String content;

    @Column(name = "size_bytes", updatable = false)
    private long sizeBytes;

    /** Who changed it; {@code null} after the user was deleted. */
    @Column(name = "user_id", updatable = false)
    private Long userId;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected Archives() {
    }

    /** A new one. */
    public Archives(Long scenarioId, Long useCaseId, int version, String description, String content, long sizeBytes,
            Long userId, Instant createdAt) {
        this(null, scenarioId, useCaseId, version, description, sizeBytes, userId, createdAt);
        this.content = content;
    }

    /** For a list, without the content. */
    public Archives(Long id, Long scenarioId, Long useCaseId, int version, String description, long sizeBytes, Long userId,
            Instant createdAt) {
        this.id = id;
        this.scenarioId = scenarioId;
        this.useCaseId = useCaseId;
        this.version = version;
        this.description = description;
        this.sizeBytes = sizeBytes;
        this.userId = userId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getScenarioId() {
        return scenarioId;
    }

    public Long getUseCaseId() {
        return useCaseId;
    }

    public int getVersion() {
        return version;
    }

    public String getDescription() {
        return description;
    }

    public String getContent() {
        return content;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public Long getUserId() {
        return userId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public int hashCode() {
        return Archives.class.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Archives archive && id != null && id.equals(archive.getId());
    }

    @Override
    public String toString() {
        return "Archives[id=" + id + "]";
    }
}
