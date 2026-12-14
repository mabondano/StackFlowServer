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

/** Table {@code signal_data} (E5.15): some of the values of a signal; {@code SignalBytes} reads and writes them. */
@Entity
@Table(name = "signal_data")
@NamedQueries({
    @NamedQuery(name = "SignalData.ids",
            query = "SELECT d.id FROM SignalData d WHERE d.signal.id = :signalId ORDER BY d.id"),
    @NamedQuery(name = "SignalData.deleteBySignal",
            query = "DELETE FROM SignalData d WHERE d.signal.id = :signalId")})
public class SignalData implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "signal_id", referencedColumnName = "id", updatable = false)
    private Signals signal;

    @Column(name = "format")
    private String format;

    @Column(name = "data", length = Integer.MAX_VALUE)
    private byte[] data;

    public SignalData() {
    }

    public SignalData(Signals signal, String format, byte[] data) {
        this.signal = signal;
        this.format = format;
        this.data = data;
    }

    public Long getId() {
        return id;
    }

    public Signals getSignal() {
        return signal;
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
        return this == other || other instanceof SignalData part && id != null && id.equals(part.id);
    }

    @Override
    public String toString() {
        return "com.merlab.stackflow.storage.entity.SignalData[ id=" + id + " ]";
    }
}
