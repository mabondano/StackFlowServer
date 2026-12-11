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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.signals.core.Signal;
import com.merlab.signals.ml.KMeansProcessor2;
import com.merlab.signals.rpn.RPNParser;
import com.merlab.signals.rpn.RPNStack;
import com.sun.jna.Native;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.BitmapEncoder.BitmapFormat;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;

/** MerLabCore works inside StackFlowServer with all its libraries (E1.2, DA-007, DA-008). */
class MerLabCoreLibraryTest {

    /** One class of each library that MerLabCore brings along, and one MerLabCore class that needs it. */
    @ParameterizedTest
    @ValueSource(strings = {
        "org.knowm.xchart.XYChart",
        "de.erichseifert.vectorgraphics2d.VectorGraphics2D",
        "de.rototor.pdfbox.graphics2d.PdfBoxGraphics2D",
        "com.madgag.gif.fmsware.AnimatedGifEncoder",
        "javafx.application.Application",
        "javafx.scene.control.Button",
        "javafx.scene.media.Media",
        "javafx.scene.web.WebView",
        "waffle.windows.auth.impl.WindowsAuthProviderImpl",
        "com.sun.jna.platform.win32.Advapi32",
        "org.mariadb.jdbc.Driver",
        "org.apache.commons.math3.linear.RealMatrix",
        "io.jhdf.HdfFile",
        "org.json.JSONObject",
        "org.junit.jupiter.api.Test",
        "com.merlab.signals.plot.PlotlyTestApp",
        "com.merlab.signals.data.HDF5DataLoader",
        "com.merlab.signals.data.JSONDataLoader",
        "com.merlab.signals.persistence.DatabaseManager",
        "com.merlab.signals.core.SignalManager",
        "com.merlab.signals.core.SignalPipelineFacade"})
    void everyLibraryIsThere(String className) throws ClassNotFoundException {
        // Only loads and links the class; its static code (windows, database) does not run.
        Class<?> found = Class.forName(className, false, getClass().getClassLoader());
        assertTrue(found.getMethods().length > 0);
    }

    @Test
    void anRpnExpressionRuns() {
        RPNStack stack = new RPNStack();
        Map<String, Signal> variables = Map.of(
                "a", new Signal(List.of(1.0, 2.0, 3.0)),
                "b", new Signal(List.of(1.0, 2.0, 5.0)));

        new RPNParser().parseAndExecute("a b + norm", variables, stack);

        assertEquals(1, stack.size());
        assertEquals(List.of(0.0, 1.0 / 3.0, 1.0), ((Signal) stack.peek()).getValues());
    }

    @Test
    void kMeansSeparatesTwoGroups() {
        KMeansProcessor2 kMeans = new KMeansProcessor2(2, 100, 42L);

        kMeans.fit(List.of(new Signal(List.of(1.0, 2.0)), new Signal(List.of(1.1, 1.9)),
                new Signal(List.of(8.0, 8.2)), new Signal(List.of(7.9, 8.1))));

        int[] labels = kMeans.getLabels();
        assertEquals(labels[0], labels[1]);
        assertEquals(labels[2], labels[3]);
        assertNotEquals(labels[0], labels[2]);
        assertEquals(2, kMeans.getCentroids().size());
        assertArrayEquals(new double[] {1.05, 1.95}, kMeans.getCentroids().get(labels[0]), 1e-9);
    }

    /** XChart, the library behind {@code plot}, draws into an image without opening a window. */
    @Test
    void aChartBecomesAnImageWithoutAWindow() throws Exception {
        XYChart chart = new XYChartBuilder().width(320).height(200).title("signal").build();
        chart.addSeries("a", new double[] {0, 1, 2}, new double[] {1, 3, 2});

        byte[] png = BitmapEncoder.getBitmapBytes(chart, BitmapFormat.PNG);

        assertArrayEquals(new byte[] {(byte) 0x89, 'P', 'N', 'G'}, java.util.Arrays.copyOf(png, 4));
    }

    /** waffle-jna needs JNA 5.12.1; the Quarkus BOM alone would give 5.8.0 (see the parent POM). */
    @Test
    void jnaHasTheVersionOfMerLabCore() {
        assertEquals("5.12.1", Native.VERSION);
        assertNotNull(Native.toByteArray("the native part works too"));
        assertTrue(Native.POINTER_SIZE > 0);
    }
}
