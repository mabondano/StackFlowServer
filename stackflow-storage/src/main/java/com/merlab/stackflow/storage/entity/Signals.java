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

/** Table {@code signals} (E5.15): a stored signal without its values, which are in {@link SignalData}. */
@Entity
@Table(name = "signals")
@NamedQueries({
    @NamedQuery(name = "Signals.findAll", query = "SELECT s FROM Signals s ORDER BY s.id"),
    @NamedQuery(name = "Signals.findByUser", query = "SELECT s FROM Signals s WHERE s.user.id = :userId ORDER BY s.id")})
public class Signals implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    /** {@code null} after its user was deleted: the signal stays. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private Users user;

    /** Optional (F2.1). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", referencedColumnName = "id")
    private Projects project;

    @Column(name = "name")
    private String name;

    @Column(name = "description", length = 65535)
    private String description;

    /** Set by the database. */
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    /** {@code SIGNAL} or {@code VECTOR}, as on the stack. */
    @Column(name = "type")
    private String type;

    @Column(name = "length")
    private long length;

    @Column(name = "meta_json", length = Integer.MAX_VALUE)
    private String metaJson;

    public Signals() {
    }

    public Signals(Users user, String name, String type, long length, String metaJson) {
        this.user = user;
        this.name = name;
        this.type = type;
        this.length = length;
        this.metaJson = metaJson;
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

    public String getType() {
        return type;
    }

    public long getLength() {
        return length;
    }

    public String getMetaJson() {
        return metaJson;
    }

    public Projects getProject() {
        return project;
    }

    public void setProject(Projects project) {
        this.project = project;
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

    public void setMetaJson(String metaJson) {
        this.metaJson = metaJson;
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
        return this == other || other instanceof Signals signal && id != null && id.equals(signal.id);
    }

    @Override
    public String toString() {
        return "com.merlab.stackflow.storage.entity.Signals[ id=" + id + " ]";
    }
}
