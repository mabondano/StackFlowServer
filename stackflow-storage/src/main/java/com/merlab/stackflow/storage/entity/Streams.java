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

/** Table {@code streams} (I1.1, V019): points come in, are cut into windows, and each window runs a pipeline. */
@Entity
@Table(name = "streams")
@NamedQueries({
    @NamedQuery(name = "Streams.findAll", query = "SELECT s FROM Streams s ORDER BY s.id"),
    @NamedQuery(name = "Streams.count", query = "SELECT COUNT(s) FROM Streams s"),
    @NamedQuery(name = "Streams.findVisible", query = "SELECT s FROM Streams s "
            + "WHERE s.creatorId = :user OR s.projectId IN "
            + "(SELECT p.id FROM Projects p LEFT JOIN p.usersList m WHERE p.owner.id = :user OR m.id = :user) ORDER BY "
            + "s.id"),
    @NamedQuery(name = "Streams.countVisible", query = "SELECT COUNT(s) FROM Streams s "
            + "WHERE s.creatorId = :user OR s.projectId IN "
            + "(SELECT p.id FROM Projects p LEFT JOIN p.usersList m WHERE p.owner.id = :user OR m.id = :user)"),
    @NamedQuery(name = "Streams.findByState", query = "SELECT s FROM Streams s WHERE s.state = :state ORDER BY s.id"),
    @NamedQuery(name = "Streams.setState",
            query = "UPDATE Streams s SET s.state = :state, s.errorMessage = :error WHERE s.id = :id"),
    @NamedQuery(name = "Streams.moveOn", query = "UPDATE Streams s SET s.nextWindow = :window, s.nextPosition = :position, "
            + "s.droppedPoints = s.droppedPoints + :dropped WHERE s.id = :id")})
public class Streams implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "description")
    private String description;

    /** {@code REST}, {@code WEBSOCKET} or {@code MESSAGING}. */
    @Column(name = "source_type")
    private String sourceType;

    /** {@code TUMBLING} or {@code SLIDING}. */
    @Column(name = "window_type")
    private String windowType;

    /** {@code COUNT} or {@code MILLISECONDS}. */
    @Column(name = "window_unit")
    private String windowUnit;

    @Column(name = "window_size")
    private long windowSize;

    /** As {@code windowSize} for {@code TUMBLING}. */
    @Column(name = "window_slide")
    private long windowSlide;

    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "pipeline_version")
    private int pipelineVersion;

    /** Settings of a source that feeds the stream by itself; otherwise {@code null}. */
    @Column(name = "source_json", length = Integer.MAX_VALUE)
    private String sourceJson;

    @Column(name = "config_json", length = Integer.MAX_VALUE)
    private String configJson;

    @Column(name = "retention_days")
    private int retentionDays;

    /** {@code CREATED}, {@code RUNNING}, {@code STOPPED} or {@code FAILED}; only {@code StreamDao.setState} changes it. */
    @Column(name = "state", updatable = false)
    private String state;

    /** Why it has failed. */
    @Column(name = "error_message", insertable = false, updatable = false)
    private String errorMessage;

    /** Number of the next window. */
    @Column(name = "next_window", insertable = false, updatable = false)
    private long nextWindow;

    /** Number of the next point, for windows of points. */
    @Column(name = "next_position", insertable = false, updatable = false)
    private long nextPosition;

    /** Points that were never calculated. */
    @Column(name = "dropped_points", insertable = false, updatable = false)
    private long droppedPoints;

    @Column(name = "creator_id", updatable = false)
    private Long creatorId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected Streams() {
    }

    public Streams(Long creatorId, String state) {
        this.creatorId = creatorId;
        this.state = state;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getWindowType() {
        return windowType;
    }

    public void setWindowType(String windowType) {
        this.windowType = windowType;
    }

    public String getWindowUnit() {
        return windowUnit;
    }

    public void setWindowUnit(String windowUnit) {
        this.windowUnit = windowUnit;
    }

    public long getWindowSize() {
        return windowSize;
    }

    public void setWindowSize(long windowSize) {
        this.windowSize = windowSize;
    }

    public long getWindowSlide() {
        return windowSlide;
    }

    public void setWindowSlide(long windowSlide) {
        this.windowSlide = windowSlide;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public int getPipelineVersion() {
        return pipelineVersion;
    }

    public void setPipelineVersion(int pipelineVersion) {
        this.pipelineVersion = pipelineVersion;
    }

    public String getSourceJson() {
        return sourceJson;
    }

    public void setSourceJson(String sourceJson) {
        this.sourceJson = sourceJson;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }

    public String getState() {
        return state;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public long getNextWindow() {
        return nextWindow;
    }

    public long getNextPosition() {
        return nextPosition;
    }

    public long getDroppedPoints() {
        return droppedPoints;
    }

    public Long getCreatorId() {
        return creatorId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public int hashCode() {
        return Streams.class.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Streams one && id != null && id.equals(one.getId());
    }

    @Override
    public String toString() {
        return "Streams[id=" + id + "]";
    }
}
