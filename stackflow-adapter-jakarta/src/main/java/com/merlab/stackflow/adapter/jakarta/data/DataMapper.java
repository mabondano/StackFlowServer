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
package com.merlab.stackflow.adapter.jakarta.data;

import com.merlab.stackflow.contract.data.DatasetDTO;
import com.merlab.stackflow.contract.data.SignalDTO;
import com.merlab.stackflow.contract.data.SignalGroupDTO;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.Datasets;
import com.merlab.stackflow.storage.entity.SignalGroups;
import com.merlab.stackflow.storage.entity.Signals;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Entities of signals, groups and datasets to their DTOs (F2.4). {@code unit} and {@code sampleRate} live in meta. */
final class DataMapper {

    static final String UNIT = "unit";
    static final String SAMPLE_RATE = "sampleRate";

    private DataMapper() {
    }

    static SignalDTO toDTO(Signals signal) {
        Map<String, Object> meta = new LinkedHashMap<>(DataManagerServiceBean.object(signal.getMetaJson()));
        Object unit = meta.remove(UNIT);
        Object rate = meta.remove(SAMPLE_RATE);
        meta.remove("name");
        return new SignalDTO(signal.getId(), signal.getName(), signal.getDescription(),
                signal.getProject() == null ? null : signal.getProject().getId(),
                unit == null ? null : unit.toString(), rate instanceof Number number ? number.doubleValue() : null,
                signal.getLength(), meta, text(signal.getCreatedAt()));
    }

    /** The meta of a request, with unit and sample rate. */
    static Map<String, Object> meta(SignalDTO body) {
        Map<String, Object> meta = new LinkedHashMap<>(body.meta() == null ? Map.of() : body.meta());
        if (body.unit() != null) {
            meta.put(UNIT, body.unit());
        }
        if (body.sampleRate() != null) {
            meta.put(SAMPLE_RATE, body.sampleRate());
        }
        return meta;
    }

    static SignalGroupDTO toDTO(SignalGroups group) {
        return new SignalGroupDTO(group.getId(), group.getName(), group.getDescription(),
                group.getSignals().stream().map(Signals::getId).toList(), text(group.getCreatedAt()));
    }

    static DatasetDTO toDTO(Datasets dataset) {
        return new DatasetDTO(dataset.getId(), dataset.getName(), DataManagerServiceBean.columns(dataset),
                dataset.getRowCount(), dataset.getFormat(), dataset.getOrigin(), text(dataset.getCreatedAt()));
    }

    private static String text(Instant time) {
        return time == null ? null : time.toString();
    }
}
