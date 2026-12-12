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

import com.merlab.signals.ml.DiffusionDenoiserModel;
import com.merlab.signals.ml.DiffusionDenoiserTrainer;
import com.merlab.signals.ml.DiffusionDenoisingProcessor;
import com.merlab.signals.ml.NADEProcessor;
import com.merlab.signals.ml.NormalizingFlowProcessor;
import com.merlab.signals.ml.PixelCNNProcessor;
import com.merlab.signals.ml.PixelCNNTrainer;
import com.merlab.signals.ml.PixelRNNProcessor;
import com.merlab.signals.ml.PixelRNNTrainer;
import com.merlab.signals.ml.TransformerProcessor;
import com.merlab.signals.nn.processor.ConditionalDiffusionProcessor;
import com.merlab.signals.nn.processor.ConsistencyModelProcessor;
import com.merlab.signals.nn.processor.DDIMProcessor;
import com.merlab.signals.nn.processor.DDPMProcessor;
import com.merlab.signals.nn.processor.DiffusionTransformerProcessor;
import com.merlab.signals.nn.processor.LatentDiffusionProcessor;
import com.merlab.signals.nn.processor.RectifiedFlowProcessor;
import com.merlab.signals.nn.processor.SchrodingerBridgeProcessor;
import com.merlab.signals.nn.processor.ScoreBasedModelProcessor;
import com.merlab.signals.nn.processor.ScoreBasedSDEProcessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with diffusion and other generative models (E22). */
final class DirectDiffusion {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.DiffusionDenoisingProcessor",
            "com.merlab.signals.ml.DiffusionDenoiserModel",
            "com.merlab.signals.ml.DiffusionDenoiserTrainer",
            "com.merlab.signals.nn.processor.DDPMProcessor",
            "com.merlab.signals.nn.processor.DDIMProcessor",
            "com.merlab.signals.nn.processor.ScoreBasedModelProcessor",
            "com.merlab.signals.nn.processor.ScoreBasedSDEProcessor",
            "com.merlab.signals.nn.processor.LatentDiffusionProcessor",
            "com.merlab.signals.nn.processor.ConditionalDiffusionProcessor",
            "com.merlab.signals.nn.processor.DiffusionTransformerProcessor",
            "com.merlab.signals.nn.processor.ConsistencyModelProcessor",
            "com.merlab.signals.nn.processor.RectifiedFlowProcessor",
            "com.merlab.signals.nn.processor.SchrodingerBridgeProcessor",
            "com.merlab.signals.ml.NormalizingFlowProcessor",
            "com.merlab.signals.ml.NADEProcessor",
            "com.merlab.signals.ml.PixelCNNProcessor",
            "com.merlab.signals.ml.PixelCNNTrainer",
            "com.merlab.signals.ml.PixelRNNProcessor",
            "com.merlab.signals.ml.PixelRNNTrainer");

    private static final List<double[]> CLEAN = List.of(v(1, 1, 0, 0), v(0, 0, 1, 1));
    private static final List<double[]> PIXELS = List.of(v(1, 0, 1, 0, 1, 0), v(0, 1, 0, 1, 0, 1));

    private DirectDiffusion() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E22.1
        calls.put("com.merlab.signals.ml.DiffusionDenoisingProcessor", () -> {
            DiffusionDenoisingProcessor model = diffusion();
            DiffusionDenoiserTrainer.TrainingResult result = new DiffusionDenoiserTrainer(200, 0.05, 7).train(model, CLEAN);
            return results(Map.of("model", DirectRecurrent.state(result.model()), "loss", result.loss(), "epochs",
                    result.epochs()),
                    model.beta(1), model.alphaBar(2), model.addNoise(v(1, 1, 0, 0), 2),
                    model.denoiseStep(v(1, 1, 0, 0), 2, v(0, 0, 0, 0)), model.reconstruct(v(1, 1, 0, 0), zero()));
        });
        calls.put("com.merlab.signals.ml.DiffusionDenoiserModel",
                () -> results(new DiffusionDenoiserModel(new double[][] {{0.5, 0.5}, {0.5, 0.5}, {0.5, 0.5}},
                new double[][] {{0, 0}, {0, 0}, {0, 0}}).predict(v(1, 2), 1)));
        calls.put("com.merlab.signals.ml.DiffusionDenoiserTrainer", () -> {
            DiffusionDenoiserTrainer.TrainingResult result = new DiffusionDenoiserTrainer(200, 0.05,
                    7).train(diffusion(), CLEAN);
            return results(Map.of("model", DirectRecurrent.state(result.model()), "loss", result.loss(), "epochs",
                    result.epochs()),
                    DiffusionDenoiserTrainer.noiseLoss(diffusion(), zero(), CLEAN, 7));
        });
        // E22.2
        calls.put("com.merlab.signals.nn.processor.DDPMProcessor", () -> {
            DDPMProcessor model = new DDPMProcessor(10, 0.01, 0.2, 0.5);
            return results(model.predict(signal(1, 2)), model.addNoise(v(1, 1), 5, v(0.5, -0.5)), model.sample(3, 7),
                    model.reverseStep(v(1, 1), 5), model.reverse(v(1, 1), 5));
        });
        // E22.3
        calls.put("com.merlab.signals.nn.processor.DDIMProcessor", () -> {
            DDIMProcessor model = new DDIMProcessor(10, 0.01, 0.2, 0.5);
            return results(model.predict(signal(1, 2)), model.sample(3, 7, 5), model.reverseStep(v(1, 1), 5, 2));
        });
        // E22.4
        calls.put("com.merlab.signals.nn.processor.ScoreBasedModelProcessor", () -> {
            ScoreBasedModelProcessor model = new ScoreBasedModelProcessor(0.1, 1, 1);
            return results(model.predict(signal(1, 2)), model.score(1, 0.5), model.langevinSample(3, 5, 7));
        });
        calls.put("com.merlab.signals.nn.processor.ScoreBasedSDEProcessor", () -> {
            ScoreBasedSDEProcessor model = new ScoreBasedSDEProcessor(0.1, 1, 1, 1);
            return results(model.predict(signal(1, 2)), model.score(1, 0.5), model.diffusion(0.5),
                    model.reverseSample(3, 5, 7));
        });
        // E22.5
        calls.put("com.merlab.signals.nn.processor.LatentDiffusionProcessor", () -> {
            LatentDiffusionProcessor model = new LatentDiffusionProcessor(10, 0.01, 0.2, 0.5, 0, 0.5);
            return results(model.predict(signal(1, 2)), model.encode(signal(2, 4)), model.decode(signal(1, 2)),
                    model.addNoise(v(1, 1), 5, v(0.5, -0.5)), model.sample(3, 7));
        });
        // E22.6
        calls.put("com.merlab.signals.nn.processor.ConditionalDiffusionProcessor", () -> {
            ConditionalDiffusionProcessor model = new ConditionalDiffusionProcessor(10, 0.01, 0.2, 1, 0.5);
            return results(model.predict(signal(1, -1)), model.addNoise(v(1, 1), 5, v(0.5, -0.5), 1),
                    model.reverseStep(v(1, 1), 5, 1),
                    model.sample(3, 1, 7), model.sample(3, -1, 7));
        });
        // E22.7
        calls.put("com.merlab.signals.nn.processor.DiffusionTransformerProcessor", () -> {
            DiffusionTransformerProcessor model = new DiffusionTransformerProcessor(10, 0.01, 0.2, 0.1, 1,
                    new TransformerProcessor(1, 0.5, 0));
            return results(model.predict(signal(1, 2)), model.denoise(signal(1, 1), 5, 1), model.sample(3, 1, 7));
        });
        // E22.8
        calls.put("com.merlab.signals.nn.processor.ConsistencyModelProcessor", () -> {
            ConsistencyModelProcessor model = new ConsistencyModelProcessor(0.1, 1, 1, 0.5);
            return results(model.predict(signal(1, 2)), model.consistency(signal(1, 2), 0.5), model.sample(3, 2, 7));
        });
        // E22.9
        calls.put("com.merlab.signals.nn.processor.RectifiedFlowProcessor", () -> {
            RectifiedFlowProcessor model = new RectifiedFlowProcessor(10, 1, 1);
            return results(model.predict(signal(1, 2)), model.transport(signal(0, 0), 2), model.velocity(0, 0.5, 2),
                    model.sample(3, 2, 7));
        });
        // E22.10
        calls.put("com.merlab.signals.nn.processor.SchrodingerBridgeProcessor", () -> {
            SchrodingerBridgeProcessor model = new SchrodingerBridgeProcessor(10, 1, 0.1);
            return results(model.predict(signal(1, 2)), model.interpolate(signal(0, 0), signal(2, 4), 0.5),
                    model.sample(3, 0, 2, 7));
        });
        // E22.11
        calls.put("com.merlab.signals.ml.NormalizingFlowProcessor", () -> {
            NormalizingFlowProcessor model = NormalizingFlowProcessor.fitStandardizingFlow(new double[][] {{1, 10}, {3,
                    20}, {5, 30}});
            return results(model.forward(v(3, 20)), model.inverse(v(0, 0)), model.forwardAll(new double[][] {{1, 10},
                    {5, 30}}),
                    model.inverseAll(new double[][] {{1, 1}}), model.logProbability(v(3, 20)), model.logAbsDeterminant());
        });
        calls.put("com.merlab.signals.ml.NADEProcessor", () -> {
            NADEProcessor model = NADEProcessor.train(new double[][] {{1, 1, 0}, {1, 1, 0}, {0, 0, 1}, {1, 1, 0}}, 300, 0.5);
            return results(model.probabilities(v(1, 1, 0)), model.logLikelihood(v(1, 1, 0)),
                    model.logLikelihoods(new double[][] {{1, 1, 0}, {1, 0, 1}}),
                    model.averageNegativeLogLikelihood(new double[][] {{1, 1, 0}, {0, 0, 1}}), model.sample(7));
        });
        // E22.12
        calls.put("com.merlab.signals.ml.PixelCNNProcessor", () -> {
            PixelCNNProcessor model = new PixelCNNProcessor(v(2), -1);
            List<Object> results = new ArrayList<>(results(model.probabilities(v(1, 0, 1, 1)), model.logLikelihood(v(1,
                    0, 1, 1)),
                    model.probabilitiesAll(new double[][] {{1, 0, 1}}), model.logLikelihoods(new double[][] {{1, 0, 1},
                            {1, 1, 1}}),
                    model.averageNegativeLogLikelihood(new double[][] {{1, 0, 1}}), model.sample(4, 7), null));
            model.updateParameters(v(-2), 1);
            results.add(model.probabilities(v(1, 0, 1, 1)));
            results.add(null);
            results.add(new PixelCNNTrainer().train(model, PIXELS, 300, 0.5).probabilities(v(1, 0, 1, 1)));
            return results;
        });
        calls.put("com.merlab.signals.ml.PixelCNNTrainer", () -> {
            PixelCNNTrainer trainer = new PixelCNNTrainer();
            return results(DirectRecurrent.state(trainer.train(PIXELS, 1, 300, 0.5)),
                    DirectRecurrent.state(trainer.train(new PixelCNNProcessor(v(0), 0), PIXELS, 300, 0.5)));
        });
        // E22.13
        calls.put("com.merlab.signals.ml.PixelRNNProcessor", () -> {
            PixelRNNProcessor model = new PixelRNNProcessor(2, 0.5, -1);
            List<Object> results = new ArrayList<>(results(model.probabilities(v(1, 0, 1, 1)), model.logLikelihood(v(1,
                    0, 1, 1)),
                    model.probabilitiesAll(new double[][] {{1, 0, 1}}), model.logLikelihoods(new double[][] {{1, 0, 1},
                            {1, 1, 1}}),
                    model.averageNegativeLogLikelihood(new double[][] {{1, 0, 1}}), model.sample(4, 7), null));
            model.updateParameters(-2, 0, 1);
            results.add(model.probabilities(v(1, 0, 1, 1)));
            results.add(null);
            results.add(new PixelRNNTrainer().train(model, PIXELS, 300, 0.5).probabilities(v(1, 0, 1, 1)));
            return results;
        });
        calls.put("com.merlab.signals.ml.PixelRNNTrainer", () -> {
            PixelRNNTrainer trainer = new PixelRNNTrainer();
            return results(DirectRecurrent.state(trainer.train(PIXELS, 300, 0.5)),
                    DirectRecurrent.state(trainer.train(new PixelRNNProcessor(0, 0, 0), PIXELS, 300, 0.5)));
        });
    }

    private static DiffusionDenoisingProcessor diffusion() {
        return new DiffusionDenoisingProcessor(3, 0.1, 0.3, 7);
    }

    /** A denoiser that always predicts no noise. */
    private static DiffusionDenoiserModel zero() {
        return new DiffusionDenoiserModel(new double[3][4], new double[3][4]);
    }

    private static double[] v(double... values) {
        return values;
    }
}
