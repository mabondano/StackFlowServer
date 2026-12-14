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
package com.merlab.stackflow.adapter.merlabcore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** F3.5: the sample HDF5 file of MerLabCore, read by HDF5DataLoader through the port. */
class LoadHdf5Test {

    @Test
    void theHousesOfTheSample(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("houses.h5");
        try (InputStream sample = getClass().getResourceAsStream("/samples/house_prices.h5")) {
            Files.copy(sample, file);
        }
        MerLabCoreAdapter adapter = new MerLabCoreAdapter();
        StackElement dataset = adapter.loadHdf5(file, "/inputs", "/targets");
        assertEquals(ElementType.DATASET, dataset.type());
        List<?> inputs = (List<?>) ((Map<?, ?>) dataset.value()).get("inputs");
        List<?> targets = (List<?>) ((Map<?, ?>) dataset.value()).get("targets");
        assertEquals(inputs.size(), targets.size());
        System.out.println("rows " + inputs.size() + ", first " + inputs.get(0) + " -> " + targets.get(0));
        assertThrows(UnprocessableResultException.class, () -> adapter.loadHdf5(file, "/nothing", "/targets"));
    }
}
