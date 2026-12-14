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
package com.merlab.stackflow.storage.importer;

import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * An HDF5 file (F3.5, DA-014), read by {@code HDF5DataLoader} of MerLabCore through {@link MerLabCorePort#loadHdf5}.
 * Options {@code inputs} and {@code targets} (paths inside the file, default {@code /inputs} and {@code /targets}); as
 * a signal, the column {@code column} (default 0) of the inputs.
 */
public class Hdf5Importer implements FileImporter {

    static final String INPUTS = "inputs";
    static final String TARGETS = "targets";
    static final String COLUMN = "column";

    private final MerLabCorePort merLabCore;

    public Hdf5Importer(MerLabCorePort merLabCore) {
        this.merLabCore = merLabCore;
    }

    @Override
    public boolean supports(ImportFormat format) {
        return format == ImportFormat.HDF5;
    }

    @Override
    public Set<String> options() {
        return Set.of(INPUTS, TARGETS, COLUMN);
    }

    @Override
    public StackElement read(InputStream content, ElementType target, Map<String, Object> options)
            throws IOException {
        String inputs = ImportOptions.text(options, INPUTS, "/inputs");
        String targets = ImportOptions.text(options, TARGETS, "/targets");
        Path file = Files.createTempFile("stackflow-import-", ".h5"); // the loader of MerLabCore reads a path
        try {
            Files.copy(content, file, StandardCopyOption.REPLACE_EXISTING);
            StackElement dataset = merLabCore.loadHdf5(file, inputs, targets);
            if (target == ElementType.DATASET) {
                return new StackElement(ElementType.DATASET, null, dataset.value(),
                        Map.of(INPUTS, inputs, TARGETS, targets));
            }
            List<?> rows = (List<?>) ((Map<?, ?>) dataset.value()).get("inputs");
            int column = ImportOptions.index(options, COLUMN, 0);
            List<Double> values = new ArrayList<>(rows.size());
            for (Object row : rows) {
                List<?> cells = (List<?>) row;
                if (column >= cells.size()) {
                    throw ImportOptions.invalid("options." + COLUMN, inputs + " has " + cells.size() + " column(s)");
                }
                values.add(((Number) cells.get(column)).doubleValue());
            }
            return new StackElement(ElementType.SIGNAL, null, values, Map.of(INPUTS, inputs, COLUMN, column));
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
