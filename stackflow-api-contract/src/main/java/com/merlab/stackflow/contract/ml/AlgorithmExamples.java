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

import java.util.List;
import java.util.stream.Stream;

/**
 * Requests of {@code POST /ml/algorithms/{id}/runs} that work as they are (E4.10), one for each way to use an algorithm,
 * and then the ones of each family. In Swagger UI the name begins with the id: {@code swagger-examples.js} puts it into the path when it is chosen.
 * {@code AlgorithmResourceTest} runs all of them.
 */
public final class AlgorithmExamples {

    public static final String K_MEANS_ID = "com.merlab.signals.ml.KMeansProcessor2";
    public static final String K_MEANS = """
            {"params":{"k":2,"maxIters":100,"seed":42},
             "actions":[{"name":"fit","data":{"inputs":[[1.0,2.0],[1.1,1.9],[8.0,9.0],[8.2,9.1]]}}],
             "mode":"sync"}""";

    public static final String RANDOM_FOREST_ID = "com.merlab.signals.ml.RandomForestProcessor";
    public static final String RANDOM_FOREST = """
            {"params":{"treeCount":5,"maxDepth":3,"minSamplesSplit":2,"seed":42},
             "actions":[
               {"name":"train","data":{"data":{"inputs":[[1,1],[1,2],[8,8],[9,8]],"targets":[[0],[0],[1],[1]]},
                 "epochs":1,"learningRate":0.1}},
               {"name":"predict","data":{"features":[8.5,8]}}],
             "mode":"sync"}""";

    public static final String K_NEAREST_ID = "com.merlab.signals.ml.KNearestProcessor2";
    public static final String K_NEAREST = """
            {"params":{"ds":{"inputs":[[1,1],[1,2],[8,8],[9,8]],"targets":[[0],[0],[1],[1]]},"k":3,"metric":"EUCLIDEAN"},
             "actions":[{"name":"predict","data":{"query":[7,7]}}],
             "mode":"sync"}""";

    public static final String RBF_SVM_ID = "com.merlab.signals.ml.RBFSVMProcessor";
    public static final String RBF_SVM = """
            {"params":{"epochs":200,"learningRate":0.05,"regularizationC":1.0,"gamma":1.0},
             "actions":[
               {"name":"fit","data":{"data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[1],[1],[0]]}}},
               {"name":"predict","data":{"features":[0,1]}}],
             "mode":"sync"}""";

    public static final String MLP_ID = "com.merlab.signals.nn.processor.MultiLayerPerceptronProcessor";
    public static final String MLP = """
            {"params":{"layers":[
               {"weights":[[0.5,-0.4],[0.3,0.8],[-0.6,0.5]],"biases":[0.1,-0.1,0.2],"activation":"TANH"},
               {"weights":[[0.7,0.2,-0.3]],"biases":[0.0],"activation":"SIGMOID"}]},
             "actions":[
               {"name":"train","data":{"data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[1],[1],[0]]},
                 "epochs":5000,"learningRate":0.5},"errorEvery":500},
               {"name":"predict","data":{"features":[0,1]}},
               {"name":"predict","data":{"features":[1,1]}}],
             "mode":"sync"}""";

    public static final String LSTM_ID = "com.merlab.signals.nn.processor.LSTMProcessor";
    public static final String LSTM = """
            {"params":{"hiddenSize":4,"seed":42},
             "actions":[
               {"name":"train","data":{"data":{"inputs":[[0.1,0.2,0.3],[0.2,0.3,0.4]],
                 "targets":[[0.2,0.3,0.4],[0.3,0.4,0.5]]},"epochs":500,"learningRate":0.1},"errorEvery":50},
               {"name":"predict","data":{"sequence":[0.1,0.2,0.3]}}],
             "mode":"sync"}""";

    public static final String GRAPH_ID = "com.merlab.signals.ml.GraphSAGENetworkProcessor";
    public static final String GRAPH = """
            {"params":{"layers":[{"projection":[[0.5,0.1,0.2,0.3]],"bias":[0.0],"activation":"IDENTITY"}]},
             "actions":[{"name":"train","trainerParams":{"epochs":50,"learningRate":0.05},
               "data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                   "edges":[{"source":0,"target":1},{"source":1,"target":2}]},
                 "targets":[[0.2],[0.4],[0.6]]}}],
             "mode":"sync"}""";

    public static final String BIG_GAN_ID = "com.merlab.signals.ml.BigGANProcessor";
    public static final String BIG_GAN = """
            {"create":"randomModel",
             "params":{"noiseSize":2,"classCount":2,"embeddingSize":2,"outputSize":3,"truncation":0.8,"seed":1,"scale":0.5},
             "actions":[{"name":"sample","data":{"seed":3,"classIndex":1}}],
             "mode":"sync"}""";

    public static final String MINI_GPT_ID = "com.merlab.signals.ml.MiniGPTProcessor";
    public static final String MINI_GPT = """
            {"params":{"vocabulary":{"tokens":["a","b","c"]},"embeddingSize":4,"seed":1},
             "actions":[{"name":"generate","data":{"prompt":"ab","maxNewTokens":3}}],
             "mode":"sync"}""";

    public static final String NEURAL_ODE_ID = "com.merlab.signals.ml.NeuralODEProcessor";
    public static final String NEURAL_ODE = """
            {"params":{"dimension":1,"stepSize":0.1,"steps":5,
               "dynamics":{"class":"NeuralODEProcessor.neuralDynamics","weights":[[-0.5]],"bias":[0.0],"activation":"tanh"}},
             "actions":[{"name":"integrate","data":{"initialState":[1.0]}}],
             "mode":"sync"}""";

    public static final String APRIORI_ID = "com.merlab.signals.ml.AprioriProcessor";
    public static final String APRIORI = """
            {"actions":[{"name":"fit","data":{
               "inputTransactions":[["bread","milk"],["bread","coffee"],["bread","milk","coffee"]],
               "minimumSupport":0.5,"minimumConfidence":0.6}}],
             "mode":"sync"}""";

    public static final String MOVING_AVERAGE_ID = "com.merlab.signals.core.StatisticalProcessor";
    public static final String MOVING_AVERAGE = """
            {"actions":[{"name":"movingAverage","data":{"input":[1,2,3,4,5],"window":3}}],
             "mode":"sync"}""";

    /**
     * One example.
     *
     * @param name    the id for the path; with a word after a space, if there are several for one algorithm
     * @param summary what it does, in a few words
     */
    public record Example(String name, String summary, String body) {

        public String id() {
            return name.split(" ")[0];
        }
    }

    /** One for each way to use an algorithm. */
    private static final List<Example> WAYS = List.of(
            new Example(K_MEANS_ID, "groups points by itself", K_MEANS),
            new Example(RANDOM_FOREST_ID, "learns two classes and predicts", RANDOM_FOREST),
            new Example(K_NEAREST_ID, "the class of the nearest points", K_NEAREST),
            new Example(RBF_SVM_ID, "a support vector machine", RBF_SVM),
            new Example(MLP_ID, "a network learns XOR, with its error curve", MLP),
            new Example(LSTM_ID, "continues a sequence, with its error curve", LSTM),
            new Example(GRAPH_ID, "a graph, and a trainer with its own values", GRAPH),
            new Example(BIG_GAN_ID, "created at random, generates a sample", BIG_GAN),
            new Example(MINI_GPT_ID, "continues a text (not trained)", MINI_GPT),
            new Example(NEURAL_ODE_ID, "a class inside another one", NEURAL_ODE),
            new Example(APRIORI_ID, "what is bought together", APRIORI),
            new Example(MOVING_AVERAGE_ID, "only a function, the moving average", MOVING_AVERAGE));

    /** All of them, in the order of Swagger UI; each family has its own class. */
    public static final List<Example> ALL = Stream.of(WAYS, SignalExamples.ALL, DataExamples.ALL, NetworkExamples.ALL,
            ClassifierExamples.ALL, GroupExamples.ALL, SearchExamples.ALL,
            SeriesExamples.ALL, RecurrentExamples.ALL, StateSpaceExamples.ALL, MemoryExamples.ALL,
            TextExamples.ALL,
            AttentionExamples.ALL,
            ImageExamples.ALL,
            VisionExamples.ALL,
            AutoencoderExamples.ALL,
            GanExamples.ALL,
            DiffusionExamples.ALL,
            GraphExamples.ALL,
            GraphNetworkExamples.ALL,
            GeometryExamples.ALL,
            PhysicsExamples.ALL,
            SpikingExamples.ALL,
            CompareExamples.ALL,
            MultimodalExamples.ALL,
            WorldExamples.ALL,
            FrontierExamples.ALL).flatMap(List::stream).toList();

    private AlgorithmExamples() {
    }
}
