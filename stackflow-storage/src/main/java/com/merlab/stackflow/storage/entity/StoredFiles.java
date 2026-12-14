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
 * The metadata of a stored file (table {@code stored_files}, C1.5; F1.1). The bytes live on disk under
 * {@code stackflow.storage.dir}; the database never stores the file itself.
 */
@Entity
@Table(name = "stored_files")
@NamedQueries({
    @NamedQuery(name = "StoredFiles.findAll", query = "SELECT f FROM StoredFiles f ORDER BY f.id"),
    @NamedQuery(name = "StoredFiles.findByOwner",
            query = "SELECT f FROM StoredFiles f WHERE f.owner.id = :userId ORDER BY f.id"),
    @NamedQuery(name = "StoredFiles.findBySha256", query = "SELECT f FROM StoredFiles f WHERE f.sha256 = :sha256"),
    @NamedQuery(name = "StoredFiles.keepWithoutOwner",
            query = "UPDATE StoredFiles f SET f.owner = NULL WHERE f.owner.id = :userId")})
public class StoredFiles implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "media_type", nullable = false)
    private String mediaType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    /** 64 small hexadecimal digits; the name of the file on disk, too. */
    @Column(name = "sha256", nullable = false)
    private String sha256;

    /** {@code UPLOAD}, {@code EXPORT} or {@code JOB}. */
    @Column(name = "origin", nullable = false)
    private String origin;

    /** {@code null} for a file of a job without user, or after its user was deleted: the file stays. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", referencedColumnName = "id")
    private Users owner;

    /** Set by the database. */
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    public StoredFiles() {
    }

    public StoredFiles(String fileName, String mediaType, long sizeBytes, String sha256, String origin, Users owner) {
        this.fileName = fileName;
        this.mediaType = mediaType;
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.origin = origin;
        this.owner = owner;
    }

    public Long getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public String getMediaType() {
        return mediaType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public String getOrigin() {
        return origin;
    }

    public Users getOwner() {
        return owner;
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
        return this == other || other instanceof StoredFiles file && id != null && id.equals(file.id);
    }

    @Override
    public String toString() {
        return "com.merlab.stackflow.storage.entity.StoredFiles[ id=" + id + " ]";
    }
}
