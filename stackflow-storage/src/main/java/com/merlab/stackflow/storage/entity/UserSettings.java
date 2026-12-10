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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * Table {@code user_settings} (C4.1, translated from the v1 entity {@code UserSettings}): the personal settings of a
 * user, one row per key.
 *
 * <p>Changes from v1: {@code updatedAt} is an {@link Instant} and is set by the database; the relation is called
 * {@code user}; {@code key} and {@code value} are quoted, because {@code KEY} is a reserved word of MariaDB.</p>
 */
@Entity
@Table(name = "user_settings")
@NamedQueries({
    @NamedQuery(name = "UserSettings.findByUser",
            query = "SELECT s FROM UserSettings s WHERE s.user.id = :userId ORDER BY s.key, s.id"),
    @NamedQuery(name = "UserSettings.deleteByUser", query = "DELETE FROM UserSettings s WHERE s.user.id = :userId")})
public class UserSettings implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", updatable = false)
    private Users user;

    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "`key`")
    private String key;

    @Column(name = "`value`", length = 65535)
    private String value;

    @Size(max = 50)
    @Column(name = "type")
    private String type;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    public UserSettings() {
    }

    public UserSettings(Users user, String key, String value, String type) {
        this.user = user;
        this.key = key;
        this.value = value;
        this.type = type;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Users getUser() {
        return user;
    }

    public void setUser(Users user) {
        this.user = user;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof UserSettings that && id != null && id.equals(that.id);
    }

    @Override
    public String toString() {
        return "UserSettings[id=" + id + ", key=" + key + "]";
    }
}
