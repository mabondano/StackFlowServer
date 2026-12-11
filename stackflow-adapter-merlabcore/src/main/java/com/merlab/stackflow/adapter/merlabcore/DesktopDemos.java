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

import java.util.Set;

/**
 * Demos that open a window or the browser on the computer where they run. On a server nobody would see it, so they are
 * not offered (DA-010, point 4); they run in the IDE. The list comes from running every demo of MerLabCore
 * {@code 0.1.0-SNAPSHOT} (E4.1); {@code DemoCheckExample} does it again.
 */
final class DesktopDemos {

    private static final Set<String> KEYS = Set.of(
            // a window (Swing, XChart)
            "BasicPipeline", "LogReg2", "LogRegLinear", "LogRegRadial", "LogicGateChart", "LogicGateScatter", "MLPClass1",
            "MLPClass10", "MLPClass10b", "MLPClass11", "MLPClass11Log", "MLPReg1", "MLPReg12", "MLPReg2", "MLPReg3",
            "MLPReg4", "MLPReg5b", "MLPReg6", "MLPReg7", "MLPReg8", "MLPReg9", "Main", "MinPipeline", "MultiStyleChart",
            "PlotPersistPipeline", "RPNSignalPlotSave", "XORMLPPlot",
            // the browser, without asking PlotlyCapture
            "HousePriceReg", "HousePriceReg12", "HousePriceReg13", "MLPClass11Log3");

    private DesktopDemos() {
    }

    static boolean contains(String key) {
        return KEYS.contains(key);
    }

    static Set<String> keys() {
        return KEYS;
    }
}
