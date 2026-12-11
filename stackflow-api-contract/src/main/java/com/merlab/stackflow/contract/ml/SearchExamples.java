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

/** The requests of {@link AlgorithmExamples} that recommend, look for the best or learn from rewards (E11). */
final class SearchExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E11.2
            new Example(ML + "EclatProcessor", "what is bought together; the result is in the state", """
                    {"params":{},
                     "actions":[
                       {"name":"fit","data":{"minimumSupport":0.5,
                         "inputTransactions":[["bread","milk"],["bread","butter","milk"],["butter"]]}}],
                     "mode":"sync"}"""),
            // E11.3
            new Example(ML + "UserBasedCollaborativeFilteringProcessor", "what people with the same taste as Ana like", """
                    {"actions":[
                       {"name":"fit","data":{"inputRatings":
                          {"Ana":{"Matrix":5,"Alien":4,"Titanic":1},"Luis":{"Matrix":5,"Alien":5,"Dune":4},
                           "Eva":{"Titanic":5,"Notting Hill":4,"Alien":1}}}},
                       {"name":"recommend","data":{"userId":"Ana","neighborCount":2,"limit":2}}],
                     "mode":"sync"}"""),
            new Example(ML + "ItemBasedCollaborativeFilteringProcessor", "what is similar to the things that Ana likes", """
                    {"actions":[
                       {"name":"fit","data":{"inputRatings":
                          {"Ana":{"Matrix":5,"Alien":4,"Titanic":1},"Luis":{"Matrix":5,"Alien":5,"Dune":4},
                           "Eva":{"Titanic":5,"Notting Hill":4,"Alien":1}}}},
                       {"name":"recommend","data":{"userId":"Ana","similarityNeighborCount":2,"limit":2}}],
                     "mode":"sync"}"""),
            // E11.4
            new Example(ML + "GeneticAlgorithmProcessor",
                    "looks for two numbers; fitness is a formula in RPN: -(x0 - 0.5)² - (x1 + 0.25)²", """
                    {"params":{"populationSize":12,"chromosomeLength":2,"generations":40,"crossoverRate":0.8,"mutationRate":0.2,"seed":42},
                     "actions":[
                       {"name":"optimize","data":{"fitness":
                         "0 x0 0.5 - x0 0.5 - * - x1 0.25 + x1 0.25 + * -"}}],
                     "mode":"sync"}""")
    );

    private SearchExamples() {
    }
}
