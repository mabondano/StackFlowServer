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
                     "mode":"sync"}""")
    );

    private TextExamples() {
    }
}
