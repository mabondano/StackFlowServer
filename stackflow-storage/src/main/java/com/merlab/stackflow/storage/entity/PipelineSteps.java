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
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

/** Table {@code pipeline_steps} (GSM2.2, V015): one step of a version. */
@Entity
@Table(name = "pipeline_steps")
public class PipelineSteps implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "version_id", updatable = false)
    private PipelineVersions version;

    /** Position in the program, from 0. */
    @Column(name = "step_order", updatable = false)
    private int stepOrder;

    @Column(name = "kind", updatable = false)
    private String kind;

    @Column(name = "operation", updatable = false)
    private String operation;

    @Column(name = "params_json", updatable = false)
    private String paramsJson;

    public PipelineSteps() {
    }

    PipelineSteps(PipelineVersions version, int stepOrder, String kind, String operation, String paramsJson) {
        this.version = version;
        this.stepOrder = stepOrder;
        this.kind = kind;
        this.operation = operation;
        this.paramsJson = paramsJson;
    }

    public Long getId() {
        return id;
    }

    public int getStepOrder() {
        return stepOrder;
    }

    /** {@code LOAD}, {@code RPN}, {@code ALGORITHM} or {@code SAVE}. */
    public String getKind() {
        return kind;
    }

    public String getOperation() {
        return operation;
    }

    /** The options as a JSON object, or {@code null}. */
    public String getParamsJson() {
        return paramsJson;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PipelineSteps that && id != null && id.equals(that.id);
    }

    @Override
    public String toString() {
        return "PipelineSteps[id=" + id + ", " + stepOrder + ": " + kind + " " + operation + "]";
    }
}
