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
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/** A model, local or of ModelForge (H1.1, V022); its files are in {@code model_files}. */
@Entity
@Table(name = "models")
@NamedQueries({
    @NamedQuery(name = "Models.findAll", query = "SELECT m FROM Models m ORDER BY m.id"),
    @NamedQuery(name = "Models.findByUser", query = "SELECT m FROM Models m WHERE m.user.id = :userId ORDER BY m.id"),
    @NamedQuery(name = "Models.keepWithoutOwner", query = "UPDATE Models m SET m.user = NULL WHERE m.user.id = :userId"),
    @NamedQuery(name = "Models.startTraining",
            query = "UPDATE Models m SET m.status = 'TRAINING' WHERE m.id = :id AND m.status <> 'TRAINING'"),
    @NamedQuery(name = "Models.failTrainings", query = "UPDATE Models m SET m.status = 'FAILED' "
            + "WHERE m.status = 'TRAINING' AND m.origin = 'MERLABCORE' AND (:id IS NULL OR m.id = :id)")})
public class Models implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    /** {@code null} after its user was deleted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private Users user;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", length = Integer.MAX_VALUE)
    private String description;

    /** {@code MERLABCORE} or {@code MODELFORGE}; it never changes. */
    @Column(name = "origin", nullable = false, updatable = false)
    private String origin;

    @Column(name = "algorithm")
    private String algorithm;

    /** {@code CREATED}, {@code TRAINING}, {@code READY} or {@code FAILED}. */
    @Column(name = "status", nullable = false)
    private String status = "CREATED";

    /** Number of the last successful training; {@code null} until then. */
    @Column(name = "version")
    private Integer version;

    /** Named numbers of the last training as a JSON object; optional. */
    @Column(name = "metrics_json", length = Integer.MAX_VALUE)
    private String metricsJson;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    public Models() {
    }

    public Models(Users user, String name, String origin, String algorithm) {
        this.user = user;
        this.name = name;
        this.origin = origin;
        this.algorithm = algorithm;
    }

    public Long getId() {
        return id;
    }

    public Users getUser() {
        return user;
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

    public String getOrigin() {
        return origin;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getMetricsJson() {
        return metricsJson;
    }

    public void setMetricsJson(String metricsJson) {
        this.metricsJson = metricsJson;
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
        return this == other || other instanceof Models model && id != null && id.equals(model.id);
    }

    @Override
    public String toString() {
        return "com.merlab.stackflow.storage.entity.Models[ id=" + id + " ]";
    }
}
