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
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * Table {@code history} (C5.3, translated from the v1 entity {@code History}): who changed what and when. Entries are
 * only added, never changed.
 *
 * <p>Changes from v1: {@code username} is new and {@code user} may be {@code null}, because an entry stays when its user
 * is deleted ({@code V007}); {@code date} is an {@link Instant} and is set by the database.</p>
 */
@Entity
@Table(name = "history")
public class History implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", updatable = false)
    private Users user;

    @Size(max = 100)
    @Column(name = "username", updatable = false)
    private String username;

    @Size(max = 100)
    @Column(name = "entity_type", updatable = false)
    private String entityType;

    @Column(name = "entity_id", updatable = false)
    private Long entityId;

    @Size(max = 50)
    @Column(name = "action", updatable = false)
    private String action;

    @Column(name = "description", length = 65535, updatable = false)
    private String description;

    @Column(name = "date", insertable = false, updatable = false)
    private Instant date;

    public History() {
    }

    public History(Users user, String username, String entityType, Long entityId, String action, String description) {
        this.user = user;
        this.username = username;
        this.entityType = entityType;
        this.entityId = entityId;
        this.action = action;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    /** The user, or {@code null} if it was deleted since; {@link #getUsername()} still has the name. */
    public Users getUser() {
        return user;
    }

    public String getUsername() {
        return username;
    }

    public String getEntityType() {
        return entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public String getAction() {
        return action;
    }

    public String getDescription() {
        return description;
    }

    public Instant getDate() {
        return date;
    }

    public void setDate(Instant date) {
        this.date = date;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof History that && id != null && id.equals(that.id);
    }

    @Override
    public String toString() {
        return "History[id=" + id + ", username=" + username + ", action=" + action + ", entityType=" + entityType
                + ", entityId=" + entityId + "]";
    }
}
