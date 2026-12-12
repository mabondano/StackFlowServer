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

import static com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor.Activation.RELU;
import static com.merlab.stackflow.host.DirectAlgorithms.results;
import static com.merlab.stackflow.host.DirectAlgorithms.signal;

import com.merlab.signals.ml.AlexNetProcessor;
import com.merlab.signals.ml.ConvNeXtProcessor;
import com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor;
import com.merlab.signals.ml.DenseNetProcessor;
import com.merlab.signals.ml.EfficientNetProcessor;
import com.merlab.signals.ml.InceptionProcessor;
import com.merlab.signals.ml.LeNetProcessor;
import com.merlab.signals.ml.MobileNetProcessor;
import com.merlab.signals.ml.ResNetProcessor;
import com.merlab.signals.ml.ShuffleNetProcessor;
import com.merlab.signals.ml.VGGProcessor;
import com.merlab.signals.ml.XceptionProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with convolutional networks (E18). */
final class DirectImage {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.AlexNetProcessor",
            "com.merlab.signals.ml.ConvNeXtProcessor",
            "com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor",
            "com.merlab.signals.ml.DenseNetProcessor",
            "com.merlab.signals.ml.EfficientNetProcessor",
            "com.merlab.signals.ml.InceptionProcessor",
            "com.merlab.signals.ml.LeNetProcessor",
            "com.merlab.signals.ml.MobileNetProcessor",
            "com.merlab.signals.ml.ResNetProcessor",
            "com.merlab.signals.ml.ShuffleNetProcessor",
            "com.merlab.signals.ml.VGGProcessor",
            "com.merlab.signals.ml.XceptionProcessor");

    private static final double[][] HEAD = {{1, 0}, {0, 1}};

    private DirectImage() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E18.1
        calls.put("com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor", () -> {
            ConvolutionalNeuralNetworkProcessor model = new ConvolutionalNeuralNetworkProcessor(
                    new double[][] {{-1, 1}, {0.5, 0.5}}, new double[] {0, 0}, 1, RELU);
            return results(model.apply(signal(0, 0, 1, 1, 0, 0)), model.apply(List.of(signal(0, 1, 0, 1, 0, 1))),
                    model.filterCount(), model.kernelLength());
        });
        calls.put("com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor layers", () -> {
            ConvolutionalNeuralNetworkProcessor model = new ConvolutionalNeuralNetworkProcessor(List.of(twoFilters(),
                    new ConvolutionalNeuralNetworkProcessor.LayerConfig(new double[][][] {{{1, 0}, {0, 1}}},
                            new double[] {0}, 2,
                            ConvolutionalNeuralNetworkProcessor.Activation.IDENTITY)));
            return results(model.apply(signal(0, 0, 1, 1, 0, 0)), model.layerCount(), model.outputChannelCount());
        });
        // E18.2
        calls.put("com.merlab.signals.ml.LeNetProcessor", () -> {
            LeNetProcessor model = new LeNetProcessor(List.of(twoFilters()), HEAD, new double[] {0, 0});
            return results(model.predict(signal(0, 0, 1, 1, 0, 0)), model.predict(signal(1, 1, 1, 1, 1, 1)),
                    model.convolutionLayerCount(),
                    model.outputWidth());
        });
        // E18.3
        calls.put("com.merlab.signals.ml.AlexNetProcessor", () -> {
            AlexNetProcessor model = new AlexNetProcessor(List.of(twoFilters()), HEAD, new double[] {0, 0});
            return results(model.predict(signal(0, 0, 1, 1, 0, 0)), model.predict(signal(1, 1, 1, 1, 1, 1)),
                    model.convolutionLayerCount(),
                    model.outputWidth());
        });
        // E18.4
        calls.put("com.merlab.signals.ml.VGGProcessor", () -> {
            VGGProcessor model = new VGGProcessor(List.of(twoFilters()), HEAD, new double[] {0, 0});
            return results(model.predict(signal(0, 0, 1, 1, 0, 0)), model.predict(signal(1, 1, 1, 1, 1, 1)),
                    model.convolutionLayerCount(),
                    model.outputWidth());
        });
        // E18.5
        calls.put("com.merlab.signals.ml.InceptionProcessor", () -> {
            InceptionProcessor model = new InceptionProcessor(List.of(
                    new ConvolutionalNeuralNetworkProcessor(new double[][] {{-1, 1}}, new double[] {0}, 1, RELU),
                    new ConvolutionalNeuralNetworkProcessor(new double[][] {{0.5, 0.5}}, new double[] {0}, 1, RELU)),
                            HEAD, new double[] {0, 0});
            return results(model.predict(signal(0, 0, 1, 1, 0, 0)), model.branchCount());
        });
        // E18.6
        calls.put("com.merlab.signals.ml.ResNetProcessor", () -> {
            ResNetProcessor model = new ResNetProcessor(List.of(new ConvolutionalNeuralNetworkProcessor.LayerConfig(
                    new double[][][] {{{1}}}, new double[] {0}, 1, RELU)), 1, 0, ResNetProcessor.Activation.RELU);
            return results(model.predict(signal(0, -1, 1, 2)), model.skipScale());
        });
        // E18.7
        calls.put("com.merlab.signals.ml.DenseNetProcessor", () -> {
            DenseNetProcessor model = new DenseNetProcessor(List.of(
                    new ConvolutionalNeuralNetworkProcessor(new double[][] {{2}}, new double[] {0}, 1, RELU),
                    new ConvolutionalNeuralNetworkProcessor(List.of(new ConvolutionalNeuralNetworkProcessor.LayerConfig(
                            new double[][][] {{{1}, {-1}}}, new double[] {0}, 1, RELU)))), HEAD, new double[] {0, 0});
            return results(model.predict(signal(0, 0, 1, 1, 0, 0)), model.predict(signal(0, 0, -1, -1, 0, 0)),
                    model.blockCount());
        });
        // E18.8
        calls.put("com.merlab.signals.ml.XceptionProcessor", () -> {
            XceptionProcessor model = block();
            return results(model.apply(List.of(signal(1, 2, 3), signal(3, 2, 1))), model.inputChannels(),
                    model.outputChannels());
        });
        // E18.9
        calls.put("com.merlab.signals.ml.MobileNetProcessor", () -> {
            MobileNetProcessor model = new MobileNetProcessor(block(), true);
            return results(model.apply(List.of(signal(1, 2, 3), signal(3, 2, 1))), model.usesResidual());
        });
        // E18.10
        calls.put("com.merlab.signals.ml.ShuffleNetProcessor", () -> {
            ShuffleNetProcessor model = new ShuffleNetProcessor(block(), 2);
            return results(model.apply(List.of(signal(1, 2, 3), signal(3, 2, 1))), model.groups());
        });
        // E18.11
        calls.put("com.merlab.signals.ml.EfficientNetProcessor", () -> {
            EfficientNetProcessor model = new EfficientNetProcessor(List.of(new MobileNetProcessor(block(), true)), 2, 1);
            return results(model.apply(List.of(signal(1, 2, 3), signal(3, 2, 1))), model.depthRepeats(), model.stageCount());
        });
        // E18.12
        calls.put("com.merlab.signals.ml.ConvNeXtProcessor", () -> {
            ConvNeXtProcessor model = new ConvNeXtProcessor(new MobileNetProcessor(block(), false), 0.5, true);
            return results(model.apply(List.of(signal(1, 2, 3), signal(3, 2, 1))), model.layerScale());
        });
    }

    /** Where the signal rises, and the signal smoothed. */
    private static ConvolutionalNeuralNetworkProcessor.LayerConfig twoFilters() {
        return new ConvolutionalNeuralNetworkProcessor.LayerConfig(new double[][][] {{{-1, 1}}, {{0.5, 0.5}}},
                new double[] {0, 0}, 1, RELU);
    }

    /** One filter per channel (2 and 0.5), then the sum and the difference of the channels. */
    private static XceptionProcessor block() {
        return new XceptionProcessor(new double[][] {{2}, {0.5}}, new double[][] {{1, 1}, {1, -1}}, new double[] {0, 0}, 1,
                XceptionProcessor.Activation.RELU);
    }
}
