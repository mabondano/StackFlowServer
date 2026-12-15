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

/**
 * Table {@code use_case_references} (GSM8.1): a project or a scenario that a use case uses. The object has no foreign key,
 * because it may be deleted while the use case stays.
 */
@Entity
@Table(name = "use_case_references")
public class UseCaseReferences implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "use_case_id", updatable = false)
    private UseCases useCase;

    /** Place in the list; it says nothing about the order in which something runs. */
    @Column(name = "position")
    private int position;

    /** {@code PROJECT} or {@code SCENARIO}. */
    @Column(name = "object_type", updatable = false)
    private String objectType;

    @Column(name = "object_id", updatable = false)
    private long objectId;

    @Column(name = "role")
    private String role;

    public UseCaseReferences() {
    }

    UseCaseReferences(UseCases useCase, int position, String objectType, long objectId, String role) {
        this.useCase = useCase;
        this.position = position;
        this.objectType = objectType;
        this.objectId = objectId;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public String getObjectType() {
        return objectType;
    }

    public long getObjectId() {
        return objectId;
    }

    public String getRole() {
        return role;
    }
}
