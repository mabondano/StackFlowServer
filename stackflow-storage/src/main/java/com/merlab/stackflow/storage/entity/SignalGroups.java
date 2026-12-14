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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A named group of signals of one user (F2.2, tables {@code signal_groups} and {@code signal_group_signals}). */
@Entity
@Table(name = "signal_groups")
@NamedQueries({
    @NamedQuery(name = "SignalGroups.findAll", query = "SELECT g FROM SignalGroups g ORDER BY g.id"),
    @NamedQuery(name = "SignalGroups.findByUser",
            query = "SELECT g FROM SignalGroups g WHERE g.user.id = :userId ORDER BY g.id"),
    @NamedQuery(name = "SignalGroups.findBySignal",
            query = "SELECT g FROM SignalGroups g JOIN g.signals s WHERE s.id = :signalId")})
public class SignalGroups implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false, updatable = false)
    private Users user;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", length = 65535)
    private String description;

    @ManyToMany
    @JoinTable(name = "signal_group_signals",
            joinColumns = @JoinColumn(name = "signal_group_id", referencedColumnName = "id"),
            inverseJoinColumns = @JoinColumn(name = "signal_id", referencedColumnName = "id"))
    @OrderBy("id")
    private List<Signals> signals = new ArrayList<>();

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    public SignalGroups() {
    }

    public SignalGroups(Users user, String name, String description) {
        this.user = user;
        this.name = name;
        this.description = description;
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

    public List<Signals> getSignals() {
        return signals;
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
        return this == other || other instanceof SignalGroups group && id != null && id.equals(group.id);
    }

    @Override
    public String toString() {
        return "com.merlab.stackflow.storage.entity.SignalGroups[ id=" + id + " ]";
    }
}
