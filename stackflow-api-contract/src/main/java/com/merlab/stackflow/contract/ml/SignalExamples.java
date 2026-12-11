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
                     "mode":"sync"}""")
            // next signals
    );

    private SignalExamples() {
    }
}
