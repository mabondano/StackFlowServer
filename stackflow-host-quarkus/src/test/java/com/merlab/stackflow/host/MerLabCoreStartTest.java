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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.signals.core.Signal;
import com.merlab.signals.rpn.RPNParser;
import com.merlab.signals.rpn.RPNStack;
import io.quarkus.test.junit.QuarkusTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The server starts with the complete MerLabCore, and MerLabCore works in it (E1.2, DA-008). */
@QuarkusTest
class MerLabCoreStartTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "com.merlab.signals.plot.PlotlyTestApp",
        "com.merlab.signals.core.SignalManager",
        "com.merlab.signals.data.HDF5DataLoader",
        "com.merlab.signals.persistence.DatabaseManager",
        "com.merlab.nn.examples.XORMLPExamplePlot",
        "org.knowm.xchart.XYChart",
        "javafx.scene.web.WebView",
        "waffle.windows.auth.impl.WindowsAuthProviderImpl",
        "io.jhdf.HdfFile"})
    void theServerHasMerLabCoreAndItsLibraries(String className) throws ClassNotFoundException {
        ClassLoader server = Thread.currentThread().getContextClassLoader();
        assertTrue(Class.forName(className, false, server).getMethods().length > 0);
    }

    @Test
    void anRpnExpressionRunsInTheServer() {
        RPNStack stack = new RPNStack();
        new RPNParser().parseAndExecute("a mean", Map.of("a", new Signal(List.of(1.0, 2.0, 3.0))), stack);
        assertEquals(2.0, (Double) stack.peek(), 1e-12);
    }
}
