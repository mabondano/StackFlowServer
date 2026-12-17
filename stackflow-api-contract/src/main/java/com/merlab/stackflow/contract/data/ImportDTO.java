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
package com.merlab.stackflow.contract.data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;

/**
 * Body of {@code POST /signals/import} and {@code POST /datasets/import}: turns a stored file into a signal or
 * a dataset (DISENO_REVISION_2 §6 and §12, {@code ImportFormat}).
 *
 * <p>Formats per target; an enabled plugin can add more ({@code GET /admin/plugins}). The server answers 400 for a format
 * the target does not take:</p>
 * <ul>
 *   <li>signals: {@link #SIGNAL_FORMATS} = WAV, CSV, JSON, HDF5, IMAGE;</li>
 *   <li>datasets: {@link #DATASET_FORMATS} = CSV, OHLCV_CSV, JSON, HDF5.</li>
 * </ul>
 *
 * <p>{@code options} depend on the format, e.g. {@code name}, {@code projectId}, {@code channel} (WAV),
 * {@code delimiter} and {@code columns} (CSV), {@code timeColumn} (OHLCV_CSV), {@code dataset} path (HDF5).
 * Unknown options give 400.</p>
 *
 * <p>Example: {@code {"fileId":"7","format":"WAV","options":{"name":"voice","channel":0}}}</p>
 *
 * @param fileId  id of the stored file ({@code /files/{id}})
 * @param format  file format, see the lists above, or the format of a plugin
 * @param options format-specific options; optional
 */
public record ImportDTO(
        @NotBlank String fileId,
        @NotBlank @Pattern(regexp = FORMAT_PATTERN) String format,
        Map<String, Object> options) {

    /** How a format is written. Which ones there are, the server knows: plugins add some. */
    public static final String FORMAT_PATTERN = "[A-Z][A-Z0-9_]{0,31}";

    /** Formats {@code POST /signals/import} accepts. */
    public static final List<String> SIGNAL_FORMATS = List.of("WAV", "CSV", "JSON", "HDF5", "IMAGE");

    /** Formats {@code POST /datasets/import} accepts. */
    public static final List<String> DATASET_FORMATS = List.of("CSV", "OHLCV_CSV", "JSON", "HDF5");

    /** Whether this import can produce a signal without a plugin. */
    public boolean signalFormat() {
        return format != null && SIGNAL_FORMATS.contains(format);
    }

    /** Whether this import can produce a dataset without a plugin. */
    public boolean datasetFormat() {
        return format != null && DATASET_FORMATS.contains(format);
    }
}
