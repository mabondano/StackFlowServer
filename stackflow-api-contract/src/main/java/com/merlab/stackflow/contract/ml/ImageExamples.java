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

/** The requests of {@link AlgorithmExamples} for convolutional networks (E18): a signal stands for a row of pixels. */
final class ImageExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E18.1
            new Example(ML + "ConvolutionalNeuralNetworkProcessor",
                    "two filters slide over the signal: the first finds where it rises, the second smooths it", """
                    {"params":{"kernels":[[-1,1],[0.5,0.5]],"biases":[0,0],"stride":1,"activation":"RELU"},
                     "actions":[
                       {"name":"apply","data":{"input":[0,0,1,1,0,0]}},
                       {"name":"apply","data":{"inputs":[[0,1,0,1,0,1]]}},
                       {"name":"filterCount"},
                       {"name":"kernelLength"}],
                     "mode":"sync"}"""),
            new Example(ML + "ConvolutionalNeuralNetworkProcessor layers",
                    "two layers: the second adds both channels and takes every second value (stride 2)", """
                    {"params":{"layers":[{"kernels":[[[-1,1]],[[0.5,0.5]]],"biases":[0,0],"stride":1,"activation":"RELU"},
                       {"kernels":[[[1,0],[0,1]]],"biases":[0],"stride":2,"activation":"IDENTITY"}]},
                     "actions":[
                       {"name":"apply","data":{"input":[0,0,1,1,0,0]}},
                       {"name":"layerCount"},
                       {"name":"outputChannelCount"}],
                     "mode":"sync"}"""),
            // E18.2
            new Example(ML + "LeNetProcessor",
                    "filters, an average per channel, one layer: the first number says that there is a step", """
                    {"params":{"convolutionLayers":[{"kernels":[[[-1,1]],[[0.5,0.5]]],"biases":[0,0],"stride":1,
                      "activation":"RELU"}],
                       "outputWeights":[[1,0],[0,1]],"outputBiases":[0,0]},
                     "actions":[
                       {"name":"predict","data":{"input":[0,0,1,1,0,0]}},
                       {"name":"predict","data":{"input":[1,1,1,1,1,1]}},
                       {"name":"convolutionLayerCount"},
                       {"name":"outputWidth"}],
                     "mode":"sync"}"""),
            // E18.3
            new Example(ML + "AlexNetProcessor",
                    "the same filters, but it keeps the largest value of each channel", """
                    {"params":{"convolutionLayers":[{"kernels":[[[-1,1]],[[0.5,0.5]]],"biases":[0,0],"stride":1,
                      "activation":"RELU"}],
                       "outputWeights":[[1,0],[0,1]],"outputBiases":[0,0]},
                     "actions":[
                       {"name":"predict","data":{"input":[0,0,1,1,0,0]}},
                       {"name":"predict","data":{"input":[1,1,1,1,1,1]}},
                       {"name":"convolutionLayerCount"},
                       {"name":"outputWidth"}],
                     "mode":"sync"}"""),
            // E18.4
            new Example(ML + "VGGProcessor",
                    "the same filters in the style of VGG: small kernels, an average per channel", """
                    {"params":{"convolutionLayers":[{"kernels":[[[-1,1]],[[0.5,0.5]]],"biases":[0,0],"stride":1,
                      "activation":"RELU"}],
                       "outputWeights":[[1,0],[0,1]],"outputBiases":[0,0]},
                     "actions":[
                       {"name":"predict","data":{"input":[0,0,1,1,0,0]}},
                       {"name":"predict","data":{"input":[1,1,1,1,1,1]}},
                       {"name":"convolutionLayerCount"},
                       {"name":"outputWidth"}],
                     "mode":"sync"}"""),
            // E18.5
            new Example(ML + "InceptionProcessor",
                    "two branches look at the same signal in parallel; their channels are joined", """
                    {"params":{"branches":[{"kernels":[[-1,1]],"biases":[0],"stride":1,"activation":"RELU"},
                       {"kernels":[[0.5,0.5]],"biases":[0],"stride":1,"activation":"RELU"}],
                       "outputWeights":[[1,0],[0,1]],"outputBiases":[0,0]},
                     "actions":[
                       {"name":"predict","data":{"input":[0,0,1,1,0,0]}},
                       {"name":"branchCount"}],
                     "mode":"sync"}"""),
            // E18.6
            new Example(ML + "ResNetProcessor",
                    "the input is added to what the layers make of it (skip connection); negatives become 0", """
                    {"params":{"mainLayers":[{"kernels":[[[1]]],"biases":[0],"stride":1,"activation":"RELU"}],
                      "skipScale":1,"bias":0,"activation":"RELU"},
                     "actions":[
                       {"name":"predict","data":{"input":[0,-1,1,2]}},
                       {"name":"skipScale"}],
                     "mode":"sync"}"""),
            // E18.7
            new Example(ML + "DenseNetProcessor",
                    "each block also receives the channels of the blocks before it; a falling step gives 0", """
                    {"params":{"featureBlocks":[{"kernels":[[2]],"biases":[0],"stride":1,"activation":"RELU"},
                       {"layers":[{"kernels":[[[1],[-1]]],"biases":[0],"stride":1,"activation":"RELU"}]}],
                       "outputWeights":[[1,0],[0,1]],"outputBiases":[0,0]},
                     "actions":[
                       {"name":"predict","data":{"input":[0,0,1,1,0,0]}},
                       {"name":"predict","data":{"input":[0,0,-1,-1,0,0]}},
                       {"name":"blockCount"}],
                     "mode":"sync"}"""),
            // E18.8
            new Example(ML + "XceptionProcessor",
                    "each channel gets its own filter (2 and 0.5); then the channels are mixed: sum and difference", """
                    {"params":{"depthwiseKernels":[[2],[0.5]],"pointwiseWeights":[[1,1],[1,-1]],"biases":[0,0],
                      "stride":1,"activation":"RELU"},
                     "actions":[
                       {"name":"apply","data":{"inputs":[[1,2,3],[3,2,1]]}},
                       {"name":"inputChannels"},
                       {"name":"outputChannels"}],
                     "mode":"sync"}"""),
            // E18.9
            new Example(ML + "MobileNetProcessor",
                    "the same block as Xception, with the input added at the end", """
                    {"params":{"separableBlock":{"depthwiseKernels":[[2],[0.5]],"pointwiseWeights":[[1,1],[1,-1]],
                      "biases":[0,0],"stride":1,"activation":"RELU"},
                       "residual":true},
                     "actions":[
                       {"name":"apply","data":{"inputs":[[1,2,3],[3,2,1]]}},
                       {"name":"usesResidual"}],
                     "mode":"sync"}"""),
            // E18.10
            new Example(ML + "ShuffleNetProcessor",
                    "the block in two groups, whose channels are shuffled afterwards", """
                    {"params":{"block":{"depthwiseKernels":[[2],[0.5]],"pointwiseWeights":[[1,1],[1,-1]],"biases":[0,0],
                      "stride":1,"activation":"RELU"},
                       "groups":2},
                     "actions":[
                       {"name":"apply","data":{"inputs":[[1,2,3],[3,2,1]]}},
                       {"name":"groups"}],
                     "mode":"sync"}"""),
            // E18.11
            new Example(ML + "EfficientNetProcessor",
                    "depthScale 2 repeats each stage twice", """
                    {"params":{"stages":[{"separableBlock":{"depthwiseKernels":[[2],[0.5]],"pointwiseWeights":[[1,1],
                      [1,-1]],"biases":[0,0],"stride":1,"activation":"RELU"},"residual":true}],
                       "depthScale":2,"widthScale":1},
                     "actions":[
                       {"name":"apply","data":{"inputs":[[1,2,3],[3,2,1]]}},
                       {"name":"depthRepeats"},
                       {"name":"stageCount"}],
                     "mode":"sync"}"""),
            // E18.12
            new Example(ML + "ConvNeXtProcessor",
                    "the block scaled by 0.5 and added to the input", """
                    {"params":{"block":{"separableBlock":{"depthwiseKernels":[[2],[0.5]],"pointwiseWeights":[[1,1],
                      [1,-1]],"biases":[0,0],"stride":1,"activation":"RELU"},"residual":false},
                       "layerScale":0.5,"residual":true},
                     "actions":[
                       {"name":"apply","data":{"inputs":[[1,2,3],[3,2,1]]}},
                       {"name":"layerScale"}],
                     "mode":"sync"}""")
    );

    private ImageExamples() {
    }
}
