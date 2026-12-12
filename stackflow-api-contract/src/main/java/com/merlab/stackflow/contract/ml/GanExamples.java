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

/** The requests of {@link AlgorithmExamples} for generative adversarial networks (E21). */
final class GanExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E21.1
            new Example(ML + "LinearGANGenerator",
                    "the generator: noise in, a sample out (here 1·3 + 0 and 2·3 + 1)", """
                    {"params":{"weights":[[1],[2]],"bias":[0,1]},
                     "actions":[
                       {"name":"generate","data":{"noise":[3]}},
                       {"name":"noiseSize"},
                       {"name":"outputSize"}],
                     "mode":"sync"}"""),
            new Example(ML + "LinearGANDiscriminator",
                    "the discriminator: how likely a sample is real; 2 2 gives 0.5, 0 0 almost 0", """
                    {"params":{"weights":[1,1],"bias":-4},
                     "actions":[
                       {"name":"probability","data":{"sample":[2,2]}},
                       {"name":"probability","data":{"sample":[0,0]}}],
                     "mode":"sync"}"""),
            new Example(ML + "VectorGANTrainer",
                    "both compete: after 500 rounds the generator makes samples near 2 2, like the real ones", """
                    {"params":{"generator":{"weights":[[0.1],[0.1]],"bias":[0,0]},
                       "discriminator":{"weights":[0.1,0.1],"bias":0},"learningRate":0.05},
                     "actions":[
                       {"name":"train","data":{"realSamples":[[2,2],[2.1,1.9],[1.9,2.1],[2,2.2]],"epochs":500,"seed":7}}],
                     "mode":"sync"}"""),
            // E21.2
            new Example(ML + "ConditionalGANTrainer",
                    "a condition says what to make: 0 for samples near 1 1, 1 for samples near 3 3", """
                    {"params":{"generator":{"weights":[[0.1,0.1],[0.1,0.1]],"bias":[0,0]},
                       "discriminator":{"weights":[0.1,0.1,0.1],"bias":0},"conditionSize":1,"learningRate":0.05},
                     "actions":[
                       {"name":"train","data":{"realSamples":[[1,1],[3,3],[1,1],[3,3]],"conditions":[[0],[1],[0],[1]],
                         "epochs":500,"seed":7}},
                       {"name":"generate","data":{"noise":[0.5],"condition":[1]}},
                       {"name":"generateAll","data":{"noises":[[0.5],[0.5]],"conditions":[[0],[1]]}},
                       {"name":"generateForConditions","data":{"conditions":[[0],[1]],"seed":7}},
                       {"name":"conditionalProbability","data":{"sample":[3,3],"condition":[1]}}],
                     "mode":"sync"}"""),
            // E21.3
            new Example(ML + "DeepConvolutionalGANProcessor",
                    "random weights; the discriminator is a convolutional network", """
                    {"create":"randomModel",
                     "params":{"noiseSize":2,"outputSize":4,"discriminatorKernelSize":2,"discriminatorFilters":1,
                       "seed":7,"scale":0.5},
                     "actions":[
                       {"name":"generate","data":{"noise":[1,0]}},
                       {"name":"generateAll","data":{"noiseBatch":[[1,0],[0,1]]}},
                       {"name":"sample","data":{"seed":3}},
                       {"name":"sampleAll","data":{"count":2,"seed":3}},
                       {"name":"realProbability","data":{"sample":[1,1,0,0]}},
                       {"name":"realProbabilities","data":{"samples":[[1,1,0,0]]}}],
                     "mode":"sync"}"""),
            // E21.4
            new Example(ML + "WassersteinGANProcessor",
                    "a critic gives scores instead of probabilities; real 2 2 against generated 1 1 gives 2", """
                    {"params":{"generator":{"weights":[[1],[1]],"bias":[0,0]},"criticWeights":[1,1],"criticBias":0},
                     "actions":[
                       {"name":"generate","data":{"noise":[2]}},
                       {"name":"generateAll","data":{"noises":[[1],[2]]}},
                       {"name":"criticScore","data":{"sample":[2,2]}},
                       {"name":"wassersteinEstimate","data":{"realSamples":[[2,2]],"generatedSamples":[[1,1]]}},
                       {"name":"sample","data":{"seed":3}},
                       {"name":"sampleAll","data":{"count":2,"seed":3}},
                       {"name":"criticScores","data":{"samples":[[1,1],[2,2]]}}],
                     "mode":"sync"}"""),
            // E21.5
            new Example(ML + "Pix2PixProcessor",
                    "it learns from pairs to translate a source into a target: here it doubles; 3 1 gives 6 2", """
                    {"create":"fitPairedLinear",
                     "params":{"sources":[[1,0],[0,1],[1,1]],"targets":[[2,0],[0,2],[2,2]]},
                     "actions":[
                       {"name":"translate","data":{"source":[3,1]}},
                       {"name":"translateAll","data":{"sources":[[1,0]]}},
                       {"name":"pairedL1Loss","data":{"sources":[[1,0]],"targets":[[2,0]]}},
                       {"name":"pairedMseLoss","data":{"sources":[[1,0]],"targets":[[2,0]]}},
                       {"name":"realPairProbability","data":{"source":[1,0],"target":[2,0]}},
                       {"name":"generatedPairProbability","data":{"source":[1,0]}},
                       {"name":"realPairProbabilities","data":{"sources":[[1,0]],"targets":[[2,0]]}},
                       {"name":"generatedPairProbabilities","data":{"sources":[[1,0]]}}],
                     "mode":"sync"}"""),
            // E21.6
            new Example(ML + "CycleGANProcessor",
                    "two translators, A to B and back; going there and back gives the start again", """
                    {"create":"fitPairedLinear",
                     "params":{"domainA":[[1,0],[0,1],[1,1]],"domainB":[[2,0],[0,2],[2,2]]},
                     "actions":[
                       {"name":"translateAtoB","data":{"domainA":[3,1]}},
                       {"name":"translateBtoA","data":{"domainB":[6,2]}},
                       {"name":"translateAllAtoB","data":{"domainA":[[1,0]]}},
                       {"name":"translateAllBtoA","data":{"domainB":[[2,0]]}},
                       {"name":"cycleAtoA","data":{"domainA":[3,1]}},
                       {"name":"cycleBtoB","data":{"domainB":[6,2]}},
                       {"name":"cycleConsistencyLoss","data":{"domainASamples":[[3,1]],"domainBSamples":[[6,2]]}}],
                     "mode":"sync"}"""),
            // E21.7
            new Example(ML + "ProgressiveGANProcessor",
                    "it grows step by step: first 2 values, then 4; the blend mixes both steps", """
                    {"create":"randomProgression",
                     "params":{"initialNoiseSize":2,"resolutions":[2,4],"seed":7,"scale":0.5},
                     "actions":[
                       {"name":"generate","data":{"initialNoise":[1,0]}},
                       {"name":"generateWithTransitionBlend","data":{"initialNoise":[1,0],"transitionBlend":0.5}},
                       {"name":"generateStages","data":{"initialNoise":[1,0]}},
                       {"name":"generateAll","data":{"initialNoiseBatch":[[1,0],[0,1]]}}],
                     "mode":"sync"}"""),
            // E21.8
            new Example(ML + "StyleGANProcessor",
                    "the same noise with another style gives another sample; styles can be mixed", """
                    {"create":"randomModel",
                     "params":{"noiseSize":2,"styleSize":1,"outputSize":3,"seed":7,"scale":0.5},
                     "actions":[
                       {"name":"synthesize","data":{"noise":[1,0],"style":[1]}},
                       {"name":"synthesizeWithStyleMix","data":{"noise":[1,0],"firstStyle":[1],"secondStyle":[-1],
                         "cutoff":1}},
                       {"name":"synthesizeAll","data":{"noises":[[1,0]],"styles":[[1]]}},
                       {"name":"mixStyles","data":{"firstStyle":[1],"secondStyle":[-1],"alpha":0.5}},
                       {"name":"sample","data":{"seed":3,"style":[1]}},
                       {"name":"sampleAll","data":{"seed":3,"styles":[[1],[-1]]}}],
                     "mode":"sync"}"""),
            // E21.9
            new Example(ML + "BigGANProcessor classes",
                    "one generator for several classes: the class number chooses what it makes", """
                    {"create":"randomModel",
                     "params":{"noiseSize":2,"classCount":2,"embeddingSize":1,"outputSize":3,"truncation":1,"seed":7,
                       "scale":0.5},
                     "actions":[
                       {"name":"generate","data":{"noise":[1,0],"classIndex":1}},
                       {"name":"generateAll","data":{"noises":[[1,0],[1,0]],"classIndexes":[0,1]}},
                       {"name":"sample","data":{"seed":3,"classIndex":0}},
                       {"name":"sampleAll","data":{"seed":3,"classIndexes":[0,1]}}],
                     "mode":"sync"}""")
    );

    private GanExamples() {
    }
}
