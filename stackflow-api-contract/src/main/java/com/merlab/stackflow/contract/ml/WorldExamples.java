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

/** The requests of {@link AlgorithmExamples} for foundation models and world models (E30). */
final class WorldExamples {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String NN = "com.merlab.signals.nn.processor.";
    private static final String LLM = "com.merlab.signals.llm.";

    static final List<Example> ALL = List.of(
            // E30.1
            new Example(LLM + "model.FoundationModelProcessor",
                    "a language model behind one door: here the small one of MerLabCore, learnt from a text", """
                    {"params":{"loader":{"class":"MiniLLMLoader"},"maxTokens":6,"temperature":0.5},
                     "actions":[
                       {"name":"load","data":{"modelSource":"memory:the cat sat on the mat. the dog sat on the cat."}},
                       {"name":"generate","data":{"prompt":"the dog"}},
                       {"name":"generateFromContext","data":{"instruction":"the cat","context":[1,2]}},
                       {"name":"close"}],
                     "mode":"sync"}"""),
            // E30.2
            new Example(LLM + "model.RetrievalAugmentedProcessor",
                    "RAG: it finds the closest document and answers from it; load fills the model when created", """
                    {"params":{"generator":{"loader":{"class":"MiniLLMLoader"},"maxTokens":6,"temperature":0.5,
                      "load":"memory:the cat sat on the mat. the dog sat on the cat."},
                       "topK":1},
                     "actions":[
                       {"name":"addDocument","data":{"id":"a","text":"the cat sat on the mat"}},
                       {"name":"addDocument","data":{"id":"b","text":"stocks rose today"}},
                       {"name":"retrieve","data":{"query":"where is the cat"}},
                       {"name":"answer","data":{"query":"the cat"}},
                       {"name":"clear"}],
                     "mode":"sync"}"""),
            // E30.3
            new Example(NN + "LargeMultimodalModelProcessor",
                    "it joins several kinds of data and writes the request for a large model; it calls none", """
                    {"params":{"modelIdentifier":"llama3","contextWindow":64,"maxOutputTokens":16,"temperature":0.7,
                      "fusion":{"firstScale":1,"secondScale":1,"fusionBias":0,"temperature":1},
                      "contextMixer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                     "actions":[
                       {"name":"encodeModalities","data":{"modalities":[[1,0],[0,1]]}},
                       {"name":"buildRequest","data":{"instruction":"Describe","modalities":[[1,0],[0,1]]}},
                       {"name":"predict","data":{"features":[1,0,0,1]}}],
                     "mode":"sync"}"""),
            new Example(NN + "LargeMultimodalModelProcessor defaults",
                    "the same with the values that MerLabCore brings", """
                    {"create":"defaults",
                     "params":{"modelIdentifier":"llama3"},
                     "actions":[
                       {"name":"predict","data":{"features":[1,0,0,1]}}],
                     "mode":"sync"}"""),
            // E30.4
            new Example(NN + "VisionLanguageActionProcessor",
                    "it sees an image, reads an order and picks an action: here action 0", """
                    {"params":{"encoder":{"alignment":{"visionScale":1,"languageScale":1,"fusionBias":0,
                      "similarityTemperature":1,"transformer":{"temperature":1,"feedForwardScale":0.5,
                      "feedForwardBias":0}},"transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                      "actionWeights":[[1,0],[0,1]],"actionBiases":[0,0],"temperature":1},
                     "actions":[
                       {"name":"actionValues","data":{"visionEmbedding":[1,0],"languageEmbedding":[1,0.1]}},
                       {"name":"actionProbabilities","data":{"visionEmbedding":[1,0],"languageEmbedding":[1,0.1]}},
                       {"name":"selectAction","data":{"visionEmbedding":[1,0],"languageEmbedding":[1,0.1]}},
                       {"name":"predict","data":{"features":[1,0]}}],
                     "mode":"sync"}"""),
            // E30.5
            new Example(ML + "EmbodiedNeuralArchitectureProcessor",
                    "an agent: it picks an action from what it sees and imagines the next state", """
                    {"params":{"policy":{"encoder":{"alignment":{"visionScale":1,"languageScale":1,"fusionBias":0,
                      "similarityTemperature":1,"transformer":{"temperature":1,"feedForwardScale":0.5,
                      "feedForwardBias":0}},"transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                      "actionWeights":[[1,0],[0,1]],"actionBiases":[0,0],"temperature":1},
                       "dynamics":{"stateSize":2,"actionSize":2,"hiddenWeights":[[1,0,1,0],[0,1,0,1]],
                         "hiddenBiases":[0,0],"outputWeights":[[1,0],[0,1]],"outputBiases":[0,0]}},
                     "actions":[
                       {"name":"step","data":{"state":[0,0],"vision":[1,0],"language":[1,0.1]}},
                       {"name":"rollout","data":{"initialState":[0,0],"observations":[{"vision":[1,0],
                         "language":[1,0.1]},{"vision":[0,1],"language":[0.1,1]}]}}],
                     "mode":"sync"}"""),
            // E30.6
            new Example(ML + "WorldModelProcessor",
                    "it imagines the next state from the state and an action, and a whole path of actions", """
                    {"params":{"transitionWeights":[[0.9,0.1]],"biases":[0],"stateSize":1},
                     "actions":[
                       {"name":"predictNextState","data":{"state":[1],"action":[1]}},
                       {"name":"rollout","data":{"initialState":[1],"actions":[[1],[0],[-1]]}}],
                     "mode":"sync"}"""),
            // E30.7
            new Example(ML + "NeuralWorldModelProcessor",
                    "the same with a hidden layer of neurons", """
                    {"params":{"stateSize":1,"actionSize":1,"hiddenWeights":[[1,1]],"hiddenBiases":[0],
                      "outputWeights":[[1]],"outputBiases":[0]},
                     "actions":[
                       {"name":"predictNextState","data":{"state":[1],"action":[1]}},
                       {"name":"rollout","data":{"initialState":[1],"actions":[[1],[0],[-1]]}}],
                     "mode":"sync"}"""),
            // E30.8
            new Example(ML + "MultimodalWorldModelProcessor",
                    "the state comes from two kinds of observation fused together", """
                    {"params":{"observationFusion":{"firstScale":1,"secondScale":1,"fusionBias":0,"temperature":1},
                       "dynamics":{"stateSize":2,"actionSize":1,"hiddenWeights":[[1,0,1],[0,1,0]],"hiddenBiases":[0,0],
                         "outputWeights":[[1,0],[0,1]],"outputBiases":[0,0]}},
                     "actions":[
                       {"name":"predictNextState","data":{"firstObservation":[1,0],"secondObservation":[0,1],"action":[1]}},
                       {"name":"rollout","data":{"observations":[{"firstObservation":[1,0],"secondObservation":[0,1],
                         "action":[1]},{"firstObservation":[0,1],"secondObservation":[1,0],"action":[0]}]}}],
                     "mode":"sync"}""")
    );

    private WorldExamples() {
    }
}
