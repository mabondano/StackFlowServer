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

/**
 * The requests of {@link AlgorithmExamples} for classic classification (E9). Most of them learn kinds of flowers (0, 1, 2)
 * from the length and the width of their petals.
 */
final class ClassifierExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E9.1
            new Example(ML + "KNearestProcessor2 distance",
                    "another distance (MINKOWSKI with p = 3); train changes the examples it knows", """
                    {"params":{"ds":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[[0],[0],[1],[1]]},"k":1,"metric":"MINKOWSKI","metricParams":[3]},
                     "actions":[
                       {"name":"predict","data":{"query":[4.6,1.3]}},
                       {"name":"train","data":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"query":[5.8,2.2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "KNearestTrainer", "the trainer itself; the actions after train are for the model", """
                    {"actions":[
                       {"name":"train","data":{"model":{"ds":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[[0],[0],[1],[1]]},
                           "k":1,"metric":"EUCLIDEAN"},
                         "data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"query":[5.8,2.2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "KNearestTrainer2", "the same, for the older interface Trainer2", """
                    {"actions":[
                       {"name":"train","data":{"model":{"ds":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[[0],[0],[1],[1]]},
                           "k":1,"metric":"EUCLIDEAN"},
                         "data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"query":[5.8,2.2]}}],
                     "mode":"sync"}"""),
            new Example("com.merlab.signals.experimental.ml.BasicKNearestProcessorAlternative",
                    "an older way to write it", """
                    {"params":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[[0],[0],[1],[1]]},"k":3,"metric":"MANHATTAN"},
                     "actions":[
                       {"name":"predict","data":{"query":[4.6,1.3]}}],
                     "mode":"sync"}"""),
            // E9.2
            new Example(ML + "GaussianNaiveBayesProcessor", "three kinds of flowers by the size of their petals", """
                    {"params":{"varianceFloor":0.001},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[5.8,2.2]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "GaussianNaiveBayesTrainer",
                    "the trainer itself; the actions after train are for the model", """
                    {"actions":[
                       {"name":"train","data":{"model":{"varianceFloor":0.001},
                         "data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[5.8,2.2]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            // E9.3
            new Example(ML + "MultinomialNaiveBayesProcessor",
                    "counts of three words in four messages: 1 is advertising, 0 is not", """
                    {"params":{"alpha":1},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[3,0,1],[2,0,2],[0,3,0],[0,2,1]],"targets":[[1],[1],[0],[0]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[2,0,1]}},
                       {"name":"predict","data":{"features":[0,4,0]}}],
                     "mode":"sync"}"""),
            new Example(ML + "MultinomialNaiveBayesTrainer",
                    "the trainer itself; the actions after train are for the model", """
                    {"actions":[
                       {"name":"train","data":{"model":{"alpha":1},
                         "data":{"inputs":[[3,0,1],[2,0,2],[0,3,0],[0,2,1]],"targets":[[1],[1],[0],[0]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[2,0,1]}},
                       {"name":"predict","data":{"features":[0,4,0]}}],
                     "mode":"sync"}"""),
            // E9.4
            new Example(ML + "DecisionTreeProcessor", "questions one after another", """
                    {"params":{"maxDepth":3,"minSamplesSplit":2,"minImpurityDecrease":0.01},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[5.8,2.2]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "DecisionTreeTrainer", "the trainer itself; the actions after train are for the model", """
                    {"actions":[
                       {"name":"train","data":{"model":{"maxDepth":3,"minSamplesSplit":2,"minImpurityDecrease":0.01},
                         "data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[5.8,2.2]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            // E9.5
            new Example(ML + "ConditionalDecisionTreeProcessor",
                    "it only asks a question that helps enough: minImpurityDecrease", """
                    {"params":{"maxDepth":3,"minSamplesSplit":2,"minImpurityDecrease":0.3},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[5.8,2.2]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "ConditionalDecisionTreeTrainer",
                    "the trainer itself; the actions after train are for the model", """
                    {"actions":[
                       {"name":"train","data":{"model":{"maxDepth":3,"minSamplesSplit":2,"minImpurityDecrease":0.3},
                         "data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[5.8,2.2]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            // E9.6
            new Example(ML + "RandomForestProcessor features",
                    "many trees vote; maxFeatures is how many columns each question may look at", """
                    {"params":{"treeCount":15,"maxDepth":3,"minSamplesSplit":2,"maxFeatures":1,"seed":42},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[5.8,2.2]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "RandomForestTrainer", "the trainer itself; the actions after train are for the model", """
                    {"actions":[
                       {"name":"train","data":{"model":{"treeCount":15,"maxDepth":3,"minSamplesSplit":2,"maxFeatures":1,"seed":42},
                         "data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6,2.5],[5.9,2.1]],
                           "targets":[[0],[0],[1],[1],[2],[2]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[5.8,2.2]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            // E9.7
            new Example(ML + "AdaBoostProcessor", "simple questions that correct each other; only two classes", """
                    {"params":{"rounds":5},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[[0],[0],[1],[1]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[4.6,1.3]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "AdaBoostTrainer", "the trainer itself; the actions after train are for the model", """
                    {"actions":[
                       {"name":"train","data":{"model":{"rounds":5},
                         "data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[[0],[0],[1],[1]]},
                         "epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[4.6,1.3]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            // E9.8
            new Example(ML + "GradientBoostingProcessor",
                    "each round corrects what is still wrong; it gives a number, not a class", """
                    {"params":{"rounds":50,"learningRate":0.1},
                     "actions":[
                       {"name":"fit","data":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[[0],[0],[1],[1]]}}},
                       {"name":"predict","data":{"features":[4.6,1.3]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            // E9.9
            new Example(ML + "LinearSVMProcessor",
                    "a line between two classes; decisionFunction is the side and how far", """
                    {"params":{"epochs":500,"learningRate":0.01,"regularization":0.01},
                     "actions":[
                       {"name":"fit","data":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[[0],[0],[1],[1]]}}},
                       {"name":"predict","data":{"features":[4.6,1.3]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}},
                       {"name":"decisionFunction","data":{"features":[4.6,1.3]}}],
                     "mode":"sync"}"""),
            // E9.10
            new Example(ML + "PolynomialSVMProcessor", "XOR, which no line can separate", """
                    {"params":{"degree":2,"epochs":1000,"learningRate":0.05,"regularization":0.001},
                     "actions":[
                       {"name":"fit","data":{"data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[1],[1],[0]]}}},
                       {"name":"predict","data":{"features":[0,1]}},
                       {"name":"predict","data":{"features":[1,1]}},
                       {"name":"decisionFunction","data":{"features":[0,1]}}],
                     "mode":"sync"}"""),
            new Example(ML + "RBFSVMProcessor distance", "the same flowers; decisionFunction is the side and how far", """
                    {"params":{"epochs":200,"learningRate":0.05,"regularizationC":1,"gamma":0.5},
                     "actions":[
                       {"name":"fit","data":{"data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[[0],[0],[1],[1]]}}},
                       {"name":"predict","data":{"features":[4.6,1.3]}},
                       {"name":"predict","data":{"features":[1.5,0.2]}},
                       {"name":"decisionFunction","data":{"features":[4.6,1.3]}}],
                     "mode":"sync"}"""),
            // E9.11
            new Example(ML + "LearningVectorQuantizationProcessor", "two typical points move to their class", """
                    {"params":{"prototypes":[[2,1],[4,1]],"labels":[0,1],"learningRate":0.1},
                     "actions":[
                       {"name":"train","data":{"inputs":[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],"targets":[0,0,1,1],"epochs":20}},
                       {"name":"predict","data":{"input":[4.6,1.3]}},
                       {"name":"predict","data":{"input":[1.5,0.2]}}],
                     "mode":"sync"}"""),
            // E9.12
            new Example(ML + "BayesianNetworkProcessor",
                    "0 rain, 1 sprinkler, 2 wet grass: how likely was rain if the grass is wet", """
                    {"params":{"nodes":[
                         {"id":0,"parents":[],"trueProbabilities":[0.2]},
                         {"id":1,"parents":[0],"trueProbabilities":[0.4,0.01]},
                         {"id":2,"parents":[0,1],"trueProbabilities":[0,0.9,0.8,0.99]}]},
                     "actions":[
                       {"name":"jointProbability","data":{"assignment":[true,false,true]}},
                       {"name":"posteriorProbability","data":{"queryNode":0,"queryValue":true,"evidence":{"2":true}}}],
                     "mode":"sync"}""")
    );

    private ClassifierExamples() {
    }
}
