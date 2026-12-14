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

import static com.merlab.stackflow.host.DirectAlgorithms.results;
import static com.merlab.stackflow.host.DirectAlgorithms.signal;

import com.merlab.signals.core.Signal;
import com.merlab.signals.llm.loader.MiniLLMLoader;
import com.merlab.signals.llm.model.FoundationModelProcessor;
import com.merlab.signals.llm.model.RetrievalAugmentedProcessor;
import com.merlab.signals.ml.EmbodiedNeuralArchitectureProcessor;
import com.merlab.signals.ml.MultimodalWorldModelProcessor;
import com.merlab.signals.ml.NeuralWorldModelProcessor;
import com.merlab.signals.ml.TransformerProcessor;
import com.merlab.signals.ml.WorldModelProcessor;
import com.merlab.signals.nn.processor.LargeMultimodalModelProcessor;
import com.merlab.signals.nn.processor.MultimodalProcessor;
import com.merlab.signals.nn.processor.VisionLanguageActionProcessor;
import com.merlab.signals.nn.processor.VisionLanguageProcessor;
import com.merlab.signals.nn.processor.VisionLanguageTransformerProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} for foundation models and world models (E30). */
final class DirectWorld {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.llm.model.FoundationModelProcessor",
            "com.merlab.signals.llm.model.RetrievalAugmentedProcessor",
            "com.merlab.signals.nn.processor.LargeMultimodalModelProcessor",
            "com.merlab.signals.nn.processor.VisionLanguageActionProcessor",
            "com.merlab.signals.ml.EmbodiedNeuralArchitectureProcessor",
            "com.merlab.signals.ml.WorldModelProcessor",
            "com.merlab.signals.ml.NeuralWorldModelProcessor",
            "com.merlab.signals.ml.MultimodalWorldModelProcessor");

    private static final List<Signal> ACTIONS = List.of(signal(1), signal(0), signal(-1));

    private DirectWorld() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E30.1
        calls.put("com.merlab.signals.llm.model.FoundationModelProcessor", () -> {
            FoundationModelProcessor model = foundation();
            return results(null, model.generate("the dog"), model.generateFromContext("the cat", signal(1, 2)), null);
        });
        // E30.2
        calls.put("com.merlab.signals.llm.model.RetrievalAugmentedProcessor", () -> {
            RetrievalAugmentedProcessor model = new RetrievalAugmentedProcessor(foundation(), 1);
            model.addDocument("a", "the cat sat on the mat");
            model.addDocument("b", "stocks rose today");
            return results(null, null, model.retrieve("where is the cat"), model.answer("the cat"), null);
        });
        // E30.3
        calls.put("com.merlab.signals.nn.processor.LargeMultimodalModelProcessor", () -> {
            LargeMultimodalModelProcessor model = new LargeMultimodalModelProcessor("llama3", 64, 16, 0.7,
                    new MultimodalProcessor(1, 1, 0, 1),
                    transformer());
            List<Signal> modalities = List.of(signal(1, 0), signal(0, 1));
            return results(model.encodeModalities(modalities), model.buildRequest("Describe", modalities),
                    model.predict(signal(1, 0, 0, 1)));
        });
        calls.put("com.merlab.signals.nn.processor.LargeMultimodalModelProcessor defaults",
                () -> results(LargeMultimodalModelProcessor.defaults("llama3").predict(signal(1, 0, 0, 1))));
        // E30.4
        calls.put("com.merlab.signals.nn.processor.VisionLanguageActionProcessor", () -> {
            VisionLanguageActionProcessor model = action();
            return results(model.actionValues(signal(1, 0), signal(1, 0.1)), model.actionProbabilities(signal(1, 0),
                    signal(1, 0.1)),
                    model.selectAction(signal(1, 0), signal(1, 0.1)), model.predict(signal(1, 0)));
        });
        // E30.5
        calls.put("com.merlab.signals.ml.EmbodiedNeuralArchitectureProcessor", () -> {
            EmbodiedNeuralArchitectureProcessor model = new EmbodiedNeuralArchitectureProcessor(action(),
                    new NeuralWorldModelProcessor(2, 2,
                    new double[][] {{1, 0, 1, 0}, {0, 1, 0, 1}}, v(0, 0), new double[][] {{1, 0}, {0, 1}}, v(0, 0)));
            return results(model.step(signal(0, 0), signal(1, 0), signal(1, 0.1)), model.rollout(signal(0, 0), List.of(
                    new EmbodiedNeuralArchitectureProcessor.Observation(signal(1, 0), signal(1, 0.1)),
                    new EmbodiedNeuralArchitectureProcessor.Observation(signal(0, 1), signal(0.1, 1)))));
        });
        // E30.6
        calls.put("com.merlab.signals.ml.WorldModelProcessor", () -> {
            WorldModelProcessor model = new WorldModelProcessor(new double[][] {{0.9, 0.1}}, v(0), 1);
            return results(model.predictNextState(signal(1), signal(1)), model.rollout(signal(1), ACTIONS));
        });
        // E30.7
        calls.put("com.merlab.signals.ml.NeuralWorldModelProcessor", () -> {
            NeuralWorldModelProcessor model = new NeuralWorldModelProcessor(1, 1, new double[][] {{1, 1}}, v(0),
                    new double[][] {{1}}, v(0));
            return results(model.predictNextState(signal(1), signal(1)), model.rollout(signal(1), ACTIONS));
        });
        // E30.8
        calls.put("com.merlab.signals.ml.MultimodalWorldModelProcessor", () -> {
            MultimodalWorldModelProcessor model = new MultimodalWorldModelProcessor(new MultimodalProcessor(1, 1, 0, 1),
                    new NeuralWorldModelProcessor(
                    2, 1, new double[][] {{1, 0, 1}, {0, 1, 0}}, v(0, 0), new double[][] {{1, 0}, {0, 1}}, v(0, 0)));
            return results(model.predictNextState(signal(1, 0), signal(0, 1), signal(1)), model.rollout(List.of(
                    new MultimodalWorldModelProcessor.Observation(signal(1, 0), signal(0, 1), signal(1)),
                    new MultimodalWorldModelProcessor.Observation(signal(0, 1), signal(1, 0), signal(0)))));
        });
    }

    private static FoundationModelProcessor foundation() {
        FoundationModelProcessor model = new FoundationModelProcessor(new MiniLLMLoader(), 6, 0.5);
        model.load("memory:the cat sat on the mat. the dog sat on the cat.");
        return model;
    }

    private static TransformerProcessor transformer() {
        return new TransformerProcessor(1, 0.5, 0);
    }

    private static VisionLanguageActionProcessor action() {
        return new VisionLanguageActionProcessor(new VisionLanguageTransformerProcessor(new VisionLanguageProcessor(1,
                1, 0, 1, transformer()),
                transformer()), new double[][] {{1, 0}, {0, 1}}, v(0, 0), 1);
    }

    private static double[] v(double... values) {
        return values;
    }
}
