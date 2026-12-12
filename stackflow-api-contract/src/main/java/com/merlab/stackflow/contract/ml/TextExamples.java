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

/** The requests of {@link AlgorithmExamples} for text and language models (E16). */
final class TextExamples {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String LLM = "com.merlab.signals.llm.";

    static final List<Example> ALL = List.of(
            // E16.1
            new Example(ML + "BagOfWordsProcessor",
                    "it counts the words of each text; the list of words and the counts are in the state", """
                    {"params":{},
                     "actions":[
                       {"name":"fit","data":{"documents":["the cat eats fish","the dog eats meat","the cat and the dog"]}},
                       {"name":"vectorize","data":{"document":"a cat and a fish"}}],
                     "mode":"sync"}"""),
            // E16.2
            new Example(ML + "Word2VecProcessor",
                    "words used in the same places get similar vectors: cat is near dog, far from car", """
                    {"params":{"embeddingDimension":4,"windowSize":1,"epochs":50,"learningRate":0.05,"seed":42},
                     "actions":[
                       {"name":"fit","data":{"documents":["cat drinks milk","dog drinks milk","cat eats fish",
                         "dog eats meat","car needs fuel","bus needs fuel"]}},
                       {"name":"similarity","data":{"first":"cat","second":"dog"}},
                       {"name":"similarity","data":{"first":"cat","second":"car"}},
                       {"name":"nearestNeighbors","data":{"token":"cat","limit":2}},
                       {"name":"vector","data":{"token":"cat"}}],
                     "mode":"sync"}"""),
            // E16.3
            new Example(ML + "MiniGPTProcessor text",
                    "letters become numbers and back; it is not trained, so it continues by chance", """
                    {"params":{"vocabulary":{"tokens":["<unk>","a","b"," "]},"embeddingSize":8,"seed":42},
                     "actions":[
                       {"name":"encode","data":{"text":"ab a"}},
                       {"name":"decode","data":{"ids":[1,2,3,1]}},
                       {"name":"nextTokenProbabilities","data":{"history":[1,2]}},
                       {"name":"predictNextToken","data":{"history":[1,2]}},
                       {"name":"generate","data":{"prompt":"ab","maxNewTokens":4}},
                       {"name":"generate","data":{"prompt":[1,2],"maxNewTokens":4}}],
                     "mode":"sync"}"""),
            // E16.4
            new Example(ML + "GPT2Processor",
                    "the GPT-2 architecture in small: 6 words, one layer; not trained", """
                    {"params":{"config":{"vocabularySize":6,"contextLength":8,"embeddingSize":4,"headCount":2,"layerCount":1,
                       "feedForwardSize":8,"seed":42}},
                     "actions":[
                       {"name":"forward","data":{"tokenIds":[1,4,2]}},
                       {"name":"nextTokenProbabilities","data":{"history":[1,4,2]}},
                       {"name":"predictNextToken","data":{"history":[1,4,2]}},
                       {"name":"generate","data":{"prompt":[1,4,2],"maxNewTokens":3}}],
                     "mode":"sync"}"""),
            // E16.5
            new Example(ML + "BERTProcessor",
                    "it reads everything at once; a mask hides a value; the pool gives one number", """
                    {"params":{"encoder":{"layers":[{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}]},
                      "poolScale":1,"poolBias":0},
                     "actions":[
                       {"name":"encode","data":{"input":[1,2,0.5]}},
                       {"name":"encode","data":{"inputs":[[1,2,0.5],[0,1,0]]}},
                       {"name":"encodeMasked","data":{"input":[1,2,0.5],"masked":[false,true,false]}},
                       {"name":"pooledRepresentation","data":{"input":[1,2,0.5]}},
                       {"name":"pooledRepresentation","data":{"inputs":[[1,2,0.5],[0,1,0]]}},
                       {"name":"pooledRepresentation","data":{"input":[1,2,0.5],"masked":[false,true,false]}}],
                     "mode":"sync"}"""),
            // E16.6
            new Example(ML + "T5Processor",
                    "an encoder reads the source and a decoder writes the answer from its beginning", """
                    {"params":{"transformer":{"encoder":{"layers":[{"temperature":1,"feedForwardScale":0.5,
                      "feedForwardBias":0}]},
                       "decoder":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},"outputScale":1,
                         "outputBias":0},
                     "actions":[
                       {"name":"transform","data":{"source":[1,2],"targetPrefix":[0.5,1]}},
                       {"name":"transform","data":{"source":[[1,2],[0,1]],"targetPrefix":[[0.5,1],[1,0]]}}],
                     "mode":"sync"}"""),
            // E16.7
            new Example(LLM + "manager.LLMManager",
                    "a small language model learns which word follows which; the text can also be a file of the folder", """
                    {"params":{},
                     "actions":[
                       {"name":"askLLM","data":{"prompt":"the dog"}},
                       {"name":"setLoader","data":{"loader":{"class":"MiniLLMLoader"}}},
                       {"name":"loadModel","data":{"path":"memory:the cat sat on the mat. the dog sat on the cat."}},
                       {"name":"askLLM","data":{"prompt":"the dog"}},
                       {"name":"unloadModel"}],
                     "mode":"sync"}"""),
            new Example(LLM + "loader.MiniLLMLoader",
                    "the same without the manager, with a length and a temperature", """
                    {"params":{},
                     "actions":[
                       {"name":"loadModel","data":{"source":"memory:the cat sat on the mat. the dog sat on the cat."}},
                       {"name":"infer","data":{"prompt":"the dog","maxTokens":6,"temperature":0.5}},
                       {"name":"infer","data":{"prompt":"the"}},
                       {"name":"unloadModel"},
                       {"name":"close"}],
                     "mode":"sync"}"""),
            new Example(LLM + "model.LLMRequestSimple",
                    "only holds a question for a language model; what it holds is in the state", """
                    {"params":{},
                     "actions":[
                       {"name":"setPrompt","data":{"prompt":"Where does the cat sit?"}},
                       {"name":"setMaxTokens","data":{"maxTokens":6}},
                       {"name":"setTemperature","data":{"temperature":0.5}}],
                     "mode":"sync"}""")
    );

    private TextExamples() {
    }
}
