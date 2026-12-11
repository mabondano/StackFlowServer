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
                     "mode":"sync"}"""),
            // E11.5
            new Example(ML + "SimulatedAnnealingProcessor",
                    "starts at 0, 0 and walks towards 1, 1; both functions are formulas in RPN", """
                    {"params":{"iterations":20,"initialTemperature":1,"minimumTemperature":0.01,"coolingRate":0.85,"seed":7},
                     "actions":[
                       {"name":"optimize","data":{"initialState":[0,0],
                         "objective":"0 x0 1 - x0 1 - * - x1 1 - x1 1 - * -",
                         "neighborFunction":"x 0.1 +"}}],
                     "mode":"sync"}"""),
            // E11.6
            new Example(ML + "TabularQLearningProcessor",
                    "a corridor of 4 places; 0 is left, 1 is right, the reward is at the end", """
                    {"params":{"stateCount":4,"actionCount":2,"learningRate":0.5,"discountFactor":0.9,"explorationRate":0.2,
                       "episodes":200,"maxSteps":20,"seed":42},
                     "actions":[
                       {"name":"fit","data":{"nextStates":[[0,1],[0,2],[1,3],[3,3]],"rewards":[[0,0],[0,0],[0,1],[0,0]],
                         "terminalStates":[false,false,false,true]}},
                       {"name":"bestAction","data":{"state":0}},
                       {"name":"qValue","data":{"state":2,"action":1}},
                       {"name":"fitFrom","data":{"startState":0,"nextStates":[[0,1],[0,2],[1,3],[3,3]],"rewards":[[0,0],[0,0],[0,1],[0,0]],
                         "terminalStates":[false,false,false,true]}},
                       {"name":"qValue","data":{"state":0,"action":1}}],
                     "mode":"sync"}"""),
            // E11.7
            new Example(ML + "DQNProcessor",
                    "a network learns from what it remembers: in place 0 the action 1 is good, in place 1 the action 0", """
                    {"params":{"initialNetwork":{"layers":[{"weights":[[0.1,0],[0,0.1]],"biases":[0,0],"activation":"IDENTITY"}]},
                       "replayCapacity":10,"batchSize":2,"learningRate":0.1,"discountFactor":0.9,"explorationRate":0.1,
                       "targetSyncInterval":2,"seed":42},
                     "actions":[
                       {"name":"remember","data":{"state":[1,0],"action":1,"reward":1,"nextState":[1,0],"terminal":true}},
                       {"name":"remember","data":{"state":[0,1],"action":0,"reward":1,"nextState":[0,1],"terminal":true}},
                       {"name":"trainStep"},
                       {"name":"trainStep"},
                       {"name":"trainStep"},
                       {"name":"selectAction","data":{"state":[1,0]}},
                       {"name":"bestAction","data":{"state":[1,0]}},
                       {"name":"qValues","data":{"state":[1,0]}}],
                     "mode":"sync"}""")
    );

    private SearchExamples() {
    }
}
