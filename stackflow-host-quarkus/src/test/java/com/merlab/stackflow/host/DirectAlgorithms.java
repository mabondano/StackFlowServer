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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.signals.core.Complex;
import com.merlab.signals.core.CustomSignalGenerator;
import com.merlab.signals.core.DistributionGenerator;
import com.merlab.signals.core.Signal;
import com.merlab.signals.core.SignalGenerator;
import com.merlab.signals.core.SignalProcessor;
import com.merlab.signals.core.StatisticalProcessor;
import com.merlab.signals.data.DataLoaderConfig;
import com.merlab.signals.data.DataLoaderFactory;
import com.merlab.signals.data.DataSet;
import com.merlab.signals.data.DataSetBuilder;
import com.merlab.signals.data.synthetic.SyntheticCirclesDataset;
import com.merlab.signals.features.FeatureExtractor;
import com.merlab.signals.math.AlignmentPolicy;
import com.merlab.signals.ml.KNearestProcessor2;
import com.merlab.signals.nn.distance.DistanceMetrics;
import com.merlab.signals.preprocessing.StandardScaler;
import com.merlab.stackflow.contract.ml.AlgorithmExamples;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * The examples of the algorithms from E6 on, calculated with MerLabCore directly and nothing of StackFlow: the numbers must
 * be the same as by REST, with all their digits.
 */
final class DirectAlgorithms {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = with(Stream.of(
            DirectNetworks.COMPLETE, DirectClassifiers.COMPLETE, DirectGroups.COMPLETE,
            DirectSearches.COMPLETE, DirectSeries.COMPLETE, DirectRecurrent.COMPLETE,
            DirectStateSpace.COMPLETE, DirectMemory.COMPLETE,
            DirectText.COMPLETE, DirectAttention.COMPLETE, DirectImage.COMPLETE, DirectVision.COMPLETE, DirectAutoencoder.COMPLETE, DirectGan.COMPLETE, DirectDiffusion.COMPLETE, DirectGraph.COMPLETE, DirectGraphNetwork.COMPLETE, DirectGeometry.COMPLETE, DirectPhysics.COMPLETE, DirectSpiking.COMPLETE, DirectCompare.COMPLETE, DirectMultimodal.COMPLETE, DirectWorld.COMPLETE, DirectFrontier.COMPLETE).flatMap(List::stream).toList(),
            "com.merlab.signals.core.SignalGenerator",
            "com.merlab.signals.core.CustomSignalGenerator",
            "com.merlab.signals.core.DistributionGenerator",
            "com.merlab.signals.core.SignalProcessor",
            "com.merlab.signals.core.StatisticalProcessor",
            "com.merlab.signals.features.FeatureExtractor",
            "com.merlab.signals.preprocessing.StandardScaler",
            "com.merlab.signals.core.SignalPipelineFacade",
            "com.merlab.signals.core.SignalManager",
            "com.merlab.signals.data.DataSetBuilder",
            "com.merlab.signals.data.synthetic.SyntheticCirclesDataset",
            "com.merlab.signals.data.synthetic.SyntheticCirclesLoader",
            "com.merlab.signals.data.CSVDataLoader",
            "com.merlab.signals.data.JSONDataLoader",
            "com.merlab.signals.experimental.data.SimpleCSVDataLoader",
            "com.merlab.signals.data.DataLoaderFactory",
            "com.merlab.signals.data.HTTPCSVDataLoader",
            "com.merlab.signals.data.HTTPJSONDataLoader",
            "com.merlab.signals.data.HDF5DataLoader",
            "com.merlab.signals.data.DataSetIO",
            "com.merlab.signals.persistence.DatabaseManager",
            "com.merlab.signals.persistence.SignalPersistenceFacade",
            "com.merlab.signals.data.DataSetDatabaseLoader",
            "com.merlab.signals.experimental.data.SimpleDataSetDatabaseLoader"
    );

    /** The table in the database grows each time, so here every row counts once. */
    private static final Set<String> STORED = Set.of("com.merlab.signals.persistence.DatabaseManager",
            "com.merlab.signals.data.DataSetIO database", "com.merlab.signals.data.DataSetDatabaseLoader",
            "com.merlab.signals.experimental.data.SimpleDataSetDatabaseLoader");

    /** They read a file ({@code AlgorithmDataTest}), give other random numbers each time, or only print text. */
    static final Set<String> WITHOUT_EXAMPLE = Set.of("loadSignalFromFile [filePath]", "loadSignalFromFile2 [filePath]",
            "generateWhiteNoise [amplitude, size]", "printOperations []");

    /** Examples with other random numbers each time; {@code AlgorithmResourceTest} looks at them. */
    private static final Set<String> RANDOM = Set.of("com.merlab.signals.data.synthetic.SyntheticCirclesLoader");

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Name of the example → what each action gives back. */
    private static final Map<String, Supplier<List<Object>>> CALLS = new LinkedHashMap<>();

    static {
        String generator = "com.merlab.signals.core.SignalGenerator";
        CALLS.put(generator, () -> results(new SignalGenerator(SignalGenerator.Type.SINEALL, 16, 2, 2, 0, false, 0, 0, "")
                .getSignal()));
        CALLS.put(generator + " shapes", () -> results(SignalGenerator.generateSine(8, 1, 1),
                SignalGenerator.generateSineWave(8, 1, 0), SignalGenerator.generateSineWave(8, 1, 1.5),
                SignalGenerator.generateSineAll(8, 1, 1, 0, true), SignalGenerator.generateSquare(8, 1, 1),
                SignalGenerator.generateTriangle(8, 1, 1), SignalGenerator.generateSawtooth(8, 3.5),
                SignalGenerator.generateDelta(8, 2), SignalGenerator.generateDC(8, 4.2)));
        CALLS.put(generator + " noise", () -> results(SignalGenerator.generateWhiteNoise(10, 0.5, 42)));
        CALLS.put("com.merlab.signals.core.CustomSignalGenerator", () -> results(
                new CustomSignalGenerator(CustomSignalGenerator.DistType.SINE, 8, 2, 1, 0.5, 0, 0, 42L).getSignal()));
        CALLS.put("com.merlab.signals.core.CustomSignalGenerator normal", () -> results(
                new CustomSignalGenerator(CustomSignalGenerator.DistType.NORMAL, 8, 1, 1, 0, 100, 5, 42L).getSignal()));
        CALLS.put("com.merlab.signals.core.CustomSignalGenerator uniform", () -> results(
                new CustomSignalGenerator(CustomSignalGenerator.DistType.UNIFORM, 8, 1, 1, 0, 10, 20, 42L).getSignal()));
        CALLS.put("com.merlab.signals.core.DistributionGenerator", () -> results(
                distribution(DistributionGenerator.DistType.NORMAL, 100, 5)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator uniform", () -> results(
                distribution(DistributionGenerator.DistType.UNIFORM, 10, 20)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator triangular", () -> results(
                distribution(DistributionGenerator.DistType.TRIANGULAR, 0, 10)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator binomial", () -> results(
                distribution(DistributionGenerator.DistType.BINOMIAL, 10, 0.3)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator poisson", () -> results(
                distribution(DistributionGenerator.DistType.POISSON, 4, 0)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator exponential", () -> results(
                distribution(DistributionGenerator.DistType.EXPONENTIAL, 3, 0)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator geometric", () -> results(
                distribution(DistributionGenerator.DistType.GEOMETRIC, 0.25, 0)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator weibull", () -> results(
                distribution(DistributionGenerator.DistType.WEIBULL, 1.5, 2)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator beta", () -> results(
                distribution(DistributionGenerator.DistType.BETA, 2, 5)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator lognormal", () -> results(
                distribution(DistributionGenerator.DistType.LOGNORMAL, 0, 0.5)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator hypergeometric", () -> results(
                distribution(DistributionGenerator.DistType.HYPERGEOMETRIC, 50, 20)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator chi_square", () -> results(
                distribution(DistributionGenerator.DistType.CHI_SQUARE, 3, 0)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator student_t", () -> results(
                distribution(DistributionGenerator.DistType.STUDENT_T, 5, 0)));
        CALLS.put("com.merlab.signals.core.DistributionGenerator gamma", () -> results(
                distribution(DistributionGenerator.DistType.GAMMA, 2, 3)));
        CALLS.put("com.merlab.signals.core.SignalProcessor", () -> results(
                SignalProcessor.addSignals(list(10, 20, 30, 40), list(1, 2, 3, 4)),
                SignalProcessor.subtractSignals(list(10, 20, 30, 40), list(1, 2, 3, 4)),
                SignalProcessor.addSignals(list(10, 20, 30, 40), list(1, 2), AlignmentPolicy.PAD_WITH_ZEROS),
                SignalProcessor.addSignals(list(10, 20, 30, 40), list(1, 2), SignalProcessor.LengthMode.PAD_WITH_ZEROS),
                SignalProcessor.addSignals2(list(10, 20, 30, 40), list(1, 2), SignalProcessor.LengthMode.PAD_WITH_ZEROS),
                SignalProcessor.addSignals_(list(10, 20, 30, 40), list(1, 2), SignalProcessor.LengthMode.PAD_WITH_ZEROS),
                SignalProcessor.subtractSignals(list(10, 20, 30, 40), list(1, 2), AlignmentPolicy.PAD_WITH_ZEROS),
                SignalProcessor.subtractSignals(list(10, 20, 30, 40), list(1, 2), SignalProcessor.LengthMode.PAD_WITH_ZEROS),
                SignalProcessor.subtractSignals2(list(10, 20, 30, 40), list(1, 2), SignalProcessor.LengthMode.PAD_WITH_ZEROS),
                SignalProcessor.multiplySignals(list(10, 20, 30, 40), list(1, 2, 3, 4), AlignmentPolicy.REQUIRE_EQUAL),
                SignalProcessor.multiplySignals(list(10, 20, 30, 40), list(1, 2, 3, 4), SignalProcessor.LengthMode.REQUIRE_EQUAL),
                SignalProcessor.multiplySignals2(list(10, 20, 30, 40), list(1, 2, 3, 4), SignalProcessor.LengthMode.REQUIRE_EQUAL),
                SignalProcessor.divideSignals(list(10, 20, 30, 40), list(1, 2, 3, 4), AlignmentPolicy.THROW_ERROR),
                SignalProcessor.divideSignals(list(10, 20, 30, 40), list(1, 2, 3, 4), SignalProcessor.LengthMode.THROW_ERROR),
                SignalProcessor.divideSignals2(list(10, 20, 30, 40), list(1, 2, 3, 4), SignalProcessor.LengthMode.THROW_ERROR),
                null));
        CALLS.put("com.merlab.signals.core.SignalProcessor filters", () -> results(
                SignalProcessor.lowPassFilter(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 0.3),
                SignalProcessor.lowPassFilter2(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 0.3),
                SignalProcessor.highPassFilter(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 0.9),
                SignalProcessor.highPassFilter2(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 0.9),
                SignalProcessor.bandPassFilter(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 0.9, 0.3), SignalProcessor.bandPassFilter2(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 0.3, 0.9)));
        CALLS.put("com.merlab.signals.core.SignalProcessor convolutions", () -> results(
                SignalProcessor.convolve(list(0, 0, 5, 5, 5, 0, 0), list(1, 0, -1)),
                SignalProcessor.convolve(list(0, 0, 5, 5, 5, 0, 0), list(1, 0, -1), SignalProcessor.LengthMode.REQUIRE_EQUAL),
                SignalProcessor.convolve2(list(0, 0, 5, 5, 5, 0, 0), list(1, 0, -1)),
                SignalProcessor.convolve_(list(0, 0, 5, 5, 5, 0, 0), list(1, 0, -1)),
                SignalProcessor.convolveReversed(list(0, 0, 5, 5, 5, 0, 0), list(1, 0, -1)),
                SignalProcessor.convolveReversed(list(0, 0, 5, 5, 5, 0, 0), list(1, 0, -1), 2, SignalProcessor.LengthMode.PAD_WITH_ZEROS),
                SignalProcessor.convolveReversedWithStride(list(0, 0, 5, 5, 5, 0, 0), list(1, 0, -1), 2)));
        CALLS.put("com.merlab.signals.core.SignalProcessor spectrum", () -> results(
                SignalProcessor.fft(list(0, 1, 0, -1, 0, 1, 0, -1)),
                SignalProcessor.fft2(new double[] {0, 1, 0, -1, 0, 1, 0, -1}),
                SignalProcessor.autocorrelation(list(0, 1, 0, -1, 0, 1, 0, -1), 4)));
        CALLS.put("com.merlab.signals.core.SignalProcessor resampling", () -> results(
                SignalProcessor.decimate(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 3),
                SignalProcessor.decimateByTwo(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.interpolate(list(0, 10, 20), 4),
                SignalProcessor.derivative(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.derivative(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 2),
                SignalProcessor.derivative1(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.derivative2(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.integrate(list(12, 8, 15, 5)), SignalProcessor.integrate2(list(12, 8, 15, 5))));
        CALLS.put("com.merlab.signals.core.SignalProcessor scaling", () -> results(
                SignalProcessor.scale(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 2, false),
                SignalProcessor.scale(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 100, true),
                SignalProcessor.scaleSignal(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 2, false),
                SignalProcessor.normalizeTo(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 100),
                SignalProcessor.process(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3))));
        CALLS.put("com.merlab.signals.core.SignalProcessor smoothing", () -> results(
                SignalProcessor.movingAverage(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 3),
                SignalProcessor.weightedMovingAverage(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 3),
                SignalProcessor.gaussianSmoothing(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 3)));
        CALLS.put("com.merlab.signals.core.SignalProcessor measures", () -> results(
                SignalProcessor.mean(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.median(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.min(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.max(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.range(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.variance(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.stdDev(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.skewness(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.kurtosis(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                SignalProcessor.percentile(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 90),
                SignalProcessor.zeroCrossingRate(list(1, -2, 3, 1, -1, 2)),
                SignalProcessor.lqr(list(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 104)));
        CALLS.put("com.merlab.signals.core.StatisticalProcessor measures", () -> results(
                StatisticalProcessor.count(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.sum(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.mean(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.variance(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.stdDev(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.min(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.max(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.range(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.median(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.mode(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.iqr(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.coefficientOfVariation(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.standardError(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.meanAbsoluteDeviation(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.medianAbsoluteDeviation(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.entropy(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.skewness(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.kurtosis(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.thirdCentralMoment(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.fourthCentralMoment(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.extractStats(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                StatisticalProcessor.percentile(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 90),
                StatisticalProcessor.getOperationDescriptions()));
        CALLS.put("com.merlab.signals.core.StatisticalProcessor vibration", () -> results(
                StatisticalProcessor.energy(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1)),
                StatisticalProcessor.sumOfSquares(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1)),
                StatisticalProcessor.rms(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1)),
                StatisticalProcessor.peakToPeak(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1)),
                StatisticalProcessor.crestFactor(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1)),
                StatisticalProcessor.impulseFactor(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1)),
                StatisticalProcessor.shapeFactor(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1)),
                StatisticalProcessor.clearanceFactor(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1)),
                StatisticalProcessor.marginFactor(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1)),
                StatisticalProcessor.zeroCrossingRate(signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1))));
        CALLS.put("com.merlab.signals.core.StatisticalProcessor relations", () -> results(
                StatisticalProcessor.autocorrelation(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 1),
                StatisticalProcessor.autocorrelations(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 3),
                StatisticalProcessor.partialAutocorrelation(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 2),
                StatisticalProcessor.crossCorrelation(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), signal(0.5, -1.2, 2.1, -0.4, 1.7, -2.3, 0.9, 1.1), 1)));
        CALLS.put("com.merlab.signals.core.StatisticalProcessor smoothing", () -> results(
                StatisticalProcessor.movingAverage(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 3),
                StatisticalProcessor.exponentialMovingAverage(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 0.5),
                StatisticalProcessor.movingStdDev(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 3),
                StatisticalProcessor.movingMedian(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 3),
                StatisticalProcessor.weightedMovingAverage(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), new double[] {0.2, 0.3, 0.5}),
                StatisticalProcessor.triangularMovingAverage(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 3),
                StatisticalProcessor.gaussianSmoothing(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 1),
                StatisticalProcessor.gaussianSmoothing2(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3), 1),
                StatisticalProcessor.savitzkyGolay5(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3))));
        CALLS.put("com.merlab.signals.features.FeatureExtractor", () -> results(
                FeatureExtractor.extractFeatures(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                FeatureExtractor.extractFeatures2(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                FeatureExtractor.extractFeaturesMean(signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3))));
        CALLS.put("com.merlab.signals.preprocessing.StandardScaler", () -> {
            List<Signal> columns = List.of(signal(1, 200), signal(2, 300), signal(3, 700));
            StandardScaler scaler = new StandardScaler();
            scaler.fit(columns);
            return results(null, scaler.transform(columns), scaler.inverseTransform(List.of(signal(0, 0), signal(1, -1))));
        });
        CALLS.put("com.merlab.signals.core.SignalPipelineFacade", () -> results((Object) pipeline(
                new CustomSignalGenerator(CustomSignalGenerator.DistType.SINE, 16, 2, 1, 0, 0, 0, 1L).getSignal(), true, false)));
        CALLS.put("com.merlab.signals.core.SignalPipelineFacade steps", () -> results(null, null, null, null));
        CALLS.put("com.merlab.signals.core.SignalManager", () -> results((Object) pipeline(
                new CustomSignalGenerator(CustomSignalGenerator.DistType.NORMAL, 16, 1, 1, 0, 100, 5, 42L).getSignal(), false,
                true)));
        CALLS.put("com.merlab.signals.core.SignalManager steps", () -> results(null, null, null, null, null,
                signal(11, 22), null, null, null, null, null, null, null, null, null, null));
        CALLS.put("com.merlab.signals.data.DataSetBuilder", () -> results(
                DataSetBuilder.fromArray(new double[][] {{750, 2, 10, 150000}, {900, 3, 5, 200000}}, 3),
                DataSetBuilder.fromArray(new double[][] {{0, 0, 0}, {0, 1, 1}, {1, 0, 1}, {1, 1, 0}}),
                DataSetBuilder.fromArray2(new double[][] {{0.5, 0.2, 0}, {2.1, -0.3, 1}})));
        CALLS.put("com.merlab.signals.data.DataSetIO", () -> results(null,
                DataSetBuilder.fromArray(new double[][] {{0, 0, 0}, {0, 1, 1}, {1, 0, 1}, {1, 1, 0}}),
                new double[][] {{0, 0, 0}, {0, 1, 1}}));
        CALLS.put("com.merlab.signals.data.synthetic.SyntheticCirclesDataset", () -> results(
                (Object) SyntheticCirclesDataset.generate(8, 1, 2.5)));
        CALLS.put("com.merlab.signals.data.CSVDataLoader", () -> results(houses(DataLoaderFactory.Type.CSV)));
        CALLS.put("com.merlab.signals.data.JSONDataLoader", () -> results(houses(DataLoaderFactory.Type.JSON)));
        CALLS.put("com.merlab.signals.experimental.data.SimpleCSVDataLoader", () -> results(
                houses(DataLoaderFactory.Type.CSV)));
        CALLS.put("com.merlab.signals.data.DataLoaderFactory", () -> results(Map.of(), houses(DataLoaderFactory.Type.CSV)));
        CALLS.put("com.merlab.signals.ml.KNearestProcessor2 file", () -> results(
                new KNearestProcessor2(houses(DataLoaderFactory.Type.CSV), 1, DistanceMetrics.Metric.EUCLIDEAN)
                        .predict(signal(760, 2, 10))));
        CALLS.put("com.merlab.signals.data.HTTPCSVDataLoader", () -> results(houses(DataLoaderFactory.Type.CSV)));
        CALLS.put("com.merlab.signals.data.HTTPJSONDataLoader", () -> results(houses(DataLoaderFactory.Type.JSON)));
        CALLS.put("com.merlab.signals.data.HDF5DataLoader", () -> results(houses(DataLoaderFactory.Type.CSV)));
        DataSet points = DataSetBuilder.fromArray(new double[][] {{0.5, 0.2, 0}, {2.1, -0.3, 1}, {0.1, 0.4, 0}, {-1.8, 1.2, 1}});
        CALLS.put("com.merlab.signals.persistence.DatabaseManager", () -> results(null, null, points, null));
        CALLS.put("com.merlab.signals.data.DataSetIO database", () -> results(null,
                DataSetBuilder.fromArray(new double[][] {{0, 0, 0}, {0, 1, 1}, {1, 0, 1}, {1, 1, 0}})));
        CALLS.put("com.merlab.signals.data.DataSetDatabaseLoader", () -> results(points));
        CALLS.put("com.merlab.signals.experimental.data.SimpleDataSetDatabaseLoader", () -> results(points));
        CALLS.put("com.merlab.signals.persistence.SignalPersistenceFacade", () -> results((Object) null));
        DirectNetworks.addTo(CALLS);
        DirectClassifiers.addTo(CALLS);
        DirectGroups.addTo(CALLS);
        DirectSearches.addTo(CALLS);
        DirectSeries.addTo(CALLS);
        DirectRecurrent.addTo(CALLS);
        DirectStateSpace.addTo(CALLS);
        DirectMemory.addTo(CALLS);
        DirectText.addTo(CALLS);
        DirectAttention.addTo(CALLS);
        DirectImage.addTo(CALLS);
        DirectVision.addTo(CALLS);
        DirectAutoencoder.addTo(CALLS);
        DirectGan.addTo(CALLS);
        DirectDiffusion.addTo(CALLS);
        DirectGraph.addTo(CALLS);
        DirectGraphNetwork.addTo(CALLS);
        DirectGeometry.addTo(CALLS);
        DirectPhysics.addTo(CALLS);
        DirectSpiking.addTo(CALLS);
        DirectCompare.addTo(CALLS);
        DirectMultimodal.addTo(CALLS);
        DirectWorld.addTo(CALLS);
        DirectFrontier.addTo(CALLS);
    }

    private DirectAlgorithms() {
    }

    private static List<String> with(List<String> more, String... own) {
        return Stream.concat(Stream.of(own), more.stream()).toList();
    }

    static List<Object> results(Object... results) {
        return Arrays.asList(results);
    }

    /** The sample tables, from the copy that MerLabCore brings. */
    private static DataSet houses(DataLoaderFactory.Type type) {
        DataLoaderConfig config = new DataLoaderConfig();
        config.setCsvPath("classpath:data/house_prices_csv_Sample.csv");
        config.setNumInputs(3);
        config.setNumTargets(1);
        config.setJsonPath("classpath:data/house_prices.json");
        config.setInputCols("sqft,bedrooms,age");
        config.setTargetCols("price");
        try {
            return DataLoaderFactory.create(type, config).load();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static Signal distribution(DistributionGenerator.DistType type, double p1, double p2) {
        return new DistributionGenerator(type, 8, p1, p2, 42L).getSignal();
    }

    static List<Double> list(double... values) {
        return new ArrayList<>(Arrays.stream(values).boxed().toList());
    }

    static Signal signal(double... values) {
        return new Signal(list(values));
    }

    /** The charts of {@code runPipeline}, with the static functions that it uses; its first normalized value is always 0. */
    private static List<Object> pipeline(Signal signal, boolean features, boolean network) {
        double max = StatisticalProcessor.max(signal);
        List<Double> processed = new ArrayList<>(signal.getValues().stream().map(value -> value / max).toList());
        processed.set(0, 0.0);
        Signal stats = StatisticalProcessor.extractStats(new Signal(processed));
        List<Object> charts = new ArrayList<>(List.of(chart("Señal Original", signal),
                chart("Señal Procesada", new Signal(processed)), chart("Media & Varianza", stats)));
        if (features) {
            charts.add(chart("Características", FeatureExtractor.extractFeatures(stats)));
        }
        if (network) {
            charts.add(chart("Salida NN", new Signal(stats.getValues().stream().map(value -> 2 * value + 1).toList())));
        }
        return charts;
    }

    private static Map<String, Object> chart(String title, Signal signal) {
        return Map.of("title", title, "values", signal);
    }

    /** Only the examples of the families; the first twelve have their own tests. */
    static void compare(AlgorithmExamples.Example example, String answer) {
        Supplier<List<Object>> call = CALLS.get(example.name());
        if (call == null) {
            assertTrue(AlgorithmExamples.ALL.indexOf(example) < 12 || RANDOM.contains(example.name()),
                    example.name() + " is not compared");
            return;
        }
        List<Object> actual = new ArrayList<>();
        try {
            JSON.readTree(answer).get("results").forEach(result -> actual.add(plain(result.get("value"))));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(answer, e);
        }
        List<Object> expected = call.get().stream().map(DirectAlgorithms::plain).toList();
        if (STORED.contains(example.name())) {
            assertEquals(expected.stream().map(DirectAlgorithms::rows).toList(),
                    actual.stream().map(DirectAlgorithms::rows).toList(), example.name());
        } else {
            assertEquals(expected, actual, example.name());
        }
    }

    /** The different rows of a table. */
    private static Object rows(Object value) {
        if (!(value instanceof Map<?, ?> table)) {
            return String.valueOf(value);
        }
        Set<Object> rows = new HashSet<>();
        List<?> inputs = (List<?>) table.get("inputs");
        for (int i = 0; i < inputs.size(); i++) {
            rows.add(List.of(inputs.get(i), ((List<?>) table.get("targets")).get(i)));
        }
        return rows;
    }

    /** Numbers as double, and lists of them. */
    private static Object plain(Object value) {
        if (value instanceof Signal signal) {
            return List.copyOf(signal.getValues());
        }
        if (value instanceof DataSet table) {
            return Map.of("inputs", plain(table.getInputs()), "targets", plain(table.getTargets()));
        }
        if (value instanceof Complex number) {
            return List.of(number.re, number.im);
        }
        if (value instanceof SignalProcessor.Complex2 number) {
            return List.of(number.re, number.im);
        }
        if (value instanceof JsonNode node) {
            return plain(JSON.convertValue(node, Object.class));
        }
        if (value instanceof Object[] array) {
            return plain(Arrays.asList(array));
        }
        if (value instanceof boolean[] flags) { // the facts of a reasoning (E31.11)
            List<Boolean> list = new ArrayList<>();
            for (boolean flag : flags) {
                list.add(flag);
            }
            return list;
        }
        if (value instanceof Record record) { // a result of MerLabCore, which the REST writes as an object (E20)
            Map<Object, Object> parts = new HashMap<>();
            for (RecordComponent part : record.getClass().getRecordComponents()) {
                try {
                    parts.put(part.getName(), plain(part.getAccessor().invoke(record)));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
            return parts;
        }
        if (value instanceof int[] array) {
            return plain(Arrays.stream(array).asDoubleStream().toArray());
        }
        if (value instanceof double[] array) {
            return Arrays.stream(array).boxed().toList();
        }
        if (value instanceof List<?> list) {
            return list.stream().map(DirectAlgorithms::plain).toList();
        }
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> plain = new HashMap<>();
            map.forEach((name, one) -> plain.put(name, plain(one)));
            return plain;
        }
        return value instanceof Number number ? (Object) number.doubleValue() : value;
    }
}
