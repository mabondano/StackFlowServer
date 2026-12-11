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
package com.merlab.stackflow.contract.ml;

import com.merlab.stackflow.contract.ml.AlgorithmExamples.Example;
import java.util.List;

/** The requests of {@link AlgorithmExamples} for signals (E6): create, process and measure them. */
final class SignalExamples {

    private static final String CORE = "com.merlab.signals.core.";

    static final List<Example> ALL = List.of(
            // E6.1
            new Example(CORE + "SignalGenerator", "two sine waves in 16 values", """
                    {"params":{"type":"SINEALL","size":16,"amplitude":2,"frequency":2,"phase":0,"normalizeToPercent":false,
                       "deltaPos":0,"level":0,"filePath":""},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalGenerator shapes", "every shape it knows, one after the other", """
                    {"params":{},
                     "actions":[
                       {"name":"generateSine","data":{"size":8,"amplitude":1,"frequency":1}},
                       {"name":"generateSineWave","data":{"length":8,"amplitude":1,"phase":0}},
                       {"name":"generateSineWave2","data":{"length":8,"amplitude":1,"phase":1.5}},
                       {"name":"generateSineAll","data":{"size":8,"amplitude":1,"frequency":1,"phase":0,
                         "normalizeToPercent":true}},
                       {"name":"generateSquare","data":{"size":8,"amplitude":1,"frequency":1}},
                       {"name":"generateTriangle","data":{"size":8,"amplitude":1,"frequency":1}},
                       {"name":"generateSawtooth","data":{"size":8,"amplitude":3.5}},
                       {"name":"generateDelta","data":{"size":8,"position":2}},
                       {"name":"generateDC","data":{"size":8,"level":4.2}}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalGenerator noise", "noise; the same seed gives the same numbers", """
                    {"actions":[{"name":"generateWhiteNoise","data":{"size":10,"amplitude":0.5,"seed":42}}],
                     "mode":"sync"}"""),
            // E6.2
            new Example(CORE + "CustomSignalGenerator", "a sine wave: amplitude, frequency and phase", """
                    {"params":{"type":"SINE","size":8,"amplitude":2,"frequency":1,"phase":0.5,"p1":0,"p2":0,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "CustomSignalGenerator normal", "random: p1 = mean, p2 = deviation", """
                    {"params":{"type":"NORMAL","size":8,"amplitude":1,"frequency":1,"phase":0,"p1":100,"p2":5,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "CustomSignalGenerator uniform", "random: from p1 to p2", """
                    {"params":{"type":"UNIFORM","size":8,"amplitude":1,"frequency":1,"phase":0,"p1":10,"p2":20,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator", "normal: p1 = mean, p2 = deviation", """
                    {"params":{"type":"NORMAL","size":8,"p1":100,"p2":5,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator uniform", "uniform: from p1 to p2", """
                    {"params":{"type":"UNIFORM","size":8,"p1":10,"p2":20,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator triangular", "triangular: from p1 to p2, most in the middle", """
                    {"params":{"type":"TRIANGULAR","size":8,"p1":0,"p2":10,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator binomial", "binomial: p1 = attempts, p2 = probability", """
                    {"params":{"type":"BINOMIAL","size":8,"p1":10,"p2":0.3,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator poisson", "poisson: p1 = mean; p2 is not used", """
                    {"params":{"type":"POISSON","size":8,"p1":4,"p2":0,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator exponential", "exponential: p1 = mean; p2 is not used", """
                    {"params":{"type":"EXPONENTIAL","size":8,"p1":3,"p2":0,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator geometric", "geometric: p1 = probability; p2 is not used", """
                    {"params":{"type":"GEOMETRIC","size":8,"p1":0.25,"p2":0,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator weibull", "weibull: p1 = shape, p2 = scale", """
                    {"params":{"type":"WEIBULL","size":8,"p1":1.5,"p2":2,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator beta", "beta: p1 = alpha, p2 = beta", """
                    {"params":{"type":"BETA","size":8,"p1":2,"p2":5,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator lognormal", "lognormal: p1 = scale, p2 = shape", """
                    {"params":{"type":"LOGNORMAL","size":8,"p1":0,"p2":0.5,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator hypergeometric", "hypergeometric: p1 = population, p2 = hits in it, size = drawn", """
                    {"params":{"type":"HYPERGEOMETRIC","size":8,"p1":50,"p2":20,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator chi_square", "chi square: p1 = degrees of freedom; p2 is not used", """
                    {"params":{"type":"CHI_SQUARE","size":8,"p1":3,"p2":0,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator student_t", "student t: p1 = degrees of freedom; p2 is not used", """
                    {"params":{"type":"STUDENT_T","size":8,"p1":5,"p2":0,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "DistributionGenerator gamma", "gamma: p1 = shape, p2 = scale", """
                    {"params":{"type":"GAMMA","size":8,"p1":2,"p2":3,"seed":42},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            // E6.3
            new Example(CORE + "SignalProcessor", "add, subtract, multiply, divide; also with different lengths", """
                    {"actions":[
                       {"name":"addSignals","data":{"signal1":[10,20,30,40],"signal2":[1,2,3,4]}},
                       {"name":"subtractSignals","data":{"signal1":[10,20,30,40],"signal2":[1,2,3,4]}},
                       {"name":"addSignals","data":{"a":[10,20,30,40],"b":[1,2],"policy":"PAD_WITH_ZEROS"}},
                       {"name":"addSignals","data":{"a":[10,20,30,40],"b":[1,2],"mode":"PAD_WITH_ZEROS"}},
                       {"name":"addSignals2","data":{"a":[10,20,30,40],"b":[1,2],"mode":"PAD_WITH_ZEROS"}},
                       {"name":"addSignals_","data":{"a":[10,20,30,40],"b":[1,2],"mode":"PAD_WITH_ZEROS"}},
                       {"name":"subtractSignals","data":{"a":[10,20,30,40],"b":[1,2],"policy":"PAD_WITH_ZEROS"}},
                       {"name":"subtractSignals","data":{"a":[10,20,30,40],"b":[1,2],"mode":"PAD_WITH_ZEROS"}},
                       {"name":"subtractSignals2","data":{"a":[10,20,30,40],"b":[1,2],"mode":"PAD_WITH_ZEROS"}},
                       {"name":"multiplySignals","data":{"a":[10,20,30,40],"b":[1,2,3,4],"policy":"REQUIRE_EQUAL"}},
                       {"name":"multiplySignals","data":{"a":[10,20,30,40],"b":[1,2,3,4],"mode":"REQUIRE_EQUAL"}},
                       {"name":"multiplySignals2","data":{"a":[10,20,30,40],"b":[1,2,3,4],"mode":"REQUIRE_EQUAL"}},
                       {"name":"divideSignals","data":{"a":[10,20,30,40],"b":[1,2,3,4],"policy":"THROW_ERROR"}},
                       {"name":"divideSignals","data":{"a":[10,20,30,40],"b":[1,2,3,4],"mode":"THROW_ERROR"}},
                       {"name":"divideSignals2","data":{"a":[10,20,30,40],"b":[1,2,3,4],"mode":"THROW_ERROR"}},
                       {"name":"validateAlignment","data":{"a":[10,20,30,40],"b":[1,2,3,4],"mode":"REQUIRE_EQUAL"}}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalProcessor filters", "low-pass, high-pass and band-pass", """
                    {"actions":[
                       {"name":"lowPassFilter","data":{"signal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"alpha":0.3}},
                       {"name":"lowPassFilter2","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"alpha":0.3}},
                       {"name":"highPassFilter","data":{"signal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"alpha":0.9}},
                       {"name":"highPassFilter2","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"alpha":0.9}},
                       {"name":"bandPassFilter","data":{"signal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"alphaHP":0.9,"alphaLP":0.3}},
                       {"name":"bandPassFilter2","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"lowAlpha":0.3,"highAlpha":0.9}}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalProcessor convolutions", "a signal and a kernel; also turned around and in steps", """
                    {"actions":[
                       {"name":"convolve","data":{"x":[0,0,5,5,5,0,0],"h":[1,0,-1]}},
                       {"name":"convolve","data":{"a":[0,0,5,5,5,0,0],"b":[1,0,-1],"mode":"REQUIRE_EQUAL"}},
                       {"name":"convolve2","data":{"x":[0,0,5,5,5,0,0],"h":[1,0,-1]}},
                       {"name":"convolve_","data":{"signal":[0,0,5,5,5,0,0],"kernel":[1,0,-1]}},
                       {"name":"convolveReversed","data":{"x":[0,0,5,5,5,0,0],"h":[1,0,-1]}},
                       {"name":"convolveReversed","data":{"x":[0,0,5,5,5,0,0],"h":[1,0,-1],"stride":2,"mode":"PAD_WITH_ZEROS"}},
                       {"name":"convolveReversedWithStride","data":{"signal":[0,0,5,5,5,0,0],"kernel":[1,0,-1],"stride":2}}],
                     "mode":"sync"}"""),
            // E6.4
            new Example(CORE + "SignalProcessor spectrum", "Fourier as [re, im], and whether it repeats", """
                    {"actions":[
                       {"name":"fft","data":{"signal":[0,1,0,-1,0,1,0,-1]}},
                       {"name":"fft2","data":{"real":[0,1,0,-1,0,1,0,-1]}},
                       {"name":"autocorrelation","data":{"x":[0,1,0,-1,0,1,0,-1],"k":4}}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalProcessor resampling", "fewer or more values, derivative and integral", """
                    {"actions":[
                       {"name":"decimate","data":{"inputSignal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"factor":3}},
                       {"name":"decimateByTwo","data":{"inputSignal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"interpolate","data":{"inputSignal":[0,10,20],"factor":4}},
                       {"name":"derivative","data":{"signal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"derivative","data":{"signal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"dt":2}},
                       {"name":"derivative1","data":{"signal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"derivative2","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"integrate","data":{"signal":[12,8,15,5]}},
                       {"name":"integrate2","data":{"x":[12,8,15,5]}}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalProcessor scaling", "multiply, divide and bring to a range", """
                    {"actions":[
                       {"name":"scale","data":{"inputSignal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"factor":2,"divide":false}},
                       {"name":"scale","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"factor":100,"divide":true}},
                       {"name":"scaleSignal","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"factor":2,"divide":false}},
                       {"name":"normalizeTo","data":{"inputSignal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"scale":100}},
                       {"name":"process","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalProcessor smoothing", "three moving averages", """
                    {"actions":[
                       {"name":"movingAverage","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"window":3}},
                       {"name":"weightedMovingAverage","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"window":3}},
                       {"name":"gaussianSmoothing","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"window":3}}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalProcessor measures", "mean, median, spread, shape", """
                    {"actions":[
                       {"name":"mean","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"median","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"min","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"max","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"range","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"variance","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"stdDev","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"skewness","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"kurtosis","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"percentile","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"p":90}},
                       {"name":"zeroCrossingRate","data":{"x":[1,-2,3,1,-1,2]}},
                       {"name":"lqr","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"threshold":104}}],
                     "mode":"sync"}"""),
            // E6.5
            new Example(CORE + "StatisticalProcessor measures", "mean, spread, quartiles, entropy and more", """
                    {"actions":[
                       {"name":"count","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"sum","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"mean","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"variance","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"stdDev","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"min","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"max","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"range","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"median","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"mode","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"iqr","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"coefficientOfVariation","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"standardError","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"meanAbsoluteDeviation","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"medianAbsoluteDeviation","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"entropy","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"skewness","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"kurtosis","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"thirdCentralMoment","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"fourthCentralMoment","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"extractStats","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"percentile","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"p":90}},
                       {"name":"getOperationDescriptions"}],
                     "mode":"sync"}"""),
            new Example(CORE + "StatisticalProcessor vibration", "energy, peaks and factors, as for a machine that vibrates", """
                    {"actions":[
                       {"name":"energy","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}},
                       {"name":"sumOfSquares","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}},
                       {"name":"rms","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}},
                       {"name":"peakToPeak","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}},
                       {"name":"crestFactor","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}},
                       {"name":"impulseFactor","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}},
                       {"name":"shapeFactor","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}},
                       {"name":"clearanceFactor","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}},
                       {"name":"marginFactor","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}},
                       {"name":"zeroCrossingRate","data":{"input":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1]}}],
                     "mode":"sync"}"""),
            new Example(CORE + "StatisticalProcessor relations", "a signal with itself and with another one", """
                    {"actions":[
                       {"name":"autocorrelation","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"lag":1}},
                       {"name":"autocorrelations","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"maxLag":3}},
                       {"name":"partialAutocorrelation","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"p":2}},
                       {"name":"crossCorrelation","data":{"x":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"y":[0.5,-1.2,2.1,-0.4,1.7,-2.3,0.9,1.1],"lag":1}}],
                     "mode":"sync"}"""),
            new Example(CORE + "StatisticalProcessor smoothing", "every moving average, and other ways to smooth", """
                    {"actions":[
                       {"name":"movingAverage","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"window":3}},
                       {"name":"exponentialMovingAverage","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"alpha":0.5}},
                       {"name":"movingStdDev","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"window":3}},
                       {"name":"movingMedian","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"window":3}},
                       {"name":"weightedMovingAverage","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"weights":[0.2,0.3,0.5]}},
                       {"name":"triangularMovingAverage","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"window":3}},
                       {"name":"gaussianSmoothing","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"sigma":1}},
                       {"name":"gaussianSmoothing2","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"sigma":1}},
                       {"name":"savitzkyGolay5","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}}],
                     "mode":"sync"}"""),
            // E6.6
            new Example("com.merlab.signals.features.FeatureExtractor", "the statistics of a signal as features for a network", """
                    {"actions":[
                       {"name":"extractFeatures","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"extractFeatures2","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"extractFeaturesMean","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}}],
                     "mode":"sync"}"""),
            new Example("com.merlab.signals.preprocessing.StandardScaler", "each column to mean 0 and deviation 1, and back again", """
                    {"params":{},
                     "actions":[
                       {"name":"fit","data":{"signals":[[1,200],[2,300],[3,700]]}},
                       {"name":"transform","data":{"signals":[[1,200],[2,300],[3,700]]}},
                       {"name":"inverseTransform","data":{"signals":[[0,0],[1,-1]]}}],
                     "mode":"sync"}"""),
            // E6.7
            new Example(CORE + "SignalPipelineFacade", "the whole pipeline: normalize, statistics, features; and its charts", """
                    {"params":{"provider":{"class":"CustomSignalGenerator","type":"SINE","size":16,"amplitude":2,
                         "frequency":1,"phase":0,"p1":0,"p2":0,"seed":1},
                       "signalStack":[],"doStats":true,"doFeatures":true},
                     "actions":[{"name":"runPipeline"}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalPipelineFacade steps", "the same steps one by one, with your own signal", """
                    {"params":{"provider":{"class":"SignalGenerator"},"signalStack":[],"doStats":true,"doFeatures":true},
                     "actions":[
                       {"name":"addSignal","data":{"signal":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"normalizeLastSignal"},
                       {"name":"statsLastSignal"},
                       {"name":"featuresLastSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalManager", "pipeline with a neural network; it saves the last signal in StackFlow", """
                    {"params":{"provider":{"class":"CustomSignalGenerator","type":"NORMAL","size":16,"amplitude":1,
                         "frequency":1,"phase":0,"p1":100,"p2":5,"seed":42},
                       "signalStack":[],"doStats":true,"doFeatures":false,"doNN":true,
                       "neuralNetworkProcessor":{"class":"DefaultNeuralNetworkProcessor","scale":2,"bias":1,
                         "activation":"IDENTITY"}},
                     "actions":[{"name":"runPipeline"}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalManager steps", "operations on a stack of signals", """
                    {"params":{"provider":{"class":"SignalGenerator"},"signalStack":[[10,20,30],[1,2,3]],
                       "doStats":false,"doFeatures":false,"doNN":false},
                     "actions":[
                       {"name":"operateRPN","data":{"op":"ADD","mode":"REQUIRE_EQUAL"}},
                       {"name":"addSignal","data":{"signal":[2,2]}},
                       {"name":"operateRPN","data":{"op":"SUBTRACT","policy":"PAD_WITH_ZEROS"}},
                       {"name":"addSignal","data":{"signal":[1,1,1]}},
                       {"name":"sumLastTwoSignals"},
                       {"name":"operateWithRPN","data":{"tokens":["prices","fees","+"],
                         "variables":{"prices":[10,20],"fees":[1,2]}}},
                       {"name":"normalizeLastSignal"},{"name":"normalizeLastSignal2"},{"name":"normalizeLastSignal3"},
                       {"name":"statsLastSignal"},{"name":"featuresLastSignal"},
                       {"name":"nnLastSignal"},{"name":"nnLastSignal2"},
                       {"name":"showStack"},{"name":"showStack2"},
                       {"name":"saveLastSignal"}],
                     "mode":"sync"}""")
    );

    private SignalExamples() {
    }
}
