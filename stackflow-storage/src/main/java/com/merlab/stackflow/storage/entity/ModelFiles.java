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

/** Links a stored file to a model (H1.1, V022); it goes with either of them. */
@Entity
@Table(name = "model_files")
@NamedQueries({
    @NamedQuery(name = "ModelFiles.findByModel",
            query = "SELECT f FROM ModelFiles f JOIN FETCH f.file WHERE f.modelId = :modelId ORDER BY f.id"),
    @NamedQuery(name = "ModelFiles.deleteByModel", query = "DELETE FROM ModelFiles f WHERE f.modelId = :modelId")})
public class ModelFiles implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @Column(name = "model_id", nullable = false)
    private Long modelId;

    /** Version of the model; {@code null} if the model had no training. */
    @Column(name = "version")
    private Integer version;

    /** Such as {@code json} or {@code onnx}. */
    @Column(name = "format")
    private String format;

    @ManyToOne
    @JoinColumn(name = "stored_file_id", referencedColumnName = "id")
    private StoredFiles file;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    public ModelFiles() {
    }

    public ModelFiles(Long modelId, Integer version, String format, StoredFiles file) {
        this.modelId = modelId;
        this.version = version;
        this.format = format;
        this.file = file;
    }

    public Long getId() {
        return id;
    }

    public Long getModelId() {
        return modelId;
    }

    public Integer getVersion() {
        return version;
    }

    public String getFormat() {
        return format;
    }

    public StoredFiles getFile() {
        return file;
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
        return this == other || other instanceof ModelFiles link && id != null && id.equals(link.id);
    }

    @Override
    public String toString() {
        return "com.merlab.stackflow.storage.entity.ModelFiles[ id=" + id + " ]";
    }
}
