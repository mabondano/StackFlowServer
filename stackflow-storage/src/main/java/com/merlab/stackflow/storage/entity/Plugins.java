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
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.List;

/** Table {@code plugins} (L1.2, V023): the jars an ADMIN has approved. */
@Entity
@Table(name = "plugins")
@NamedQuery(name = "Plugins.findAll", query = "SELECT p FROM Plugins p ORDER BY p.id")
@NamedQuery(name = "Plugins.findByName", query = "SELECT p FROM Plugins p WHERE p.name = :name")
public class Plugins implements Serializable {

    /** Approved, never loaded. */
    public static final String REGISTERED = "REGISTERED";
    /** Loaded, also after the next start of the server. */
    public static final String ENABLED = "ENABLED";
    public static final String DISABLED = "DISABLED";
    /** It should be loaded, but that did not work; {@link #getMessage()} says why. */
    public static final String FAILED = "FAILED";

    private static final long serialVersionUID = 1L;
    private static final int MESSAGE_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", updatable = false)
    private String name;

    @Column(name = "version", updatable = false)
    private String version;

    @Column(name = "kinds", updatable = false)
    private String kinds;

    @Column(name = "provides")
    private String provides = "";

    @Column(name = "file_name", updatable = false)
    private String fileName;

    @Column(name = "sha256", updatable = false)
    private String sha256;

    @Column(name = "state")
    private String state = REGISTERED;

    @Column(name = "message")
    private String message;

    @Column(name = "registered_at", insertable = false, updatable = false)
    private Instant registeredAt;

    protected Plugins() {
    }

    public Plugins(String name, String version, List<String> kinds, String fileName, String sha256) {
        this.name = name;
        this.version = version;
        this.kinds = String.join(" ", kinds);
        this.fileName = fileName;
        this.sha256 = sha256;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getVersion() {
        return version;
    }

    public List<String> getKinds() {
        return words(kinds);
    }

    /** Tokens and formats; empty until it was loaded once. */
    public List<String> getProvides() {
        return words(provides);
    }

    public String getFileName() {
        return fileName;
    }

    public String getSha256() {
        return sha256;
    }

    public String getState() {
        return state;
    }

    public String getMessage() {
        return message;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }

    /** It is loaded and adds this. */
    public void enabled(List<String> added) {
        state = ENABLED;
        provides = String.join(" ", added);
        message = null;
    }

    public void disabled() {
        state = DISABLED;
        message = null;
    }

    public void failed(String why) {
        state = FAILED;
        message = why.length() > MESSAGE_LENGTH ? why.substring(0, MESSAGE_LENGTH) : why;
    }

    private static List<String> words(String text) {
        return text.isEmpty() ? List.of() : List.of(text.split(" "));
    }

    @Override
    public int hashCode() {
        return Plugins.class.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Plugins plugin && id != null && id.equals(plugin.getId());
    }

    @Override
    public String toString() {
        return "Plugins[id=" + id + ", name=" + name + "]";
    }
}
