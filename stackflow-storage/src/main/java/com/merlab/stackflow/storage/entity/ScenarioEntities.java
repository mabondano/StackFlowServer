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
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Locale;

/** Table {@code scenario_entities} (GSM5.1): stored data that a scenario uses. The data may be deleted meanwhile. */
@Entity
@Table(name = "scenario_entities")
@NamedQueries({
    @NamedQuery(name = "ScenarioEntities.keptBy", query = "SELECT COUNT(e) FROM ScenarioEntities e "
            + "WHERE e.entityType = :type AND e.entityId = :id AND e.scenario.project.id = :project "
            + "AND e.scenario.creator.username = :owner"),
    @NamedQuery(name = "ScenarioEntities.keptByNobody", query = "SELECT COUNT(e) FROM ScenarioEntities e "
            + "WHERE e.entityType = :type AND e.entityId = :id AND e.scenario.project.id = :project "
            + "AND e.scenario.creator IS NULL")})
public class ScenarioEntities implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "scenario_id", updatable = false)
    private Scenarios scenario;

    /** Order on the stack; there may be gaps. */
    @Column(name = "position")
    private int position;

    /** {@code SIGNAL}, {@code DATASET} or {@code FILE}. */
    @Column(name = "entity_type", updatable = false)
    private String entityType;

    @Column(name = "entity_id", updatable = false)
    private long entityId;

    @Column(name = "role")
    private String role;

    public ScenarioEntities() {
    }

    public ScenarioEntities(Scenarios scenario, int position, String entityType, long entityId, String role) {
        this.scenario = scenario;
        this.position = position;
        this.entityType = entityType;
        this.entityId = entityId;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public int getPosition() {
        return position;
    }

    public String getEntityType() {
        return entityType;
    }

    public long getEntityId() {
        return entityId;
    }

    public String getRole() {
        return role;
    }

    /** Such as {@code signal:12}. */
    public String ref() {
        return entityType.toLowerCase(Locale.ROOT) + ":" + entityId;
    }
}
