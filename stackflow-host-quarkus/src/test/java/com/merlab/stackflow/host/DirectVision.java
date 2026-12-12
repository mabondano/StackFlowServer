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

import static com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor.Activation.IDENTITY;
import static com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor.Activation.RELU;
import static com.merlab.stackflow.host.DirectAlgorithms.results;
import static com.merlab.stackflow.host.DirectAlgorithms.signal;

import com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor;
import com.merlab.signals.ml.DeiTProcessor;
import com.merlab.signals.ml.EncoderTransformerProcessor;
import com.merlab.signals.ml.FastRCNNProcessor;
import com.merlab.signals.ml.FasterRCNNProcessor;
import com.merlab.signals.ml.FullyConvolutionalNetworkProcessor;
import com.merlab.signals.ml.MaskRCNNProcessor;
import com.merlab.signals.ml.MobileNetProcessor;
import com.merlab.signals.ml.RCNNProcessor;
import com.merlab.signals.ml.SwinTransformerProcessor;
import com.merlab.signals.ml.TransformerProcessor;
import com.merlab.signals.ml.UNetProcessor;
import com.merlab.signals.ml.VisionTransformerProcessor;
import com.merlab.signals.ml.XceptionProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} to segment, detect and read images with Transformers (E19). */
final class DirectVision {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.DeiTProcessor",
            "com.merlab.signals.ml.FastRCNNProcessor",
            "com.merlab.signals.ml.FasterRCNNProcessor",
            "com.merlab.signals.ml.FullyConvolutionalNetworkProcessor",
            "com.merlab.signals.ml.MaskRCNNProcessor",
            "com.merlab.signals.ml.RCNNProcessor",
            "com.merlab.signals.ml.SwinTransformerProcessor",
            "com.merlab.signals.ml.UNetProcessor",
            "com.merlab.signals.ml.VisionTransformerProcessor");

    private DirectVision() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E19.1
        calls.put("com.merlab.signals.ml.UNetProcessor", () -> {
            UNetProcessor model = new UNetProcessor(new MobileNetProcessor(block(), true),
                    new MobileNetProcessor(block(), false),
                    0.5);
            return results(model.apply(List.of(signal(1, 2, 3), signal(3, 2, 1))), model.encoderChannels(),
                    model.decoderChannels());
        });
        // E19.2
        calls.put("com.merlab.signals.ml.FullyConvolutionalNetworkProcessor", () -> {
            FullyConvolutionalNetworkProcessor model = new FullyConvolutionalNetworkProcessor(List.of(
                    new ConvolutionalNeuralNetworkProcessor(new double[][] {{-1, 1}, {0.5, 0.5}}, new double[] {0, 0},
                            1, RELU),
                    new ConvolutionalNeuralNetworkProcessor(List.of(new ConvolutionalNeuralNetworkProcessor.LayerConfig(
                            new double[][][] {{{1}, {1}}}, new double[] {0}, 1, IDENTITY)))));
            return results(model.apply(signal(0, 0, 1, 1, 0, 0)), model.applyChannels(List.of(signal(0, 0, 1, 1, 0, 0))),
                    model.layerCount());
        });
        // E19.3
        calls.put("com.merlab.signals.ml.RCNNProcessor", () -> {
            RCNNProcessor model = proposer();
            return results(model.detect(signal(0, 0, 1, 1, 0, 0, 2, 2)).stream().map(found -> Map.of("start",
                    found.start(), "end", found.end(),
                    "score", found.score())).toList(), model.windowLength());
        });
        // E19.4
        calls.put("com.merlab.signals.ml.FastRCNNProcessor", () -> {
            FastRCNNProcessor model = classifier();
            return results(model.classify(List.of(signal(0, 0), signal(1, 1), signal(0, 1), signal(2, 2))).stream()
                    .map(found -> Map.of("regionIndex", found.regionIndex(), "score", found.score())).toList(),
                    model.threshold());
        });
        // E19.5
        calls.put("com.merlab.signals.ml.FasterRCNNProcessor", () -> results(new FasterRCNNProcessor(proposer(),
                classifier()).detect(signal(0, 0, 1, 1, 0, 0, 2, 2)).stream()
                .map(found -> Map.of("start", found.start(), "end", found.end(), "score", found.score())).toList()));
        // E19.6
        calls.put("com.merlab.signals.ml.MaskRCNNProcessor", () -> {
            MaskRCNNProcessor model = new MaskRCNNProcessor(new FasterRCNNProcessor(proposer(), classifier()), 0.5);
            return results(model.detect(signal(0, 0, 1, 1, 0, 0, 2, 2)).stream().map(found -> Map.of("start",
                    found.start(), "end", found.end(),
                    "score", found.score(), "mask", found.mask())).toList(), model.maskThreshold());
        });
        // E19.7
        calls.put("com.merlab.signals.ml.VisionTransformerProcessor", () -> {
            VisionTransformerProcessor model = new VisionTransformerProcessor(2, encoder());
            return results(model.encode(signal(1, 2, 3, 4, 5, 6)), model.encode(new double[][] {{1, 2, 3, 4}, {5, 6, 7, 8}}),
                    model.encode(List.of(signal(1, 2, 3, 4))), model.patchSize());
        });
        calls.put("com.merlab.signals.ml.VisionTransformerProcessor patches", () -> {
            VisionTransformerProcessor model = new VisionTransformerProcessor(1, 2, encoder());
            return results(model.encode(new double[][] {{1, 2, 3, 4}, {5, 6, 7, 8}}), model.patchHeight(),
                    model.patchWidth());
        });
        // E19.8
        calls.put("com.merlab.signals.ml.SwinTransformerProcessor", () -> {
            SwinTransformerProcessor model = new SwinTransformerProcessor(2, 1, 1);
            return results(model.apply(signal(1, 2, 3, 10)), model.apply(List.of(signal(1, 2, 3, 10))), model.shiftSize());
        });
        // E19.9
        calls.put("com.merlab.signals.ml.DeiTProcessor", () -> {
            DeiTProcessor model = new DeiTProcessor(new VisionTransformerProcessor(2, encoder()), 1, 0, 0.5);
            return results(model.studentEncoding(signal(1, 2, 3, 4)), model.teacherSignal(signal(1, 2, 3, 4)),
                    model.distilledRepresentation(signal(1, 2, 3, 4)), model.hasTeacherModel());
        });
        calls.put("com.merlab.signals.ml.DeiTProcessor teacher", () -> {
            DeiTProcessor model = new DeiTProcessor(new VisionTransformerProcessor(2, encoder()),
                    new VisionTransformerProcessor(1, encoder()), 1, 0, 0.5);
            return results(model.teacherSignal(signal(1, 2, 3, 4)), model.distilledRepresentation(signal(1, 2, 3, 4)));
        });
    }

    /** The sum of a window minus 1, never below 0. */
    private static ConvolutionalNeuralNetworkProcessor window() {
        return new ConvolutionalNeuralNetworkProcessor(new double[][] {{1, 1}}, new double[] {-1}, 1, RELU);
    }

    private static RCNNProcessor proposer() {
        return new RCNNProcessor(window(), 2, 1, 0.5);
    }

    private static FastRCNNProcessor classifier() {
        return new FastRCNNProcessor(window(), 0.5);
    }

    /** One filter per channel (2 and 0.5), then the sum and the difference of the channels. */
    private static XceptionProcessor block() {
        return new XceptionProcessor(new double[][] {{2}, {0.5}}, new double[][] {{1, 1}, {1, -1}}, new double[] {0, 0}, 1,
                XceptionProcessor.Activation.RELU);
    }

    private static EncoderTransformerProcessor encoder() {
        return new EncoderTransformerProcessor(List.of(new TransformerProcessor(1, 0.5, 0)));
    }
}
