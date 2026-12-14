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

import com.merlab.signals.miniserver.AlgorithmDescriptor;
import com.merlab.signals.miniserver.AlgorithmStatus;
import com.merlab.signals.miniserver.ExampleRunner;
import com.merlab.signals.miniserver.PlotlyCapture;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Demos of MerLabCore with a {@code main()} that its catalog does not list (E32.1). The REST offers them under these
 * keys and runs them as {@code ExampleRunner} runs the others: the console and the chart are the result.
 */
final class ExtraDemos {

    private static final String WINDOW = " opens a window, which nobody would see on a server; run it in the IDE";

    /**
     * One demo.
     *
     * @param descriptor   how the catalog shows it
     * @param onlyInTheIde why it only runs in the IDE, or {@code null} if the server runs it
     */
    record Demo(AlgorithmDescriptor descriptor, String onlyInTheIde) {
    }

    private static final Map<String, Demo> ALL = List.of(
            demo("LLMExampleDemo", "NLP", "MiniLLM learns from its small text and answers a question (LLMManager)",
                    "com.merlab.llm.examples.LLMExampleDemo", null),
            demo("LLMExampleDemo2", "NLP", "The same MiniLLM with an LLMRequest and its LLMResponse",
                    "com.merlab.llm.examples.LLMExampleDemo2", null),
            demo("LLMExampleDemo3", "NLP", "llama.cpp with a model file given as argument",
                    "com.merlab.llm.examples.LLMExampleDemo3", " needs a model file as argument and runs llama.cpp, which"
                            + " is switched off on this server (DA-013, point 6); run it in the IDE"),
            demo("LogRegSimpleAlternative", "Classification", "Logistic regression of two neurons, drawn in a window",
                    "com.merlab.signals.experimental.nn.examples.LogisticRegressionSimpleExample2Alternative", WINDOW),
            demo("DataSetPersistence", "Data", "Stores a data set in the database of MerLabCore and reads it back",
                    "com.merlab.signals.persistence.DataSetPersistenceExample", null),
            demo("DataSetPersistence2", "Data", "Generates circles, saves them as CSV and in the database of MerLabCore",
                    "com.merlab.signals.persistence.DataSetPersistenceExample2", null))
            .stream().collect(Collectors.toMap(demo -> demo.descriptor().id(), Function.identity(),
                    (first, second) -> first, java.util.LinkedHashMap::new));

    private ExtraDemos() {
    }

    private static Demo demo(String key, String category, String description, String className, String onlyInTheIde) {
        return new Demo(new AlgorithmDescriptor(key, List.of(), key, category, description, className, className,
                "run " + key, AlgorithmStatus.IMPLEMENTED, List.of(), true), onlyInTheIde);
    }

    static List<AlgorithmDescriptor> descriptors() {
        return ALL.values().stream().map(Demo::descriptor).toList();
    }

    /** @return the demo with this key, or {@code null} */
    static Demo find(String key) {
        return ALL.get(key);
    }

    static boolean runsOnTheServer(String key) {
        Demo demo = ALL.get(key);
        return demo == null || demo.onlyInTheIde() == null;
    }

    /** Like {@code ExampleRunner.run}: the console of the whole program is replaced meanwhile. */
    static ExampleRunner.RunResult run(Demo demo) {
        String key = demo.descriptor().id();
        PrintStream before = System.out;
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        PrintStream capture = new PrintStream(console, true, StandardCharsets.UTF_8);
        System.setOut(capture);
        PlotlyCapture.start();
        try {
            Class.forName(demo.descriptor().exampleClass()).getMethod("main", String[].class)
                    .invoke(null, (Object) new String[0]);
            capture.flush();
            String text = console.toString(StandardCharsets.UTF_8);
            return new ExampleRunner.RunResult(text.isBlank() ? "(no console output)" : text, PlotlyCapture.get(), true);
        } catch (InvocationTargetException e) {
            return new ExampleRunner.RunResult("ERROR running " + key + ": " + e.getCause().getMessage(), null, false);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return new ExampleRunner.RunResult("ERROR running " + key + ": " + e.getMessage(), null, false);
        } catch (Error e) {
            return new ExampleRunner.RunResult("ERROR running " + key + " (" + e.getClass().getSimpleName() + "): "
                    + e.getMessage(), null, false);
        } finally {
            System.setOut(before);
            PlotlyCapture.clear();
        }
    }
}
