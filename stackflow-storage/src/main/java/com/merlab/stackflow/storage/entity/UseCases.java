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
 * Table {@code use_cases} (GSM8.1, DISENO_GSM §7): an application that uses projects, scenarios and operations of its own.
 * Its steps say what runs, in which order (GSM10.1, {@code V016}). The database deletes the use cases together with their
 * user ({@code V015}) and sets both dates when a row is created.
 */
@Entity
@Table(name = "use_cases")
@NamedQueries({
    @NamedQuery(name = "UseCases.findAll", query = "SELECT u FROM UseCases u ORDER BY u.id"),
    @NamedQuery(name = "UseCases.findByUser", query = "SELECT u FROM UseCases u WHERE u.user.id = :user ORDER BY u.id")})
public class UseCases implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", updatable = false)
    private Users user;

    @Column(name = "name")
    private String name;

    @Column(name = "description", length = 65535)
    private String description;

    /** JSON list of the operations of its own; {@code null} without one. */
    @Column(name = "operations_json", length = Integer.MAX_VALUE)
    private String operationsJson;

    /** JSON object with the named values for the steps; {@code null} without one. */
    @Column(name = "config_json", length = Integer.MAX_VALUE)
    private String configJson;

    /** JSON list of the steps, in the order in which they run; {@code null} without one. */
    @Column(name = "steps_json", length = Integer.MAX_VALUE)
    private String stepsJson;

    /** Name of the step that gives the result; {@code null} for the last one. */
    @Column(name = "output_step")
    private String outputStep;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", insertable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "useCase", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position, id")
    private List<UseCaseReferences> references = new ArrayList<>();

    public UseCases() {
    }

    public UseCases(Users user) {
        this.user = user;
    }

    /** Sets what describes it; the user never changes. */
    public void change(String newName, String newDescription, String newOperations) {
        this.name = newName;
        this.description = newDescription;
        this.operationsJson = newOperations;
    }

    /** Sets what runs. */
    public void changeSteps(String newConfig, String newSteps, String newOutput) {
        this.configJson = newConfig;
        this.stepsJson = newSteps;
        this.outputStep = newOutput;
    }

    /** Puts a reference at the end. */
    public void addReference(String objectType, long objectId, String role) {
        references.add(new UseCaseReferences(this, references.size(), objectType, objectId, role));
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

    public String getDescription() {
        return description;
    }

    public String getOperationsJson() {
        return operationsJson;
    }

    public String getConfigJson() {
        return configJson;
    }

    public String getStepsJson() {
        return stepsJson;
    }

    public String getOutputStep() {
        return outputStep;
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

    /** In their order; change them only with {@link #addReference} or by clearing the list. */
    public List<UseCaseReferences> getReferences() {
        return references;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof UseCases that && id != null && id.equals(that.id);
    }

    @Override
    public String toString() {
        return "UseCases[id=" + id + ", name=" + name + "]";
    }
}
