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
import com.merlab.signals.llm.manager.LLMManager;
import com.merlab.signals.ml.BERTProcessor;
import com.merlab.signals.ml.BagOfWordsProcessor;
import com.merlab.signals.ml.DecoderTransformerProcessor;
import com.merlab.signals.ml.EncoderDecoderTransformerProcessor;
import com.merlab.signals.ml.EncoderTransformerProcessor;
import com.merlab.signals.ml.GPT2Processor;
import com.merlab.signals.ml.MiniGPTProcessor;
import com.merlab.signals.ml.T5Processor;
import com.merlab.signals.ml.TokenVocabulary;
import com.merlab.signals.ml.TransformerProcessor;
import com.merlab.signals.ml.Word2VecProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with text and language models (E16). */
final class DirectText {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.BagOfWordsProcessor",
            "com.merlab.signals.ml.Word2VecProcessor",
            "com.merlab.signals.ml.MiniGPTProcessor",
            "com.merlab.signals.ml.GPT2Processor",
            "com.merlab.signals.ml.BERTProcessor",
            "com.merlab.signals.ml.T5Processor",
            "com.merlab.signals.llm.manager.LLMManager",
            "com.merlab.signals.llm.loader.MiniLLMLoader",
            "com.merlab.signals.llm.model.LLMRequestSimple");

    private static final String TEXT = "memory:the cat sat on the mat. the dog sat on the cat.";

    private DirectText() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E16.1
        calls.put("com.merlab.signals.ml.BagOfWordsProcessor", () -> {
            BagOfWordsProcessor model = new BagOfWordsProcessor().fit(List.of("the cat eats fish", "the dog eats meat",
                    "the cat and the dog"));
            return results(null, model.vectorize("a cat and a fish"));
        });
        // E16.2
        calls.put("com.merlab.signals.ml.Word2VecProcessor", () -> {
            Word2VecProcessor model = new Word2VecProcessor(4, 1, 50, 0.05, 42).fit(List.of("cat drinks milk",
                    "dog drinks milk", "cat eats fish",
                    "dog eats meat", "car needs fuel", "bus needs fuel"));
            return results(null, model.similarity("cat", "dog"), model.similarity("cat", "car"),
                    model.nearestNeighbors("cat", 2).stream()
                            .map(near -> Map.of("token", near.token(), "similarity", near.similarity())).toList(),
                    model.vector("cat"));
        });
        // E16.3
        calls.put("com.merlab.signals.ml.MiniGPTProcessor text", () -> {
            MiniGPTProcessor model = new MiniGPTProcessor(new TokenVocabulary(List.of("<unk>", "a", "b", " ")), 8, 42);
            return results(model.encode("ab a"), model.decode(List.of(1, 2, 3, 1)),
                    model.nextTokenProbabilities(List.of(1, 2)), model.predictNextToken(List.of(1, 2)),
                    model.generate("ab", 4), model.generate(List.of(1, 2), 4));
        });
        // E16.4
        calls.put("com.merlab.signals.ml.GPT2Processor", () -> {
            GPT2Processor model = new GPT2Processor(new GPT2Processor.Config(6, 8, 4, 2, 1, 8, 42));
            GPT2Processor.Output output = model.forward(new int[] {1, 4, 2});
            return results(Map.of("hiddenStates", output.hiddenStates(), "logits", output.logits()),
                    model.nextTokenProbabilities(new int[] {1, 4, 2}), model.predictNextToken(new int[] {1, 4, 2}),
                    model.generate(new int[] {1, 4, 2}, 3));
        });
        // E16.5
        calls.put("com.merlab.signals.ml.BERTProcessor", () -> {
            BERTProcessor model = new BERTProcessor(encoder(), 1, 0);
            boolean[] mask = {false, true, false};
            List<Signal> both = List.of(signal(1, 2, 0.5), signal(0, 1, 0));
            return results(model.encode(signal(1, 2, 0.5)), model.encode(both), model.encodeMasked(signal(1, 2, 0.5), mask),
                    model.pooledRepresentation(signal(1, 2, 0.5)), model.pooledRepresentation(both),
                    model.pooledRepresentation(signal(1, 2, 0.5), mask));
        });
        // E16.6
        calls.put("com.merlab.signals.ml.T5Processor", () -> {
            T5Processor model = new T5Processor(new EncoderDecoderTransformerProcessor(encoder(),
                    new DecoderTransformerProcessor(1, 0.5, 0)), 1, 0);
            return results(model.transform(signal(1, 2), signal(0.5, 1)),
                    model.transform(List.of(signal(1, 2), signal(0, 1)), List.of(signal(0.5, 1), signal(1, 0))));
        });
        // E16.7
        calls.put("com.merlab.signals.llm.manager.LLMManager", () -> {
            LLMManager manager = new LLMManager();
            String before = manager.askLLM("the dog");
            manager.setLoader(new MiniLLMLoader());
            manager.loadModel(TEXT);
            return results(before, null, null, manager.askLLM("the dog"), null);
        });
        calls.put("com.merlab.signals.llm.loader.MiniLLMLoader", () -> {
            MiniLLMLoader loader = new MiniLLMLoader();
            loader.loadModel(TEXT);
            return results(null, loader.infer("the dog", 6, 0.5), loader.infer("the"), null, null);
        });
        calls.put("com.merlab.signals.llm.model.LLMRequestSimple", () -> results(null, null, null));
    }

    private static EncoderTransformerProcessor encoder() {
        return new EncoderTransformerProcessor(List.of(new TransformerProcessor(1, 0.5, 0)));
    }
}
