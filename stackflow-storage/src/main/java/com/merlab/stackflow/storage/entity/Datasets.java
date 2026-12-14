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

/** A dataset: a table of named columns (F2.2, V013); its rows are in {@code dataset_data}. */
@Entity
@Table(name = "datasets")
@NamedQueries({
    @NamedQuery(name = "Datasets.findAll", query = "SELECT d FROM Datasets d ORDER BY d.id"),
    @NamedQuery(name = "Datasets.findByUser", query = "SELECT d FROM Datasets d WHERE d.user.id = :userId ORDER BY d.id"),
    @NamedQuery(name = "Datasets.keepWithoutOwner",
            query = "UPDATE Datasets d SET d.user = NULL WHERE d.user.id = :userId")})
public class Datasets implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    /** {@code null} after its user was deleted, or for a dataset of a job without user. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private Users user;

    @Column(name = "name", nullable = false)
    private String name;

    /** Where it came from, such as the id of a file; optional. */
    @Column(name = "source")
    private String source;

    /** Extra information as a JSON object, such as the target columns; optional. */
    @Column(name = "metadata", length = Integer.MAX_VALUE)
    private String metadata;

    /** The names of the columns as a JSON array. */
    @Column(name = "columns_json", length = Integer.MAX_VALUE)
    private String columnsJson;

    @Column(name = "row_count")
    private long rowCount;

    /** {@code CSV}, {@code OHLCV_CSV}, {@code JSON} or {@code HDF5}; {@code null} if not imported from a file. */
    @Column(name = "format")
    private String format;

    /** {@code IMPORT}, {@code DB} or {@code JOB}. */
    @Column(name = "origin", nullable = false)
    private String origin;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    public Datasets() {
    }

    public Datasets(Users user, String name, String columnsJson, long rowCount, String format, String origin) {
        this.user = user;
        this.name = name;
        this.columnsJson = columnsJson;
        this.rowCount = rowCount;
        this.format = format;
        this.origin = origin;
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

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getMetadata() {
        return metadata;
    }

    public void setMetadata(String metadata) {
        this.metadata = metadata;
    }

    public String getColumnsJson() {
        return columnsJson;
    }

    public long getRowCount() {
        return rowCount;
    }

    public String getFormat() {
        return format;
    }

    public String getOrigin() {
        return origin;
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
        return this == other || other instanceof Datasets dataset && id != null && id.equals(dataset.id);
    }

    @Override
    public String toString() {
        return "com.merlab.stackflow.storage.entity.Datasets[ id=" + id + " ]";
    }
}
