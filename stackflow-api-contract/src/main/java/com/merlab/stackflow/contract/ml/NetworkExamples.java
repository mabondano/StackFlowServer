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

/** The requests of {@link AlgorithmExamples} for basic neural networks (E8). */
final class NetworkExamples {

    private static final String NN = "com.merlab.signals.nn.";
    private static final String PROCESSOR = NN + "processor.";
    private static final String TRAINER = NN + "trainer.";

    /** Earlier versions of these classes, which MerLabCore keeps. */
    private static final String OLDER = "com.merlab.signals.experimental.nn.";

    static final List<Example> ALL = List.of(
            // E8.1
            new Example(PROCESSOR + "ActivationFunctions", "one function by its name: SIGMOID, RELU, TANH ...", """
                    {"create":"SIGMOID",
                     "actions":[
                       {"name":"apply","data":{"x":0.5}},
                       {"name":"derivative","data":{"x":0.5}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "ELUActivation", "below 0 it bends towards -alpha", """
                    {"params":{"alpha":0.3},
                     "actions":[{"name":"apply","data":{"x":-2}},{"name":"derivative","data":{"x":-2}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "LeakyReLUActivation", "below 0 it keeps alpha of the value", """
                    {"params":{"alpha":0.3},
                     "actions":[{"name":"apply","data":{"x":-2}},{"name":"derivative","data":{"x":-2}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "PReLUActivation", "below 0 it keeps alpha of the value", """
                    {"params":{"alpha":0.3},
                     "actions":[{"name":"apply","data":{"x":-2}},{"name":"derivative","data":{"x":-2}}],
                     "mode":"sync"}"""),
            // E8.2
            new Example(PROCESSOR + "VectorActivationFunctions", "a list of numbers becomes probabilities", """
                    {"create":"SOFTMAX",
                     "actions":[
                       {"name":"apply","data":{"values":[1,2,3]}}],
                     "mode":"sync"}"""),
            new Example(NN + "distance.DistanceMetrics", "how far two points are, with every measure", """
                    {"actions":[
                       {"name":"euclidean","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"manhattan","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"chebyshev","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"cosine","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"hamming","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"canberra","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"brayCurtis","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"jaccard","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"sorensenDice","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"pearson","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"minkowski","data":{"a":[1,0,2],"b":[0.5,1,2],"p":3}},
                       {"name":"mahalanobis","data":{"a":[1,0,2],"b":[0.5,1,2],"invCov":[[1,0,0],[0,2,0],[0,0,0.5]]}},
                       {"name":"computeDistance","data":{"metric":"MINKOWSKI","a":[1,0,2],"b":[0.5,1,2],"params":[3]}},
                       {"name":"computeDistance","data":{"metric":"EUCLIDEAN","sa":[1,0,2],"sb":[0.5,1,2],"params":[]}}],
                     "mode":"sync"}"""),
            // E8.3
            new Example(PROCESSOR + "Layer", "one layer: 2 inputs, 3 neurons", """
                    {"params":{"weights":[[0.5,-0.4],[0.3,0.8],[-0.6,0.5]],"biases":[0.1,-0.1,0.2],"activation":"TANH"},
                     "actions":[
                       {"name":"forward","data":{"inputs":[1,2]}},
                       {"name":"forward2","data":{"inputs":[1,2]}},
                       {"name":"computeZ","data":{"inputs":[1,2]}},
                       {"name":"applyActivation","data":{"z":[0.5,-1,2]}},
                       {"name":"activationDerivative","data":{"z":[0.5,-1,2]}},
                       {"name":"updateParameters","data":{"weights":[[1,0],[0,1],[1,1]],"biases":[0,0,0.5]}},
                       {"name":"forward","data":{"inputs":[1,2]}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "BatchNormLayer", "a group of rows gets mean 0 and deviation 1; then it works with what it has seen", """
                    {"params":{"size":2},
                     "actions":[
                       {"name":"forwardBatch","data":{"batch":[[1,200],[2,300],[3,700]]}},
                       {"name":"backwardBatch","data":{"outputGradients":[[0.1,0.2],[0.3,-0.1],[-0.2,0.4]]}},
                       {"name":"updateAffineParameters","data":{"gamma":[2,1],"beta":[0,0.5]}},
                       {"name":"setMode","data":{"mode":"INFERENCE"}},
                       {"name":"forward","data":{"input":[2,300]}},
                       {"name":"resetRunningStatistics"},
                       {"name":"forward","data":{"input":[2,300]}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "DropoutLayer", "while training it switches neurons off at random; afterwards it changes nothing", """
                    {"params":{"keepProbability":0.5,"seed":42,"size":4},
                     "actions":[
                       {"name":"forwardBatch","data":{"batch":[[1,2,3,4],[5,6,7,8]]}},
                       {"name":"backwardBatch","data":{"outputGradients":[[1,1,1,1],[1,1,1,1]]}},
                       {"name":"forward","data":{"x":[1,2,3,4]}},
                       {"name":"setMode","data":{"m":"INFERENCE"}},
                       {"name":"forward","data":{"x":[1,2,3,4]}}],
                     "mode":"sync"}"""),
            // E8.4
            new Example(PROCESSOR + "DefaultNeuralNetworkProcessor", "the simplest network: each value x scale + bias", """
                    {"params":{"scale":2,"bias":1,"activation":"RELU"},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2,3]}},
                       {"name":"predict2","data":{"features":[1,2,3]}}],
                     "mode":"sync"}"""),
            new Example(NN + "manager.NeuralNetworkManager", "a network works on the last signal of a stack and stores the result", """
                    {"params":{"signalStack":[[1,2,3]],
                       "nnProcessor":{"class":"DefaultNeuralNetworkProcessor","scale":2,"bias":1,"activation":"IDENTITY"}},
                     "actions":[
                       {"name":"runInference"},
                       {"name":"saveResult"}],
                     "mode":"sync"}"""),
            // E8.5
            new Example(PROCESSOR + "ConfigPerceptronProcessor", "a neuron learns AND; errorEvery gives its error curve", """
                    {"params":{"weights":[0,0],"bias":0,"activation":"BINARY_STEP"},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":20,"learningRate":0.5},
                         "errorEvery":2},
                       {"name":"predict","data":{"features":[1,1]}},
                       {"name":"predict","data":{"features":[0,1]}},
                       {"name":"setActivation","data":{"activation":"TANH"}},
                       {"name":"updateParameters","data":{"weights":[1,2],"bias":0.5}},
                       {"name":"predict","data":{"features":[1,1]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "PerceptronTrainer", "the trainer itself; epochErrors is the part of wrong rows after each epoch", """
                    {"actions":[
                       {"name":"trainWithErrors","data":{"initial":{"weights":[0,0],"bias":0,"activation":"BINARY_STEP"},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":20,"learningRate":0.5}}],
                     "mode":"sync"}"""),
            // E8.6
            new Example(PROCESSOR + "LinearProcessor", "2 x first - second + 0.5", """
                    {"params":{"weights":[2,-1],"bias":0.5},
                     "actions":[
                       {"name":"predict","data":{"features":[3,4]}}],
                     "mode":"sync"}"""),
            new Example(NN + "model.RegressionModel", "it finds the line 2x + 1 in four points", """
                    {"params":{"weights":[0],"bias":0},
                     "actions":[
                       {"name":"train","data":{"dataSet":{"inputs":[[1],[2],[3],[4]],"targets":[[3],[5],[7],[9]]},"epochs":1,"learningRate":0.1}},
                       {"name":"predict","data":{"features":[10]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "LinearRegressionTrainer", "the same, and the model stays in a file of the server", """
                    {"actions":[
                       {"name":"train","data":{"dataSet":{"inputs":[[1],[2],[3],[4]],"targets":[[3],[5],[7],[9]]},"modelOutputPath":"examples/line.txt"}},
                       {"name":"train","data":{"inputs":[[1],[2],[3],[4]],"targets":[[3],[5],[7],[9]],"modelOutputPath":"examples/line.txt"}},
                       {"name":"train","data":{"initial":{"weights":[0],"bias":0},"dataSet":{"inputs":[[1],[2],[3],[4]],"targets":[[3],[5],[7],[9]]},"epochs":1,"learningRate":0.1}}],
                     "mode":"sync"}"""),
            // E8.7
            new Example(PROCESSOR + "LogisticRegressionProcessor", "learns AND as a probability; errorEvery gives its error curve", """
                    {"params":{"weights":[0,0],"bias":0},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":2000,"learningRate":0.5},
                         "errorEvery":200},
                       {"name":"predict","data":{"features":[1,1]}},
                       {"name":"predict","data":{"features":[0,1]}},
                       {"name":"setBias","data":{"bias":0.5}},
                       {"name":"updateWeights","data":{"weights":[1,2]}},
                       {"name":"predict","data":{"features":[1,1]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "BackpropLogisticTrainer", "the trainer itself; epochErrors is the error after each epoch", """
                    {"actions":[
                       {"name":"trainWithErrors","data":{"initial":{"weights":[0,0],"bias":0},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":20,"learningRate":0.5}},
                       {"name":"train","data":{"initial":{"weights":[0,0],"bias":0},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":20,"learningRate":0.5}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "BackpropLogisticTrainer2", "the same numbers, for the older interface Trainer2", """
                    {"actions":[
                       {"name":"trainWithErrors","data":{"initial":{"weights":[0,0],"bias":0},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":20,"learningRate":0.5}},
                       {"name":"train","data":{"initial":{"weights":[0,0],"bias":0},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":20,"learningRate":0.5}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "LegacyLogisticTrainerAdapter", "the same numbers, under its older name", """
                    {"actions":[
                       {"name":"trainWithErrors","data":{"initial":{"weights":[0,0],"bias":0},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":20,"learningRate":0.5}},
                       {"name":"train","data":{"initial":{"weights":[0,0],"bias":0},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":20,"learningRate":0.5}}],
                     "mode":"sync"}"""),
            // E8.8
            new Example(PROCESSOR + "LayerLogisticRegressionProcessor",
                    "a logistic regression made of one layer; it learns AND", """
                    {"params":{"layer":{"weights":[[0,0]],"biases":[0],"activation":"SIGMOID"}},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":2000,"learningRate":0.5},
                         "errorEvery":200},
                       {"name":"predict","data":{"features":[1,1]}},
                       {"name":"predict","data":{"features":[0,1]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "LayerBackpropLogisticTrainer",
                    "the trainer itself; epochErrors is the error after each epoch", """
                    {"actions":[
                       {"name":"trainWithErrors","data":{"initial":{"layer":{"weights":[[0,0]],"biases":[0],"activation":"SIGMOID"}},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[0],[0],[1]]},"epochs":20,"learningRate":0.5}},
                       {"name":"finalError"}],
                     "mode":"sync"}"""),
            // E8.9
            new Example(PROCESSOR + "MultiLayerPerceptronProcessor modes",
                    "a smaller network learns XOR; TRAIN and INFERENCE matter for Dropout and BatchNorm", """
                    {"params":{"layers":
                         [{"weights":[[0.5,-0.4],[0.3,0.8]],"biases":[0.1,-0.1],"activation":"TANH"},
                          {"weights":[[0.6,-0.7]],"biases":[0.2],"activation":"SIGMOID"}]},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[1],[1],[0]]},"epochs":5000,"learningRate":0.5},
                         "errorEvery":500},
                       {"name":"setMode","data":{"m":"INFERENCE"}},
                       {"name":"predict","data":{"features":[0,1]}},
                       {"name":"predict","data":{"features":[1,1]}},
                       {"name":"setMode2","data":{"m":"TRAIN"}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "BackpropMLPTrainer", "the trainer itself; epochErrors is the error after each epoch", """
                    {"actions":[
                       {"name":"trainWithErrors","data":{"initialProcessor":{"layers":
                         [{"weights":[[0.5,-0.4],[0.3,0.8]],"biases":[0.1,-0.1],"activation":"TANH"},
                          {"weights":[[0.6,-0.7]],"biases":[0.2],"activation":"SIGMOID"}]},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[1],[1],[0]]},"epochs":20,"learningRate":0.5}},
                       {"name":"finalError"}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "LegacyMLPTrainerAdapter", "the same numbers, for the older interfaces", """
                    {"actions":[
                       {"name":"trainWithErrors","data":{"initialProcessor":{"layers":
                         [{"weights":[[0.5,-0.4],[0.3,0.8]],"biases":[0.1,-0.1],"activation":"TANH"},
                          {"weights":[[0.6,-0.7]],"biases":[0.2],"activation":"SIGMOID"}]},
                         "data":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[1],[1],[0]]},"epochs":20,"learningRate":0.5}},
                       {"name":"finalError"}],
                     "mode":"sync"}"""),
            // E8.12
            new Example("com.merlab.signals.reporter." + "ModelReporter",
                    "a report as text: size, parameters and how good it is", """
                    {"actions":[{"name":"report","data":{"info":{"modelName":"XOR",
                         "layers":[{"inputs":2,"outputs":2,"activation":"TANH"},{"inputs":2,"outputs":1,"activation":"SIGMOID"}],
                         "epochs":5000,"learningRate":0.5,"mse":0.0009,"accuracy":1,"r2":0.996,"maxIterations":5000,
                         "centroids":[[0,1],[1,0]]}}}],
                     "mode":"sync"}"""),
            // E8.13
            new Example(OLDER + "processor.BasicIdentityActivationAlternative", "an older way to write IDENTITY", """
                    {"actions":[
                       {"name":"apply","data":{"x":0.5}},
                       {"name":"derivative","data":{"x":0.5}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "processor.BasicReLUActivationAlternative", "an older way to write RELU", """
                    {"actions":[
                       {"name":"apply","data":{"x":0.5}},
                       {"name":"derivative","data":{"x":0.5}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "processor.BasicSigmoidActivationAlternative", "an older way to write SIGMOID", """
                    {"actions":[
                       {"name":"apply","data":{"x":0.5}},
                       {"name":"derivative","data":{"x":0.5}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "processor.BasicTanhActivationAlternative", "an older way to write TANH", """
                    {"actions":[
                       {"name":"apply","data":{"x":0.5}},
                       {"name":"derivative","data":{"x":0.5}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "processor.BasicLayerLogisticRegressionAlternative",
                    "an older way to write a logistic regression of one layer", """
                    {"params":{"layer":{"weights":[[1,-2]],"biases":[0.5],"activation":"SIGMOID"}},
                     "actions":[{"name":"predict","data":{"features":[3,1]}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "processor.BasicLinearProcessorAlternative",
                    "an older way to write first - 2 x second + 0.5", """
                    {"params":{"weights":[1,-2],"bias":0.5},
                     "actions":[{"name":"predict","data":{"features":[3,1]}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "processor.BasicPerceptronProcessorAlternative", "the same with a sigmoid at the end", """
                    {"params":{"weights":[1,-2],"bias":0.5},
                     "actions":[{"name":"predict","data":{"features":[3,1]}}],
                     "mode":"sync"}"""),
            // E8.14
            new Example(OLDER + "trainer.simple.SimpleLinearRegressionTrainer",
                    "it finds the line 2x + 1 and gives a LinearProcessor", """
                    {"actions":[
                       {"name":"train","data":{"inputs":[[1],[2],[3],[4]],"targets":[[3],[5],[7],[9]],
                         "modelOutputPath":"examples/line.txt"}},
                       {"name":"predict","data":{"features":[10]}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "trainer.simple.SimpleLinearRegressionTrainer2",
                    "the same line, with a sigmoid at the end", """
                    {"actions":[
                       {"name":"train","data":{"inputs":[[1],[2],[3],[4]],"targets":[[3],[5],[7],[9]],
                         "modelOutputPath":"examples/line.txt"}},
                       {"name":"predict","data":{"features":[10]}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "trainer.simple.SimpleLinearRegressionTrainer3", "the same line, as a perceptron", """
                    {"actions":[
                       {"name":"train","data":{"inputs":[[1],[2],[3],[4]],"targets":[[3],[5],[7],[9]],
                         "modelOutputPath":"examples/line.txt"}},
                       {"name":"predict","data":{"features":[10]}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "trainer.simple.SimpleLinearRegressionTrainer4", "the same line, only its numbers", """
                    {"actions":[
                       {"name":"train","data":{"inputs":[[1],[2],[3],[4]],"targets":[[3],[5],[7],[9]],
                         "modelOutputPath":"examples/line.txt"}}],
                     "mode":"sync"}"""),
            new Example(OLDER + "model.LinearRegressionModel", "it only keeps the numbers of a line", """
                    {"params":{"weights":[2],"bias":1},"actions":[],"mode":"sync"}"""),
            new Example(OLDER + "model.SimpleRegressionModel", "it only keeps the numbers of a line", """
                    {"params":{"weights":[2],"bias":1},"actions":[],"mode":"sync"}""")
    );

    private NetworkExamples() {
    }
}
