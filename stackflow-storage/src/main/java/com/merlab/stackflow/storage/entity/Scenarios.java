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

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Table {@code scenarios} (GSM5.1, DISENO_GSM §4): the program of a project with data and a configuration. It points to
 * stored data and never copies it.
 */
@Entity
@Table(name = "scenarios")
@NamedQueries({
    @NamedQuery(name = "Scenarios.findAll", query = "SELECT s FROM Scenarios s ORDER BY s.id"),
    @NamedQuery(name = "Scenarios.count", query = "SELECT COUNT(s) FROM Scenarios s"),
    @NamedQuery(name = "Scenarios.findVisible", query = "SELECT s FROM Scenarios s WHERE s.creator.id = :user "
            + "OR s.project.id IN (SELECT p.id FROM Projects p LEFT JOIN p.usersList m "
            + "WHERE p.owner.id = :user OR m.id = :user) ORDER BY s.id"),
    @NamedQuery(name = "Scenarios.countVisible", query = "SELECT COUNT(s) FROM Scenarios s WHERE s.creator.id = :user "
            + "OR s.project.id IN (SELECT p.id FROM Projects p LEFT JOIN p.usersList m "
            + "WHERE p.owner.id = :user OR m.id = :user)"),
    @NamedQuery(name = "Scenarios.idsWithReference", query = "SELECT s.id FROM Scenarios s "
            + "WHERE s.goldenRunId IS NOT NULL ORDER BY s.id"),
    @NamedQuery(name = "Scenarios.idsWithReferenceVisible", query = "SELECT s.id FROM Scenarios s "
            + "WHERE s.goldenRunId IS NOT NULL AND (s.creator.id = :user "
            + "OR s.project.id IN (SELECT p.id FROM Projects p LEFT JOIN p.usersList m "
            + "WHERE p.owner.id = :user OR m.id = :user)) ORDER BY s.id"),
    @NamedQuery(name = "Scenarios.leaveProject", query = "UPDATE Scenarios s SET s.project = NULL, "
            + "s.pipelineVersion = NULL WHERE s.project.id = :project"),
    @NamedQuery(name = "Scenarios.deleteWithoutProject",
            query = "DELETE FROM Scenarios s WHERE s.creator.id = :user AND s.project IS NULL")})
public class Scenarios implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "description", length = 65535)
    private String description;

    /** {@code null} after the user was deleted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", updatable = false)
    private Users creator;

    /** Whose program runs; {@code null} in a draft. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Projects project;

    /** {@code null} without a project, or if its pipeline had no version yet. */
    @Column(name = "pipeline_version")
    private Integer pipelineVersion;

    /** JSON object with the named values. */
    @Column(name = "config", length = Integer.MAX_VALUE)
    private String configJson;

    /** JSON object with the values below the data. */
    @Column(name = "stack_json", length = Integer.MAX_VALUE)
    private String stackJson;

    /** The reference run (GSM7). */
    @Column(name = "golden_run_id")
    private Long goldenRunId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", insertable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "scenario", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position, id")
    private List<ScenarioEntities> entities = new ArrayList<>();

    public Scenarios() {
    }

    public Scenarios(Users creator, String name) {
        this.creator = creator;
        this.name = name;
    }

    /** Adds stored data on top of the rest. */
    public ScenarioEntities addEntity(String entityType, long entityId, String role) {
        int position = entities.isEmpty() ? 0 : entities.get(entities.size() - 1).getPosition() + 1;
        ScenarioEntities entity = new ScenarioEntities(this, position, entityType, entityId, role);
        entities.add(entity);
        return entity;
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

    public Users getCreator() {
        return creator;
    }

    public Projects getProject() {
        return project;
    }

    public void setProject(Projects project) {
        this.project = project;
    }

    public Integer getPipelineVersion() {
        return pipelineVersion;
    }

    public void setPipelineVersion(Integer pipelineVersion) {
        this.pipelineVersion = pipelineVersion;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    public String getStackJson() {
        return stackJson;
    }

    public void setStackJson(String stackJson) {
        this.stackJson = stackJson;
    }

    public Long getGoldenRunId() {
        return goldenRunId;
    }

    public void setGoldenRunId(Long goldenRunId) {
        this.goldenRunId = goldenRunId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    /** In their order; the last one is on top of the stack. */
    public List<ScenarioEntities> getEntities() {
        return entities;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Scenarios that && id != null && id.equals(that.id);
    }

    @Override
    public String toString() {
        return "Scenarios[id=" + id + ", name=" + name + "]";
    }
}
