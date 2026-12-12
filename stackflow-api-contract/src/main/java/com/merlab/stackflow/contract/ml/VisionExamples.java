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

/** The requests of {@link AlgorithmExamples} to segment, detect and read images with Transformers (E19). */
final class VisionExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E19.1
            new Example(ML + "UNetProcessor",
                    "an encoder, a decoder and the skip connection between them: the channels of both are joined", """
                    {"params":{"encoder":{"separableBlock":{"depthwiseKernels":[[2],[0.5]],"pointwiseWeights":[[1,1],
                      [1,-1]],"biases":[0,0],"stride":1,"activation":"RELU"},"residual":true},
                       "decoder":{"separableBlock":{"depthwiseKernels":[[2],[0.5]],"pointwiseWeights":[[1,1],[1,-1]],
                         "biases":[0,0],"stride":1,"activation":"RELU"},"residual":false},
                       "skipScale":0.5},
                     "actions":[
                       {"name":"apply","data":{"inputs":[[1,2,3],[3,2,1]]}},
                       {"name":"encoderChannels"},
                       {"name":"decoderChannels"}],
                     "mode":"sync"}"""),
            // E19.2
            new Example(ML + "FullyConvolutionalNetworkProcessor",
                    "only filters, no dense layer: one value per position, so every point gets its answer", """
                    {"params":{"layers":[{"kernels":[[-1,1],[0.5,0.5]],"biases":[0,0],"stride":1,"activation":"RELU"},
                       {"layers":[{"kernels":[[[1],[1]]],"biases":[0],"stride":1,"activation":"IDENTITY"}]}]},
                     "actions":[
                       {"name":"apply","data":{"input":[0,0,1,1,0,0]}},
                       {"name":"applyChannels","data":{"inputs":[[0,0,1,1,0,0]]}},
                       {"name":"layerCount"}],
                     "mode":"sync"}"""),
            // E19.3
            new Example(ML + "RCNNProcessor",
                    "a window of 2 slides over the signal; a window whose sum is above 1.5 is an object", """
                    {"params":{"classifier":{"kernels":[[1,1]],"biases":[-1],"stride":1,"activation":"RELU"},
                      "windowLength":2,"stride":1,"threshold":0.5},
                     "actions":[
                       {"name":"detect","data":{"input":[0,0,1,1,0,0,2,2]}},
                       {"name":"windowLength"}],
                     "mode":"sync"}"""),
            // E19.4
            new Example(ML + "FastRCNNProcessor",
                    "the regions are given; it says which ones contain an object (region 1 and 3)", """
                    {"params":{"classifier":{"kernels":[[1,1]],"biases":[-1],"stride":1,"activation":"RELU"},
                      "threshold":0.5},
                     "actions":[
                       {"name":"classify","data":{"regions":[[0,0],[1,1],[0,1],[2,2]]}},
                       {"name":"threshold"}],
                     "mode":"sync"}"""),
            // E19.5
            new Example(ML + "FasterRCNNProcessor",
                    "R-CNN proposes the windows and Fast R-CNN checks them", """
                    {"params":{"proposer":{"classifier":{"kernels":[[1,1]],"biases":[-1],"stride":1,
                      "activation":"RELU"},"windowLength":2,"stride":1,"threshold":0.5},
                       "classifier":{"classifier":{"kernels":[[1,1]],"biases":[-1],"stride":1,"activation":"RELU"},
                         "threshold":0.5}},
                     "actions":[
                       {"name":"detect","data":{"input":[0,0,1,1,0,0,2,2]}}],
                     "mode":"sync"}"""),
            // E19.6
            new Example(ML + "MaskRCNNProcessor",
                    "the same, and a mask says which points of each window belong to the object", """
                    {"params":{"detector":{"proposer":{"classifier":{"kernels":[[1,1]],"biases":[-1],"stride":1,
                      "activation":"RELU"},"windowLength":2,"stride":1,"threshold":0.5},
                         "classifier":{"classifier":{"kernels":[[1,1]],"biases":[-1],"stride":1,"activation":"RELU"},
                           "threshold":0.5}},
                       "maskThreshold":0.5},
                     "actions":[
                       {"name":"detect","data":{"input":[0,0,1,1,0,0,2,2]}},
                       {"name":"maskThreshold"}],
                     "mode":"sync"}"""),
            // E19.7
            new Example(ML + "VisionTransformerProcessor",
                    "the input is cut into patches of 2; a Transformer reads the patches", """
                    {"params":{"patchSize":2,"encoder":{"layers":[{"temperature":1,"feedForwardScale":0.5,
                      "feedForwardBias":0}]}},
                     "actions":[
                       {"name":"encode","data":{"signal":[1,2,3,4,5,6]}},
                       {"name":"encode","data":{"image":[[1,2,3,4],[5,6,7,8]]}},
                       {"name":"encode","data":{"inputs":[[1,2,3,4]]}},
                       {"name":"patchSize"}],
                     "mode":"sync"}"""),
            new Example(ML + "VisionTransformerProcessor patches",
                    "an image of 2 rows, cut into patches 1 high and 2 wide", """
                    {"params":{"patchHeight":1,"patchWidth":2,"encoder":{"layers":[{"temperature":1,
                      "feedForwardScale":0.5,"feedForwardBias":0}]}},
                     "actions":[
                       {"name":"encode","data":{"image":[[1,2,3,4],[5,6,7,8]]}},
                       {"name":"patchHeight"},
                       {"name":"patchWidth"}],
                     "mode":"sync"}"""),
            // E19.8
            new Example(ML + "SwinTransformerProcessor",
                    "attention only inside windows of 2; the shift lets the windows overlap", """
                    {"params":{"windowSize":2,"shiftSize":1,"temperature":1},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2,3,10]}},
                       {"name":"apply","data":{"inputs":[[1,2,3,10]]}},
                       {"name":"shiftSize"}],
                     "mode":"sync"}"""),
            // E19.9
            new Example(ML + "DeiTProcessor",
                    "a student ViT learns from a teacher; without a teacher model, a scale and a bias stand for it", """
                    {"params":{"student":{"patchSize":2,"encoder":{"layers":[{"temperature":1,"feedForwardScale":0.5,
                      "feedForwardBias":0}]}},
                       "teacherScale":1,"teacherBias":0,"distillationWeight":0.5},
                     "actions":[
                       {"name":"studentEncoding","data":{"input":[1,2,3,4]}},
                       {"name":"teacherSignal","data":{"input":[1,2,3,4]}},
                       {"name":"distilledRepresentation","data":{"input":[1,2,3,4]}},
                       {"name":"hasTeacherModel"}],
                     "mode":"sync"}"""),
            new Example(ML + "DeiTProcessor teacher",
                    "the same with a teacher ViT that reads patches of 1", """
                    {"params":{"student":{"patchSize":2,"encoder":{"layers":[{"temperature":1,"feedForwardScale":0.5,
                      "feedForwardBias":0}]}},
                       "teacher":{"patchSize":1,"encoder":{"layers":[{"temperature":1,"feedForwardScale":0.5,
                         "feedForwardBias":0}]}},
                       "teacherScale":1,"teacherBias":0,"distillationWeight":0.5},
                     "actions":[
                       {"name":"teacherSignal","data":{"input":[1,2,3,4]}},
                       {"name":"distilledRepresentation","data":{"input":[1,2,3,4]}}],
                     "mode":"sync"}""")
    );

    private VisionExamples() {
    }
}
