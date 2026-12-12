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

/** The requests of {@link AlgorithmExamples} for autoencoders (E20): two patterns, 1 1 0 0 and 0 0 1 1. */
final class AutoencoderExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E20.1
            new Example(ML + "SparseAutoencoderProcessor",
                    "4 numbers are squeezed into a code of 2 and rebuilt; train learns from two patterns", """
                    {"create":"train",
                     "params":{"samples":[[1,1,0,0],[0,0,1,1],[1,1,0,0],[0,0,1,1]],"codeSize":2,"epochs":500,
                       "learningRate":0.1,"sparsityCoefficient":0.001,"seed":42},
                     "actions":[
                       {"name":"encode","data":{"input":[1,1,0,0]}},
                       {"name":"decode","data":{"code":[1,0]}},
                       {"name":"reconstruct","data":{"input":[1,1,0,0]}},
                       {"name":"reconstructAll","data":{"inputs":[[1,1,0,0],[0,0,1,1]]}}],
                     "mode":"sync"}"""),
            // E20.2
            new Example(ML + "DenoisingAutoencoderProcessor",
                    "it learns to rebuild the clean pattern from a noisy copy (noise 0.1, fixed seed)", """
                    {"create":"train",
                     "params":{"cleanSamples":[[1,1,0,0],[0,0,1,1],[1,1,0,0],[0,0,1,1]],"codeSize":2,"epochs":500,
                       "learningRate":0.1,"sparsityCoefficient":0.001,"noiseStd":0.1,"seed":42},
                     "actions":[
                       {"name":"corrupt","data":{"cleanInput":[1,1,0,0]}},
                       {"name":"reconstruct","data":{"cleanInput":[1,1,0,0]}},
                       {"name":"reconstructAll","data":{"cleanInputs":[[1,1,0,0],[0,0,1,1]]}}],
                     "mode":"sync"}"""),
            // E20.3
            new Example(ML + "ContractiveAutoencoderProcessor",
                    "the code may change only a little when the input changes a little", """
                    {"create":"train",
                     "params":{"samples":[[1,1,0,0],[0,0,1,1],[1,1,0,0],[0,0,1,1]],"codeSize":2,"epochs":500,
                       "learningRate":0.1,"sparsityCoefficient":0.001,"contractiveCoefficient":0.01,"seed":42},
                     "actions":[
                       {"name":"reconstruct","data":{"input":[1,1,0,0]}},
                       {"name":"reconstructAll","data":{"inputs":[[1,1,0,0],[0,0,1,1]]}},
                       {"name":"contractivePenalty","data":{"code":[0.5,0.5]}}],
                     "mode":"sync"}"""),
            // E20.4
            new Example(ML + "ConvolutionalAutoencoderProcessor",
                    "the encoder filter halves the values and the decoder doubles them: the signal comes back", """
                    {"params":{"encoder":{"kernels":[[0.5]],"biases":[0],"stride":1,"activation":"IDENTITY"},
                       "decoder":{"kernels":[[2]],"biases":[0],"stride":1,"activation":"IDENTITY"}},
                     "actions":[
                       {"name":"reconstruct","data":{"input":[1,1,0,0]}},
                       {"name":"reconstructAll","data":{"inputs":[[1,1,0,0]]}},
                       {"name":"primaryReconstruction","data":{"input":[1,1,0,0]}}],
                     "mode":"sync"}"""),
            // E20.5
            new Example(ML + "VariationalAutoencoderProcessor",
                    "a code with a mean and a spread; after training it rebuilds both patterns", """
                    {"params":{"meanProjection":[[0.5,0.5,-0.5,-0.5]],"meanBias":[0],
                       "logVarianceProjection":[[0,0,0,0]],"logVarianceBias":[-4],
                       "decoderProjection":[[0.1],[0.1],[-0.1],[-0.1]],"decoderBias":[0.5,0.5,0.5,0.5]},
                     "actions":[
                       {"name":"reconstruct","data":{"samples":[[1,1,0,0],[0,0,1,1]],"seed":7}},
                       {"name":"train","data":{"samples":[[1,1,0,0],[0,0,1,1],[1,1,0,0],[0,0,1,1]],"epochs":3000,
                         "learningRate":0.2,"beta":0.1,"seed":7}},
                       {"name":"reconstruct","data":{"samples":[[1,1,0,0],[0,0,1,1]],"seed":7}},
                       {"name":"reconstruct","data":{"samples":[[1,1,0,0],[0,0,1,1]]}}],
                     "mode":"sync"}"""),
            // E20.6
            new Example(ML + "BetaVariationalAutoencoderProcessor",
                    "with beta 4 the spread counts 4 times: the code collapses and both patterns look alike", """
                    {"params":{"vae":{"meanProjection":[[0.5,0.5,-0.5,-0.5]],"meanBias":[0],
                         "logVarianceProjection":[[0,0,0,0]],"logVarianceBias":[-4],
                         "decoderProjection":[[0.1],[0.1],[-0.1],[-0.1]],"decoderBias":[0.5,0.5,0.5,0.5]},
                       "beta":4},
                     "actions":[
                       {"name":"train","data":{"samples":[[1,1,0,0],[0,0,1,1],[1,1,0,0],[0,0,1,1]],"epochs":3000,
                         "learningRate":0.05,"seed":7}},
                       {"name":"reconstruct","data":{"samples":[[1,1,0,0],[0,0,1,1]],"seed":7}},
                       {"name":"beta"}],
                     "mode":"sync"}"""),
            // E20.7
            new Example(ML + "VectorQuantizedVAEProcessor",
                    "each input is replaced by the nearest of 2 codes of a codebook: code 1 and code 0", """
                    {"create":"train",
                     "params":{"samples":[[1,1,0,0],[0,0,1,1],[1,1,0,0],[0,0,1,1]],"latentSize":2,"codebookSize":2,
                       "epochs":1000,"learningRate":0.1,"commitmentCoefficient":0.25,"seed":1},
                     "actions":[
                       {"name":"encode","data":{"input":[1,1,0,0]}},
                       {"name":"quantize","data":{"encoded":[1,0]}},
                       {"name":"decode","data":{"quantized":[1,0]}},
                       {"name":"reconstruct","data":{"input":[1,1,0,0]}},
                       {"name":"reconstructAll","data":{"inputs":[[1,1,0,0],[0,0,1,1]]}}],
                     "mode":"sync"}"""),
            // E20.8
            new Example(ML + "MaskedAutoencoderProcessor",
                    "half of the values are hidden (mask true); it fills them in from what it learned", """
                    {"create":"train",
                     "params":{"cleanSamples":[[1,1,0,0],[0,0,1,1],[1,1,0,0],[0,0,1,1]],"codeSize":2,"epochs":500,
                       "learningRate":0.1,"sparsityCoefficient":0.001,"maskRate":0.5,"seed":1},
                     "actions":[
                       {"name":"mask","data":{"cleanInput":[1,1,0,0]}},
                       {"name":"reconstruct","data":{"cleanInput":[1,1,0,0]}},
                       {"name":"reconstructAll","data":{"cleanInputs":[[1,1,0,0],[0,0,1,1]]}}],
                     "mode":"sync"}""")
    );

    private AutoencoderExamples() {
    }
}
