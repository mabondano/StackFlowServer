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

/** The requests of {@link AlgorithmExamples} that combine text, image, audio and video (E29). */
final class MultimodalExamples {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String NN = "com.merlab.signals.nn.processor.";

    static final List<Example> ALL = List.of(
            // E29.1
            new Example(NN + "MultimodalProcessor",
                    "two kinds of data (for example image and text) fused into one signal", """
                    {"params":{"firstScale":1,"secondScale":1,"fusionBias":0,"temperature":1},
                     "actions":[
                       {"name":"fuse","data":{"first":[1,0],"second":[0,1]}},
                       {"name":"predict","data":{"features":[1,0,0,1]}}],
                     "mode":"sync"}"""),
            // E29.2
            new Example(NN + "MultimodalTransformerProcessor",
                    "the same fusion, then a Transformer block", """
                    {"params":{"fusion":{"firstScale":1,"secondScale":1,"fusionBias":0,"temperature":1},
                      "transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                     "actions":[
                       {"name":"fuseAndTransform","data":{"first":[1,0],"second":[0,1]}},
                       {"name":"predict","data":{"features":[1,0,0,1]}}],
                     "mode":"sync"}"""),
            // E29.3
            new Example(NN + "VisionLanguageProcessor",
                    "an image and a text that say almost the same thing: similarity near 1", """
                    {"params":{"visionScale":1,"languageScale":1,"fusionBias":0,"similarityTemperature":1,
                      "transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                     "actions":[
                       {"name":"align","data":{"visionEmbedding":[1,0],"languageEmbedding":[1,0.1]}},
                       {"name":"similarity","data":{"visionEmbedding":[1,0],"languageEmbedding":[1,0.1]}},
                       {"name":"predict","data":{"features":[1,0,1,0.1]}}],
                     "mode":"sync"}"""),
            // E29.4
            new Example(NN + "VisionLanguageTransformerProcessor",
                    "the alignment of image and text, then a Transformer; unrelated ones give 0", """
                    {"params":{"alignment":{"visionScale":1,"languageScale":1,"fusionBias":0,"similarityTemperature":1,
                      "transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                      "transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                     "actions":[
                       {"name":"alignAndTransform","data":{"visionEmbedding":[1,0],"languageEmbedding":[1,0.1]}},
                       {"name":"similarity","data":{"visionEmbedding":[1,0],"languageEmbedding":[0,1]}},
                       {"name":"predict","data":{"features":[1,0,1,0.1]}}],
                     "mode":"sync"}"""),
            // E29.5
            new Example(NN + "ContrastiveVisionLanguageProcessor",
                    "pairs of image and text: the loss is small when each image matches its own text", """
                    {"params":{"temperature":0.5},
                     "actions":[
                       {"name":"similarity","data":{"vision":[1,0],"language":[1,0.1]}},
                       {"name":"symmetricLoss","data":{"visions":[[1,0],[0,1]],"languages":[[1,0.1],[0.1,1]]}},
                       {"name":"predict","data":{"features":[1,0,1,0.1]}}],
                     "mode":"sync"}"""),
            // E29.6
            new Example(NN + "ClipStyleProcessor",
                    "like CLIP: one encoder for images, one for texts, and a shared space", """
                    {"params":{"visionScale":1,"visionBias":0,"textScale":1,"textBias":0,"temperature":0.5},
                     "actions":[
                       {"name":"encodeVision","data":{"input":[3,4]}},
                       {"name":"encodeText","data":{"input":[1,0]}},
                       {"name":"similarity","data":{"vision":[1,0],"text":[1,0.1]}},
                       {"name":"symmetricLoss","data":{"visions":[[1,0],[0,1]],"texts":[[1,0.1],[0.1,1]]}},
                       {"name":"predict","data":{"features":[1,0,1,0.1]}}],
                     "mode":"sync"}"""),
            // E29.7
            new Example(NN + "ImageTextEncoderDecoderProcessor",
                    "it reads an image and the start of a text, and continues the text", """
                    {"params":{"imageScale":1,"textScale":1,"encoder":{"layers":[{"temperature":1,
                      "feedForwardScale":0.5,"feedForwardBias":0}]},"decoder":{"temperature":1,"feedForwardScale":0.5,
                      "feedForwardBias":0}},
                     "actions":[
                       {"name":"decode","data":{"imageEmbedding":[1,0],"textPrefix":[0.5,0.5]}},
                       {"name":"predict","data":{"features":[1,0,0.5,0.5]}},
                       {"name":"defaults"}],
                     "mode":"sync"}"""),
            new Example(NN + "ImageTextEncoderDecoderProcessor defaults",
                    "the same with the values that MerLabCore brings", """
                    {"create":"defaults",
                     "params":{},
                     "actions":[
                       {"name":"predict","data":{"features":[1,0,0.5,0.5]}}],
                     "mode":"sync"}"""),
            // E29.8
            new Example(NN + "AudioLanguageProcessor",
                    "the same alignment for a sound and a text", """
                    {"params":{"audioScale":1,"languageScale":1,"fusionBias":0,"similarityTemperature":1,
                      "transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                     "actions":[
                       {"name":"align","data":{"audioEmbedding":[1,0],"languageEmbedding":[1,0.1]}},
                       {"name":"similarity","data":{"audioEmbedding":[1,0],"languageEmbedding":[1,0.1]}},
                       {"name":"predict","data":{"features":[1,0,1,0.1]}}],
                     "mode":"sync"}"""),
            // E29.9
            new Example(NN + "SpeechLanguageProcessor",
                    "speech frames are smoothed first; then they are compared with a text of the same size", """
                    {"params":{"speechScale":1,"languageScale":1,"smoothing":0.5,"similarityTemperature":1,
                      "transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                     "actions":[
                       {"name":"encodeSpeech","data":{"frames":[1,0,1,0]}},
                       {"name":"align","data":{"speechFrames":[1,0,1,0],"languageEmbedding":[1,0,1,0.1]}},
                       {"name":"similarity","data":{"speechFrames":[1,0,1,0],"languageEmbedding":[1,0,1,0.1]}},
                       {"name":"predict","data":{"features":[1,0,1,0.1]}}],
                     "mode":"sync"}"""),
            // E29.10
            new Example(NN + "VideoLanguageProcessor",
                    "a video is a list of frames: their average is compared with a text", """
                    {"params":{"videoScale":1,"languageScale":1,"similarityTemperature":1,
                      "transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                     "actions":[
                       {"name":"encodeVideo","data":{"frames":[[1,0],[0.5,0.5]]}},
                       {"name":"align","data":{"frames":[[1,0],[0.5,0.5]],"languageEmbedding":[1,0.1]}},
                       {"name":"similarity","data":{"frames":[[1,0],[0.5,0.5]],"languageEmbedding":[1,0.1]}},
                       {"name":"predict","data":{"features":[1,0,1,0.1]}}],
                     "mode":"sync"}"""),
            // E29.11
            new Example(NN + "MultimodalLLMBoundaryProcessor",
                    "it only prepares the context and the prompt for a language model; it calls none", """
                    {"params":{"modelIdentifier":"llama3","contextEncoder":{"fusion":{"firstScale":1,"secondScale":1,
                      "fusionBias":0,"temperature":1},"transformer":{"temperature":1,"feedForwardScale":0.5,
                      "feedForwardBias":0}}},
                     "actions":[
                       {"name":"encodeContext","data":{"firstModality":[1,0],"secondModality":[0,1]}},
                       {"name":"buildPrompt","data":{"instruction":"Describe the image","firstModality":[1,0],
                         "secondModality":[0,1]}},
                       {"name":"predict","data":{"features":[1,0,0,1]}}],
                     "mode":"sync"}"""),
            new Example(NN + "MultimodalLLMBoundaryProcessor defaults",
                    "the same with the values that MerLabCore brings", """
                    {"create":"defaults",
                     "params":{"modelIdentifier":"llama3"},
                     "actions":[
                       {"name":"predict","data":{"features":[1,0,0,1]}}],
                     "mode":"sync"}"""),
            // E29.12
            new Example(ML + "MultimodalMixtureOfExpertsProcessor",
                    "one mixture of experts per kind of data; only the strongest kind answers", """
                    {"params":{"modalityExperts":[
                       {"class":"TrainableMixtureOfExpertsProcessor.random","inputDimension":2,"outputDimension":1,
                         "expertCount":2,"topK":1,"seed":1,"scale":0.5},
                       {"class":"TrainableMixtureOfExpertsProcessor.random","inputDimension":2,"outputDimension":1,
                         "expertCount":2,"topK":1,"seed":1,"scale":0.5}],
                       "modalityScales":[1,0.5],"topK":1,"temperature":1},
                     "actions":[
                       {"name":"predict","data":{"modalities":[[1,0],[0,1]]}},
                       {"name":"selectedModalities","data":{"modalities":[[1,0],[0,1]]}}],
                     "mode":"sync"}""")
    );

    private MultimodalExamples() {
    }
}
