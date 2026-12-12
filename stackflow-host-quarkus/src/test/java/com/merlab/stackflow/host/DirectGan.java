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

import com.merlab.signals.ml.BigGANProcessor;
import com.merlab.signals.ml.ConditionalGANTrainer;
import com.merlab.signals.ml.CycleGANProcessor;
import com.merlab.signals.ml.DeepConvolutionalGANProcessor;
import com.merlab.signals.ml.LinearGANDiscriminator;
import com.merlab.signals.ml.LinearGANGenerator;
import com.merlab.signals.ml.Pix2PixProcessor;
import com.merlab.signals.ml.ProgressiveGANProcessor;
import com.merlab.signals.ml.StyleGANProcessor;
import com.merlab.signals.ml.VectorGANTrainer;
import com.merlab.signals.ml.WassersteinGANProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with generative adversarial networks (E21). */
final class DirectGan {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.BigGANProcessor",
            "com.merlab.signals.ml.ConditionalGANTrainer",
            "com.merlab.signals.ml.CycleGANProcessor",
            "com.merlab.signals.ml.DeepConvolutionalGANProcessor",
            "com.merlab.signals.ml.LinearGANDiscriminator",
            "com.merlab.signals.ml.LinearGANGenerator",
            "com.merlab.signals.ml.Pix2PixProcessor",
            "com.merlab.signals.ml.ProgressiveGANProcessor",
            "com.merlab.signals.ml.StyleGANProcessor",
            "com.merlab.signals.ml.VectorGANTrainer",
            "com.merlab.signals.ml.WassersteinGANProcessor");

    private DirectGan() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E21.1
        calls.put("com.merlab.signals.ml.LinearGANGenerator", () -> {
            LinearGANGenerator model = new LinearGANGenerator(new double[][] {{1}, {2}}, v(0, 1));
            return results(model.generate(v(3)), model.noiseSize(), model.outputSize());
        });
        calls.put("com.merlab.signals.ml.LinearGANDiscriminator", () -> {
            LinearGANDiscriminator model = new LinearGANDiscriminator(v(1, 1), -4);
            return results(model.probability(v(2, 2)), model.probability(v(0, 0)));
        });
        calls.put("com.merlab.signals.ml.VectorGANTrainer",
                () -> results(new VectorGANTrainer(new LinearGANGenerator(new double[][] {{0.1}, {0.1}}, v(0, 0)),
                new LinearGANDiscriminator(v(0.1, 0.1), 0), 0.05).train(List.of(v(2, 2), v(2.1, 1.9), v(1.9, 2.1), v(2,
                        2.2)), 500, 7)));
        // E21.2
        calls.put("com.merlab.signals.ml.ConditionalGANTrainer", () -> {
            ConditionalGANTrainer model = new ConditionalGANTrainer(new LinearGANGenerator(new double[][] {{0.1, 0.1},
                    {0.1, 0.1}},
                    v(0, 0)), new LinearGANDiscriminator(v(0.1, 0.1, 0.1), 0), 1, 0.05);
            return results(model.train(List.of(v(1, 1), v(3, 3), v(1, 1), v(3, 3)), List.of(v(0), v(1), v(0), v(1)),
                    500, 7), model.generate(v(0.5), v(1)),
                    model.generateAll(List.of(v(0.5), v(0.5)), List.of(v(0), v(1))),
                            model.generateForConditions(List.of(v(0), v(1)), 7),
                    model.conditionalProbability(v(3, 3), v(1)));
        });
        // E21.3
        calls.put("com.merlab.signals.ml.DeepConvolutionalGANProcessor", () -> {
            DeepConvolutionalGANProcessor model = DeepConvolutionalGANProcessor.randomModel(2, 4, 2, 1, 7, 0.5);
            return results(model.generate(v(1, 0)), model.generateAll(new double[][] {{1, 0}, {0, 1}}), model.sample(3),
                    model.sampleAll(2, 3),
                    model.realProbability(signal(1, 1, 0, 0)), model.realProbabilities(List.of(signal(1, 1, 0, 0))));
        });
        // E21.4
        calls.put("com.merlab.signals.ml.WassersteinGANProcessor", () -> {
            WassersteinGANProcessor model = new WassersteinGANProcessor(new LinearGANGenerator(new double[][] {{1},
                    {1}}, v(0, 0)),
                    v(1, 1), 0);
            return results(model.generate(v(2)), model.generateAll(new double[][] {{1}, {2}}), model.criticScore(v(2, 2)),
                    model.wassersteinEstimate(List.of(v(2, 2)), List.of(v(1, 1))), model.sample(3), model.sampleAll(2,
                            3), model.criticScores(List.of(v(1, 1), v(2, 2))));
        });
        // E21.5
        calls.put("com.merlab.signals.ml.Pix2PixProcessor", () -> {
            Pix2PixProcessor model = Pix2PixProcessor.fitPairedLinear(List.of(v(1, 0), v(0, 1), v(1, 1)), List.of(v(2,
                    0), v(0, 2), v(2, 2)));
            List<double[]> one = List.of(v(1, 0));
            List<double[]> two = List.of(v(2, 0));
            return results(model.translate(v(3, 1)), model.translateAll(one), model.pairedL1Loss(one, two),
                    model.pairedMseLoss(one, two), model.realPairProbability(v(1, 0), v(2, 0)),
                    model.generatedPairProbability(v(1, 0)), model.realPairProbabilities(one, two),
                    model.generatedPairProbabilities(one));
        });
        // E21.6
        calls.put("com.merlab.signals.ml.CycleGANProcessor", () -> {
            CycleGANProcessor model = CycleGANProcessor.fitPairedLinear(List.of(v(1, 0), v(0, 1), v(1, 1)), List.of(v(2,
                    0), v(0, 2), v(2, 2)));
            return results(model.translateAtoB(v(3, 1)), model.translateBtoA(v(6, 2)),
                    model.translateAllAtoB(List.of(v(1, 0))),
                    model.translateAllBtoA(List.of(v(2, 0))), model.cycleAtoA(v(3, 1)), model.cycleBtoB(v(6, 2)),
                    model.cycleConsistencyLoss(List.of(v(3, 1)), List.of(v(6, 2))));
        });
        // E21.7
        calls.put("com.merlab.signals.ml.ProgressiveGANProcessor", () -> {
            ProgressiveGANProcessor model = ProgressiveGANProcessor.randomProgression(2, new int[] {2, 4}, 7, 0.5);
            return results(model.generate(v(1, 0)), model.generateWithTransitionBlend(v(1, 0), 0.5),
                    model.generateStages(v(1, 0)), model.generateAll(new double[][] {{1, 0}, {0, 1}}));
        });
        // E21.8
        calls.put("com.merlab.signals.ml.StyleGANProcessor", () -> {
            StyleGANProcessor model = StyleGANProcessor.randomModel(2, 1, 3, 7, 0.5);
            return results(model.synthesize(v(1, 0), v(1)), model.synthesizeWithStyleMix(v(1, 0), v(1), v(-1), 1),
                    model.synthesizeAll(new double[][] {{1, 0}}, new double[][] {{1}}), model.mixStyles(v(1), v(-1), 0.5),
                    model.sample(3, v(1)), model.sampleAll(3, new double[][] {{1}, {-1}}));
        });
        // E21.9
        calls.put("com.merlab.signals.ml.BigGANProcessor classes", () -> {
            BigGANProcessor model = BigGANProcessor.randomModel(2, 2, 1, 3, 1, 7, 0.5);
            return results(model.generate(v(1, 0), 1), model.generateAll(new double[][] {{1, 0}, {1, 0}}, new int[] {0, 1}),
                    model.sample(3, 0), model.sampleAll(3, new int[] {0, 1}));
        });
    }

    private static double[] v(double... values) {
        return values;
    }
}
