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
import java.time.Instant;
import java.util.Objects;

/**
 * Table {@code workspaces} (GSM4.1, DISENO_GSM §3): which object a user has open and how the screen looks. The object has
 * no foreign key, because it may be deleted while the workspace stays. The database deletes the workspaces together with
 * their user ({@code V015}) and sets both dates when a row is created.
 */
@Entity
@Table(name = "workspaces")
@NamedQueries({
    @NamedQuery(name = "Workspaces.findAll", query = "SELECT w FROM Workspaces w ORDER BY w.id"),
    @NamedQuery(name = "Workspaces.findByUser",
            query = "SELECT w FROM Workspaces w WHERE w.user.id = :user ORDER BY w.id")})
public class Workspaces implements Serializable {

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

    /** {@code PROJECT}, {@code SCENARIO} or {@code USE_CASE}. */
    @Column(name = "object_type")
    private String objectType;

    @Column(name = "object_id")
    private long objectId;

    /** JSON of the frontend; {@code null} without one. */
    @Column(name = "ui_state_json", length = Integer.MAX_VALUE)
    private String uiStateJson;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", insertable = false)
    private Instant updatedAt;

    public Workspaces() {
    }

    public Workspaces(Users user, String name, String objectType, long objectId, String uiStateJson) {
        this.user = user;
        this.name = name;
        this.objectType = objectType;
        this.objectId = objectId;
        this.uiStateJson = uiStateJson;
    }

    /** Replaces everything but the user. */
    public void change(String newName, String newType, long newObject, String newUiState, Instant now) {
        this.name = newName;
        this.objectType = newType;
        this.objectId = newObject;
        this.uiStateJson = newUiState;
        this.updatedAt = now;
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

    public String getObjectType() {
        return objectType;
    }

    public long getObjectId() {
        return objectId;
    }

    public String getUiStateJson() {
        return uiStateJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Workspaces that && id != null && id.equals(that.id);
    }

    @Override
    public String toString() {
        return "Workspaces[id=" + id + ", name=" + name + "]";
    }
}
