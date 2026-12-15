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

/** Table {@code pipeline_versions} (GSM2.2, V015): one saved version of a pipeline. It never changes. */
@Entity
@Table(name = "pipeline_versions")
@NamedQueries({
    @NamedQuery(name = "PipelineVersions.findByNumber", query = "SELECT v FROM PipelineVersions v "
            + "LEFT JOIN FETCH v.steps WHERE v.pipeline.id = :pipeline AND v.versionNumber = :number"),
    @NamedQuery(name = "PipelineVersions.findIds", query = "SELECT v.id FROM PipelineVersions v "
            + "WHERE v.pipeline.id = :pipeline ORDER BY v.versionNumber DESC"),
    @NamedQuery(name = "PipelineVersions.findByIds", query = "SELECT DISTINCT v FROM PipelineVersions v "
            + "LEFT JOIN FETCH v.steps WHERE v.id IN :ids ORDER BY v.versionNumber DESC"),
    @NamedQuery(name = "PipelineVersions.last", query = "SELECT COALESCE(MAX(v.versionNumber), 0) "
            + "FROM PipelineVersions v WHERE v.pipeline.id = :pipeline"),
    @NamedQuery(name = "PipelineVersions.count",
            query = "SELECT COUNT(v) FROM PipelineVersions v WHERE v.pipeline.id = :pipeline")})
public class PipelineVersions implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pipeline_id", updatable = false)
    private Pipelines pipeline;

    @Column(name = "version_number", updatable = false)
    private int versionNumber;

    /** {@code null} after the user was deleted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", updatable = false)
    private Users createdBy;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "version", cascade = CascadeType.PERSIST)
    @OrderBy("stepOrder")
    private List<PipelineSteps> steps = new ArrayList<>();

    public PipelineVersions() {
    }

    public PipelineVersions(Pipelines pipeline, int versionNumber, Users createdBy) {
        this.pipeline = pipeline;
        this.versionNumber = versionNumber;
        this.createdBy = createdBy;
    }

    /** Adds the next step; only before the version is stored. */
    public void addStep(String kind, String operation, String paramsJson) {
        steps.add(new PipelineSteps(this, steps.size(), kind, operation, paramsJson));
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Pipelines getPipeline() {
        return pipeline;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public Users getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** In the order in which they run. */
    public List<PipelineSteps> getSteps() {
        return steps;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PipelineVersions that && id != null && id.equals(that.id);
    }

    @Override
    public String toString() {
        return "PipelineVersions[id=" + id + ", versionNumber=" + versionNumber + "]";
    }
}
