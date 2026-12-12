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

/** The requests of {@link AlgorithmExamples} for diffusion and other generative models (E22). */
final class DiffusionExamples {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String NN = "com.merlab.signals.nn.processor.";

    static final List<Example> ALL = List.of(
            // E22.1
            new Example(ML + "DiffusionDenoisingProcessor",
                    "noise is added in 3 steps; train teaches a denoiser, which predicts the noise to remove", """
                    {"params":{"steps":3,"betaStart":0.1,"betaEnd":0.3,"seed":7},
                     "actions":[
                       {"name":"train","trainerParams":{"epochs":200,"learningRate":0.05,"seed":7},
                         "data":{"cleanSignals":[[1,1,0,0],[0,0,1,1]]}},
                       {"name":"beta","data":{"step":1}},
                       {"name":"alphaBar","data":{"step":2}},
                       {"name":"addNoise","data":{"cleanSignal":[1,1,0,0],"step":2}},
                       {"name":"denoiseStep","data":{"noisySignal":[1,1,0,0],"step":2,"predictedNoise":[0,0,0,0]}},
                       {"name":"reconstruct","data":{"noisyFinal":[1,1,0,0],"model":{"weights":[[0,0,0,0],[0,0,0,0],
                         [0,0,0,0]],"biases":[[0,0,0,0],[0,0,0,0],[0,0,0,0]]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "DiffusionDenoiserModel",
                    "the network that predicts the noise: one row of weights per step", """
                    {"params":{"weights":[[0.5,0.5],[0.5,0.5],[0.5,0.5]],"biases":[[0,0],[0,0],[0,0]]},
                     "actions":[
                       {"name":"predict","data":{"noisySignal":[1,2],"step":1}}],
                     "mode":"sync"}"""),
            new Example(ML + "DiffusionDenoiserTrainer",
                    "it learns to predict the noise of two patterns; noiseLoss measures an untrained model", """
                    {"params":{"epochs":200,"learningRate":0.05,"seed":7},
                     "actions":[
                       {"name":"train","data":{"diffusion":{"steps":3,"betaStart":0.1,"betaEnd":0.3,"seed":7},
                         "cleanSignals":[[1,1,0,0],[0,0,1,1]]}},
                       {"name":"noiseLoss","data":{"diffusion":{"steps":3,"betaStart":0.1,"betaEnd":0.3,"seed":7},
                         "model":{"weights":[[0,0,0,0],[0,0,0,0],[0,0,0,0]],"biases":[[0,0,0,0],[0,0,0,0],[0,0,0,0]]},
                         "cleanSignals":[[1,1,0,0],[0,0,1,1]],"seed":7}}],
                     "mode":"sync"}"""),
            // E22.2
            new Example(NN + "DDPMProcessor",
                    "classic diffusion: noise is added and removed again step by step; sample starts from pure noise", """
                    {"params":{"timesteps":10,"betaStart":0.01,"betaEnd":0.2,"denoiserScale":0.5},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"addNoise","data":{"clean":[1,1],"timestep":5,"noise":[0.5,-0.5]}},
                       {"name":"sample","data":{"length":3,"seed":7}},
                       {"name":"reverseStep","data":{"noisy":[1,1],"timestep":5}},
                       {"name":"reverse","data":{"noisy":[1,1],"startTimestep":5}}],
                     "mode":"sync"}"""),
            // E22.3
            new Example(NN + "DDIMProcessor",
                    "the same schedule, but it may skip steps: here 5 instead of 10", """
                    {"params":{"timesteps":10,"betaStart":0.01,"betaEnd":0.2,"denoiserScale":0.5},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"sample","data":{"length":3,"seed":7,"steps":5}},
                       {"name":"reverseStep","data":{"noisy":[1,1],"timestep":5,"previousTimestep":2}}],
                     "mode":"sync"}"""),
            // E22.4
            new Example(NN + "ScoreBasedModelProcessor",
                    "the score points towards more likely values; Langevin sampling follows it", """
                    {"params":{"sigmaMin":0.1,"sigmaMax":1,"scoreScale":1},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"score","data":{"value":1,"sigma":0.5}},
                       {"name":"langevinSample","data":{"length":3,"stepsPerLevel":5,"seed":7}}],
                     "mode":"sync"}"""),
            new Example(NN + "ScoreBasedSDEProcessor",
                    "the same as a continuous process, with a diffusion term", """
                    {"params":{"sigmaMin":0.1,"sigmaMax":1,"scoreScale":1,"diffusionScale":1},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"score","data":{"value":1,"sigma":0.5}},
                       {"name":"diffusion","data":{"sigma":0.5}},
                       {"name":"reverseSample","data":{"length":3,"steps":5,"seed":7}}],
                     "mode":"sync"}"""),
            // E22.5
            new Example(NN + "LatentDiffusionProcessor",
                    "diffusion in a smaller space: encode halves 2 4 to 1 2, decode doubles it back", """
                    {"params":{"timesteps":10,"betaStart":0.01,"betaEnd":0.2,"latentScale":0.5,"latentBias":0,
                      "denoiserScale":0.5},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"encode","data":{"input":[2,4]}},
                       {"name":"decode","data":{"latent":[1,2]}},
                       {"name":"addNoise","data":{"latent":[1,1],"timestep":5,"noise":[0.5,-0.5]}},
                       {"name":"sample","data":{"length":3,"seed":7}}],
                     "mode":"sync"}"""),
            // E22.6
            new Example(NN + "ConditionalDiffusionProcessor",
                    "the condition steers the samples: 1 gives values near -3.3, -1 values near 4", """
                    {"params":{"timesteps":10,"betaStart":0.01,"betaEnd":0.2,"conditionScale":1,"denoiserScale":0.5},
                     "actions":[
                       {"name":"predict","data":{"conditions":[1,-1]}},
                       {"name":"addNoise","data":{"clean":[1,1],"timestep":5,"noise":[0.5,-0.5],"condition":1}},
                       {"name":"reverseStep","data":{"noisy":[1,1],"timestep":5,"condition":1}},
                       {"name":"sample","data":{"length":3,"condition":1,"seed":7}},
                       {"name":"sample","data":{"length":3,"condition":-1,"seed":7}}],
                     "mode":"sync"}"""),
            // E22.7
            new Example(NN + "DiffusionTransformerProcessor",
                    "a Transformer block predicts the noise", """
                    {"params":{"timesteps":10,"betaStart":0.01,"betaEnd":0.2,"timestepScale":0.1,"conditionScale":1,
                       "transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"denoise","data":{"noisy":[1,1],"timestep":5,"condition":1}},
                       {"name":"sample","data":{"length":3,"condition":1,"seed":7}}],
                     "mode":"sync"}"""),
            // E22.8
            new Example(NN + "ConsistencyModelProcessor",
                    "it jumps from noise to a sample in very few steps (here 2)", """
                    {"params":{"sigmaMin":0.1,"sigmaMax":1,"consistencyScale":1,"denoiserScale":0.5},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"consistency","data":{"noisy":[1,2],"sigma":0.5}},
                       {"name":"sample","data":{"length":3,"steps":2,"seed":7}}],
                     "mode":"sync"}"""),
            // E22.9
            new Example(NN + "RectifiedFlowProcessor",
                    "straight paths from the start towards a target; the velocity says how fast", """
                    {"params":{"integrationSteps":10,"conditionScale":1,"velocityScale":1},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"transport","data":{"start":[0,0],"target":2}},
                       {"name":"velocity","data":{"state":0,"time":0.5,"target":2}},
                       {"name":"sample","data":{"length":3,"condition":2,"seed":7}}],
                     "mode":"sync"}"""),
            // E22.10
            new Example(NN + "SchrodingerBridgeProcessor",
                    "a bridge between a source and a target: halfway between 0 0 and 2 4 is 1 2", """
                    {"params":{"steps":10,"driftScale":1,"diffusionScale":0.1},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"interpolate","data":{"source":[0,0],"target":[2,4],"time":0.5}},
                       {"name":"sample","data":{"length":3,"source":0,"target":2,"seed":7}}],
                     "mode":"sync"}"""),
            // E22.11
            new Example(ML + "NormalizingFlowProcessor",
                    "an invertible change that turns the samples into mean 0 and spread 1, and back", """
                    {"create":"fitStandardizingFlow",
                     "params":{"samples":[[1,10],[3,20],[5,30]]},
                     "actions":[
                       {"name":"forward","data":{"input":[3,20]}},
                       {"name":"inverse","data":{"input":[0,0]}},
                       {"name":"forwardAll","data":{"inputs":[[1,10],[5,30]]}},
                       {"name":"inverseAll","data":{"inputs":[[1,1]]}},
                       {"name":"logProbability","data":{"input":[3,20]}},
                       {"name":"logAbsDeterminant"}],
                     "mode":"sync"}"""),
            new Example(ML + "NADEProcessor",
                    "each value is predicted from the ones before it; after a 1 comes almost surely another 1", """
                    {"create":"train",
                     "params":{"samples":[[1,1,0],[1,1,0],[0,0,1],[1,1,0]],"epochs":300,"learningRate":0.5},
                     "actions":[
                       {"name":"probabilities","data":{"values":[1,1,0]}},
                       {"name":"logLikelihood","data":{"values":[1,1,0]}},
                       {"name":"logLikelihoods","data":{"values":[[1,1,0],[1,0,1]]}},
                       {"name":"averageNegativeLogLikelihood","data":{"values":[[1,1,0],[0,0,1]]}},
                       {"name":"sample","data":{"seed":7}}],
                     "mode":"sync"}"""),
            // E22.12
            new Example(ML + "PixelCNNProcessor",
                    "the chance of each pixel from the one before; updateParameters turns it the other way", """
                    {"params":{"kernel":[2],"bias":-1},
                     "actions":[
                       {"name":"probabilities","data":{"pixels":[1,0,1,1]}},
                       {"name":"logLikelihood","data":{"pixels":[1,0,1,1]}},
                       {"name":"probabilitiesAll","data":{"sequences":[[1,0,1]]}},
                       {"name":"logLikelihoods","data":{"sequences":[[1,0,1],[1,1,1]]}},
                       {"name":"averageNegativeLogLikelihood","data":{"sequences":[[1,0,1]]}},
                       {"name":"sample","data":{"length":4,"seed":7}},
                       {"name":"updateParameters","data":{"kernel":[-2],"bias":1}},
                       {"name":"probabilities","data":{"pixels":[1,0,1,1]}},
                       {"name":"train","data":{"sequences":[[1,0,1,0,1,0],[0,1,0,1,0,1]],"epochs":300,"learningRate":0.5}},
                       {"name":"probabilities","data":{"pixels":[1,0,1,1]}}],
                     "mode":"sync"}"""),
            new Example(ML + "PixelCNNTrainer",
                    "it learns from 1 0 1 0 … that the next pixel is the opposite one; also from a given model", """
                    {"params":{},
                     "actions":[
                       {"name":"train","data":{"sequences":[[1,0,1,0,1,0],[0,1,0,1,0,1]],"receptiveField":1,
                         "epochs":300,"learningRate":0.5}},
                       {"name":"train","data":{"model":{"kernel":[0],"bias":0},"sequences":[[1,0,1,0,1,0],
                         [0,1,0,1,0,1]],"epochs":300,"learningRate":0.5}}],
                     "mode":"sync"}"""),
            // E22.13
            new Example(ML + "PixelRNNProcessor",
                    "the same with a memory of all the pixels before", """
                    {"params":{"inputWeight":2,"recurrentWeight":0.5,"bias":-1},
                     "actions":[
                       {"name":"probabilities","data":{"pixels":[1,0,1,1]}},
                       {"name":"logLikelihood","data":{"pixels":[1,0,1,1]}},
                       {"name":"probabilitiesAll","data":{"sequences":[[1,0,1]]}},
                       {"name":"logLikelihoods","data":{"sequences":[[1,0,1],[1,1,1]]}},
                       {"name":"averageNegativeLogLikelihood","data":{"sequences":[[1,0,1]]}},
                       {"name":"sample","data":{"length":4,"seed":7}},
                       {"name":"updateParameters","data":{"inputWeight":-2,"recurrentWeight":0,"bias":1}},
                       {"name":"probabilities","data":{"pixels":[1,0,1,1]}},
                       {"name":"train","data":{"sequences":[[1,0,1,0,1,0],[0,1,0,1,0,1]],"epochs":300,"learningRate":0.5}},
                       {"name":"probabilities","data":{"pixels":[1,0,1,1]}}],
                     "mode":"sync"}"""),
            new Example(ML + "PixelRNNTrainer",
                    "the same learning for the recurrent model", """
                    {"params":{},
                     "actions":[
                       {"name":"train","data":{"sequences":[[1,0,1,0,1,0],[0,1,0,1,0,1]],"epochs":300,"learningRate":0.5}},
                       {"name":"train","data":{"model":{"inputWeight":0,"recurrentWeight":0,"bias":0},
                         "sequences":[[1,0,1,0,1,0],[0,1,0,1,0,1]],"epochs":300,"learningRate":0.5}}],
                     "mode":"sync"}""")
    );

    private DiffusionExamples() {
    }
}
