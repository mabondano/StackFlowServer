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
import java.util.Objects;

/** One block of rows of a dataset (F2.2): whole rows, one value after the other, DOUBLE_LE. */
@Entity
@Table(name = "dataset_data")
@NamedQueries({
    @NamedQuery(name = "DatasetData.ids",
            query = "SELECT d.id FROM DatasetData d WHERE d.dataset.id = :datasetId ORDER BY d.id"),
    @NamedQuery(name = "DatasetData.deleteByDataset",
            query = "DELETE FROM DatasetData d WHERE d.dataset.id = :datasetId")})
public class DatasetData implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dataset_id", referencedColumnName = "id", updatable = false)
    private Datasets dataset;

    @Column(name = "format", nullable = false)
    private String format;

    @Column(name = "data", length = Integer.MAX_VALUE, nullable = false)
    private byte[] data;

    public DatasetData() {
    }

    public DatasetData(Datasets dataset, String format, byte[] data) {
        this.dataset = dataset;
        this.format = format;
        this.data = data;
    }

    public Long getId() {
        return id;
    }

    public Datasets getDataset() {
        return dataset;
    }

    public String getFormat() {
        return format;
    }

    public byte[] getData() {
        return data;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof DatasetData part && id != null && id.equals(part.id);
    }

    @Override
    public String toString() {
        return "com.merlab.stackflow.storage.entity.DatasetData[ id=" + id + " ]";
    }
}
