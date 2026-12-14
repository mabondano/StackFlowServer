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
import com.merlab.signals.ml.DecoderTransformerProcessor;
import com.merlab.signals.ml.EncoderTransformerProcessor;
import com.merlab.signals.ml.MultimodalMixtureOfExpertsProcessor;
import com.merlab.signals.ml.TrainableMixtureOfExpertsProcessor;
import com.merlab.signals.ml.TransformerProcessor;
import com.merlab.signals.nn.processor.AudioLanguageProcessor;
import com.merlab.signals.nn.processor.ClipStyleProcessor;
import com.merlab.signals.nn.processor.ContrastiveVisionLanguageProcessor;
import com.merlab.signals.nn.processor.ImageTextEncoderDecoderProcessor;
import com.merlab.signals.nn.processor.MultimodalLLMBoundaryProcessor;
import com.merlab.signals.nn.processor.MultimodalProcessor;
import com.merlab.signals.nn.processor.MultimodalTransformerProcessor;
import com.merlab.signals.nn.processor.SpeechLanguageProcessor;
import com.merlab.signals.nn.processor.VideoLanguageProcessor;
import com.merlab.signals.nn.processor.VisionLanguageProcessor;
import com.merlab.signals.nn.processor.VisionLanguageTransformerProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} that combines text, image, audio and video (E29). */
final class DirectMultimodal {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.nn.processor.MultimodalProcessor",
            "com.merlab.signals.nn.processor.MultimodalTransformerProcessor",
            "com.merlab.signals.nn.processor.VisionLanguageProcessor",
            "com.merlab.signals.nn.processor.VisionLanguageTransformerProcessor",
            "com.merlab.signals.nn.processor.ContrastiveVisionLanguageProcessor",
            "com.merlab.signals.nn.processor.ClipStyleProcessor",
            "com.merlab.signals.nn.processor.ImageTextEncoderDecoderProcessor",
            "com.merlab.signals.nn.processor.AudioLanguageProcessor",
            "com.merlab.signals.nn.processor.SpeechLanguageProcessor",
            "com.merlab.signals.nn.processor.VideoLanguageProcessor",
            "com.merlab.signals.nn.processor.MultimodalLLMBoundaryProcessor",
            "com.merlab.signals.ml.MultimodalMixtureOfExpertsProcessor");

    private static final List<Signal> VISIONS = List.of(signal(1, 0), signal(0, 1));
    private static final List<Signal> TEXTS = List.of(signal(1, 0.1), signal(0.1, 1));

    private DirectMultimodal() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E29.1
        calls.put("com.merlab.signals.nn.processor.MultimodalProcessor", () -> {
            MultimodalProcessor model = fusion();
            return results(model.fuse(signal(1, 0), signal(0, 1)), model.predict(signal(1, 0, 0, 1)));
        });
        // E29.2
        calls.put("com.merlab.signals.nn.processor.MultimodalTransformerProcessor", () -> {
            MultimodalTransformerProcessor model = new MultimodalTransformerProcessor(fusion(), transformer());
            return results(model.fuseAndTransform(signal(1, 0), signal(0, 1)), model.predict(signal(1, 0, 0, 1)));
        });
        // E29.3
        calls.put("com.merlab.signals.nn.processor.VisionLanguageProcessor", () -> {
            VisionLanguageProcessor model = visionLanguage();
            return results(model.align(signal(1, 0), signal(1, 0.1)), model.similarity(signal(1, 0), signal(1, 0.1)),
                    model.predict(signal(1, 0, 1, 0.1)));
        });
        // E29.4
        calls.put("com.merlab.signals.nn.processor.VisionLanguageTransformerProcessor", () -> {
            VisionLanguageTransformerProcessor model = new VisionLanguageTransformerProcessor(visionLanguage(),
                    transformer());
            return results(model.alignAndTransform(signal(1, 0), signal(1, 0.1)), model.similarity(signal(1, 0),
                    signal(0, 1)),
                    model.predict(signal(1, 0, 1, 0.1)));
        });
        // E29.5
        calls.put("com.merlab.signals.nn.processor.ContrastiveVisionLanguageProcessor", () -> {
            ContrastiveVisionLanguageProcessor model = new ContrastiveVisionLanguageProcessor(0.5);
            return results(model.similarity(signal(1, 0), signal(1, 0.1)), model.symmetricLoss(VISIONS, TEXTS),
                    model.predict(signal(1, 0, 1, 0.1)));
        });
        // E29.6
        calls.put("com.merlab.signals.nn.processor.ClipStyleProcessor", () -> {
            ClipStyleProcessor model = new ClipStyleProcessor(1, 0, 1, 0, 0.5);
            return results(model.encodeVision(signal(3, 4)), model.encodeText(signal(1, 0)), model.similarity(signal(1,
                    0), signal(1, 0.1)),
                    model.symmetricLoss(VISIONS, TEXTS), model.predict(signal(1, 0, 1, 0.1)));
        });
        // E29.7
        calls.put("com.merlab.signals.nn.processor.ImageTextEncoderDecoderProcessor", () -> {
            ImageTextEncoderDecoderProcessor model = new ImageTextEncoderDecoderProcessor(1, 1,
                    new EncoderTransformerProcessor(
                    List.of(transformer())), new DecoderTransformerProcessor(1, 0.5, 0));
            return results(model.decode(signal(1, 0), signal(0.5, 0.5)), model.predict(signal(1, 0, 0.5, 0.5)), null);
        });
        calls.put("com.merlab.signals.nn.processor.ImageTextEncoderDecoderProcessor defaults",
                () -> results(ImageTextEncoderDecoderProcessor.defaults().predict(signal(1, 0, 0.5, 0.5))));
        // E29.8
        calls.put("com.merlab.signals.nn.processor.AudioLanguageProcessor", () -> {
            AudioLanguageProcessor model = new AudioLanguageProcessor(1, 1, 0, 1, transformer());
            return results(model.align(signal(1, 0), signal(1, 0.1)), model.similarity(signal(1, 0), signal(1, 0.1)),
                    model.predict(signal(1, 0, 1, 0.1)));
        });
        // E29.9
        calls.put("com.merlab.signals.nn.processor.SpeechLanguageProcessor", () -> {
            SpeechLanguageProcessor model = new SpeechLanguageProcessor(1, 1, 0.5, 1, transformer());
            return results(model.encodeSpeech(signal(1, 0, 1, 0)), model.align(signal(1, 0, 1, 0), signal(1, 0, 1, 0.1)),
                    model.similarity(signal(1, 0, 1, 0), signal(1, 0, 1, 0.1)), model.predict(signal(1, 0, 1, 0.1)));
        });
        // E29.10
        calls.put("com.merlab.signals.nn.processor.VideoLanguageProcessor", () -> {
            VideoLanguageProcessor model = new VideoLanguageProcessor(1, 1, 1, transformer());
            List<Signal> frames = List.of(signal(1, 0), signal(0.5, 0.5));
            return results(model.encodeVideo(frames), model.align(frames, signal(1, 0.1)), model.similarity(frames,
                    signal(1, 0.1)),
                    model.predict(signal(1, 0, 1, 0.1)));
        });
        // E29.11
        calls.put("com.merlab.signals.nn.processor.MultimodalLLMBoundaryProcessor", () -> {
            MultimodalLLMBoundaryProcessor model = new MultimodalLLMBoundaryProcessor("llama3",
                    new MultimodalTransformerProcessor(fusion(), transformer()));
            return results(model.encodeContext(signal(1, 0), signal(0, 1)), model.buildPrompt("Describe the image",
                    signal(1, 0), signal(0, 1)),
                    model.predict(signal(1, 0, 0, 1)));
        });
        calls.put("com.merlab.signals.nn.processor.MultimodalLLMBoundaryProcessor defaults",
                () -> results(MultimodalLLMBoundaryProcessor.defaults("llama3").predict(signal(1, 0, 0, 1))));
        // E29.12
        calls.put("com.merlab.signals.ml.MultimodalMixtureOfExpertsProcessor", () -> {
            MultimodalMixtureOfExpertsProcessor model = new MultimodalMixtureOfExpertsProcessor(List.of(expert(),
                    expert()), v(1, 0.5), 1, 1);
            List<double[]> modalities = List.of(v(1, 0), v(0, 1));
            return results(model.predict(modalities), model.selectedModalities(modalities));
        });
    }

    private static MultimodalProcessor fusion() {
        return new MultimodalProcessor(1, 1, 0, 1);
    }

    private static TransformerProcessor transformer() {
        return new TransformerProcessor(1, 0.5, 0);
    }

    private static VisionLanguageProcessor visionLanguage() {
        return new VisionLanguageProcessor(1, 1, 0, 1, transformer());
    }

    private static TrainableMixtureOfExpertsProcessor expert() {
        return TrainableMixtureOfExpertsProcessor.random(2, 1, 2, 1, 1, 0.5);
    }

    private static double[] v(double... values) {
        return values;
    }
}
