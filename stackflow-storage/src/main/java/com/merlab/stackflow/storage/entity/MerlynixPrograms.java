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

/** A saved Merlynix program (N2.3, table {@code merlynix_programs}). */
@Entity
@Table(name = "merlynix_programs")
@NamedQueries({
    @NamedQuery(name = "MerlynixPrograms.findAll", query = "SELECT p FROM MerlynixPrograms p ORDER BY p.id"),
    @NamedQuery(name = "MerlynixPrograms.count", query = "SELECT COUNT(p) FROM MerlynixPrograms p"),
    @NamedQuery(name = "MerlynixPrograms.findByName",
            query = "SELECT p FROM MerlynixPrograms p WHERE p.name = :name")})
public class MerlynixPrograms implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "code", length = Integer.MAX_VALUE)
    private String code;

    @Column(name = "signature_json", length = Integer.MAX_VALUE)
    private String signatureJson;

    @Column(name = "creator_id", updatable = false)
    private Long creatorId;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected MerlynixPrograms() {
    }

    public MerlynixPrograms(Long creatorId, Instant createdAt) {
        this.creatorId = creatorId;
        this.createdAt = createdAt;
    }

    /** Everything that a {@code PUT} replaces. */
    public void fill(String name, String description, String code, String signatureJson, Instant updatedAt) {
        this.name = name;
        this.description = description;
        this.code = code;
        this.signatureJson = signatureJson;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCode() {
        return code;
    }

    public String getSignatureJson() {
        return signatureJson;
    }

    public Long getCreatorId() {
        return creatorId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public int hashCode() {
        return MerlynixPrograms.class.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof MerlynixPrograms one && id != null && id.equals(one.getId());
    }

    @Override
    public String toString() {
        return "MerlynixPrograms[id=" + id + "]";
    }
}
