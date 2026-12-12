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
import static com.merlab.stackflow.host.DirectAlgorithms.results;
import static com.merlab.stackflow.host.DirectAlgorithms.signal;

import com.merlab.signals.core.Signal;
import com.merlab.signals.ml.BetaVariationalAutoencoderProcessor;
import com.merlab.signals.ml.ContractiveAutoencoderProcessor;
import com.merlab.signals.ml.ConvolutionalAutoencoderProcessor;
import com.merlab.signals.ml.ConvolutionalNeuralNetworkProcessor;
import com.merlab.signals.ml.DenoisingAutoencoderProcessor;
import com.merlab.signals.ml.MaskedAutoencoderProcessor;
import com.merlab.signals.ml.SparseAutoencoderProcessor;
import com.merlab.signals.ml.VariationalAutoencoderProcessor;
import com.merlab.signals.ml.VectorQuantizedVAEProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with autoencoders (E20). */
final class DirectAutoencoder {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.BetaVariationalAutoencoderProcessor",
            "com.merlab.signals.ml.ContractiveAutoencoderProcessor",
            "com.merlab.signals.ml.ConvolutionalAutoencoderProcessor",
            "com.merlab.signals.ml.DenoisingAutoencoderProcessor",
            "com.merlab.signals.ml.MaskedAutoencoderProcessor",
            "com.merlab.signals.ml.SparseAutoencoderProcessor",
            "com.merlab.signals.ml.VariationalAutoencoderProcessor",
            "com.merlab.signals.ml.VectorQuantizedVAEProcessor");

    private static final Signal[] SAMPLES = {signal(1, 1, 0, 0), signal(0, 0, 1, 1), signal(1, 1, 0, 0), signal(0, 0, 1, 1)};
    private static final Signal[] TWO = {signal(1, 1, 0, 0), signal(0, 0, 1, 1)};

    private DirectAutoencoder() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E20.1
        calls.put("com.merlab.signals.ml.SparseAutoencoderProcessor", () -> {
            SparseAutoencoderProcessor model = SparseAutoencoderProcessor.train(SAMPLES, 2, 500, 0.1, 0.001, 42);
            return results(model.encode(signal(1, 1, 0, 0)), model.decode(signal(1, 0)), model.reconstruct(signal(1, 1,
                    0, 0)),
                    model.reconstructAll(TWO));
        });
        // E20.2
        calls.put("com.merlab.signals.ml.DenoisingAutoencoderProcessor", () -> {
            DenoisingAutoencoderProcessor model = DenoisingAutoencoderProcessor.train(SAMPLES, 2, 500, 0.1, 0.001, 0.1, 42);
            return results(model.corrupt(signal(1, 1, 0, 0)), model.reconstruct(signal(1, 1, 0, 0)),
                    model.reconstructAll(TWO));
        });
        // E20.3
        calls.put("com.merlab.signals.ml.ContractiveAutoencoderProcessor", () -> {
            ContractiveAutoencoderProcessor model = ContractiveAutoencoderProcessor.train(SAMPLES, 2, 500, 0.1, 0.001,
                    0.01, 42);
            return results(model.reconstruct(signal(1, 1, 0, 0)), model.reconstructAll(TWO),
                    model.contractivePenalty(signal(0.5, 0.5)));
        });
        // E20.4
        calls.put("com.merlab.signals.ml.ConvolutionalAutoencoderProcessor", () -> {
            ConvolutionalAutoencoderProcessor model = new ConvolutionalAutoencoderProcessor(
                    new ConvolutionalNeuralNetworkProcessor(new double[][] {{0.5}}, new double[] {0}, 1, IDENTITY),
                    new ConvolutionalNeuralNetworkProcessor(new double[][] {{2}}, new double[] {0}, 1, IDENTITY));
            return results(model.reconstruct(signal(1, 1, 0, 0)), model.reconstructAll(new Signal[] {signal(1, 1, 0, 0)}),
                    model.primaryReconstruction(signal(1, 1, 0, 0)));
        });
        // E20.5
        calls.put("com.merlab.signals.ml.VariationalAutoencoderProcessor", () -> {
            VariationalAutoencoderProcessor model = vae();
            List<Signal> two = List.of(TWO);
            return results(model.reconstruct(two, 7), model.train(List.of(SAMPLES), 3000, 0.2, 0.1, 7),
                    model.reconstruct(two, 7),
                    model.reconstruct(two));
        });
        // E20.6
        calls.put("com.merlab.signals.ml.BetaVariationalAutoencoderProcessor", () -> {
            BetaVariationalAutoencoderProcessor model = new BetaVariationalAutoencoderProcessor(vae(), 4);
            return results(model.train(List.of(SAMPLES), 3000, 0.05, 7), model.reconstruct(List.of(TWO), 7), model.beta());
        });
        // E20.7
        calls.put("com.merlab.signals.ml.VectorQuantizedVAEProcessor", () -> {
            VectorQuantizedVAEProcessor model = VectorQuantizedVAEProcessor.train(SAMPLES, 2, 2, 1000, 0.1, 0.25, 1);
            return results(model.encode(signal(1, 1, 0, 0)), model.quantize(signal(1, 0)), model.decode(signal(1, 0)),
                    model.reconstruct(signal(1, 1, 0, 0)), model.reconstructAll(TWO));
        });
        // E20.8
        calls.put("com.merlab.signals.ml.MaskedAutoencoderProcessor", () -> {
            MaskedAutoencoderProcessor model = MaskedAutoencoderProcessor.train(SAMPLES, 2, 500, 0.1, 0.001, 0.5, 1);
            return results(model.mask(signal(1, 1, 0, 0)), model.reconstruct(signal(1, 1, 0, 0)), model.reconstructAll(TWO));
        });
    }

    private static VariationalAutoencoderProcessor vae() {
        return new VariationalAutoencoderProcessor(new double[][] {{0.5, 0.5, -0.5, -0.5}}, new double[] {0},
                new double[][] {{0, 0, 0, 0}}, new double[] {-4}, new double[][] {{0.1}, {0.1}, {-0.1}, {-0.1}},
                new double[] {0.5, 0.5, 0.5, 0.5});
    }
}
