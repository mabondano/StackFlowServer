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

/**
 * A connection to an external database of one user (F4.2, table {@code db_connections}). The password is stored only
 * encrypted ({@code SecretCipher}); {@link #toString()} never shows it.
 */
@Entity
@Table(name = "db_connections")
@NamedQueries({
    @NamedQuery(name = "DbConnections.findAll", query = "SELECT c FROM DbConnections c ORDER BY c.id"),
    @NamedQuery(name = "DbConnections.findByUser",
            query = "SELECT c FROM DbConnections c WHERE c.user.id = :userId ORDER BY c.id")})
public class DbConnections implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", updatable = false)
    private Users user;

    @Basic(optional = false)
    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "type", length = 50)
    private String type;

    @Column(name = "host", length = 255)
    private String host;

    @Column(name = "port")
    private Integer port;

    @Column(name = "db_name", length = 150)
    private String database;

    @Column(name = "`user`", length = 100)
    private String login;

    @Column(name = "password_encrypted", length = 512)
    private String passwordEncrypted;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected DbConnections() {
    }

    public DbConnections(Users user, String name, String type, String host, Integer port, String database,
            String login, String passwordEncrypted) {
        this.user = user;
        this.name = name;
        this.type = type;
        this.host = host;
        this.port = port;
        this.database = database;
        this.login = login;
        this.passwordEncrypted = passwordEncrypted;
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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public Integer getPort() {
        return port;
    }

    public void setPort(Integer port) {
        this.port = port;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    /** The user name on the external database. */
    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getPasswordEncrypted() {
        return passwordEncrypted;
    }

    public void setPasswordEncrypted(String passwordEncrypted) {
        this.passwordEncrypted = passwordEncrypted;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof DbConnections that && id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "DbConnections[id=" + id + ", name=" + name + ", type=" + type + ", host=" + host + ", port=" + port
                + ", database=" + database + ", login=" + login + ", password=" + (passwordEncrypted == null ? "none"
                : "***") + "]";
    }
}
