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
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.merlab.stackflow.domain.ml.CatalogEntry;
import java.awt.Frame;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The classes of MerLabCore that draw work as a library on the server, but open nothing (E7.1, E7.2, DA-010). */
class ChartClassesTest {

    private static final String CORE = "com.merlab.signals.core.";
    private static final String PLOT = "com.merlab.signals.plot.";

    @Test
    void theyLoadAndOpenNothing() throws Exception {
        List<CatalogEntry> catalog = new MerLabCoreAdapter().catalog();
        for (String name : List.of(CORE + "SignalPlotter", CORE + "ChartType", PLOT + "SignalPlotter", PLOT + "ChartType",
                PLOT + "PlotlyBrowserViewer", PLOT + "PlotlyTestApp", PLOT + "PlotlyTestApp2")) {
            Class.forName(name); // also runs its static part
            CatalogEntry entry = catalog.stream().filter(one -> one.id().equals(name)).findFirst().orElseThrow();
            assertEquals(CatalogEntry.Kind.COMPONENT, entry.kind(), name);
            assertFalse(entry.executable(), name);
        }
        assertEquals(0, Frame.getFrames().length);
    }
}
