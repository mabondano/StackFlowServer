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
package com.merlab.stackflow.adapter.merlabcore.algorithm;

import static com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmEngineTest.action;
import static com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmEngineTest.json;
import static com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmEngineTest.run;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.signals.core.Signal;
import com.merlab.signals.data.DataSet;
import com.merlab.signals.llm.loader.MiniLLMLoader;
import com.merlab.signals.ml.AprioriProcessor;
import com.merlab.signals.ml.Arima110Processor;
import com.merlab.signals.ml.BoltzmannMachineProcessor;
import com.merlab.signals.ml.EclatProcessor;
import com.merlab.signals.ml.GraphDataSet;
import com.merlab.signals.ml.HierarchicalClusteringProcessor;
import com.merlab.signals.ml.ProphetStyleProcessor;
import com.merlab.signals.ml.SOMProcessor2;
import com.merlab.signals.ml.Word2VecProcessor;
import com.merlab.signals.nn.distance.DistanceMetrics;
import com.merlab.signals.nn.processor.ActivationFunctions;
import com.merlab.signals.nn.processor.DifferentiableComputerProcessor;
import com.merlab.signals.nn.processor.S4Processor;
import com.merlab.stackflow.adapter.merlabcore.MerLabCoreAdapter;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmRun.Action;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.AlgorithmShape.Call;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.stack.StackElement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Every kind of data that the algorithms of MerLabCore take (E4.8, DISENO_ALGORITMOS §4). */
class AlgorithmDataTest {

    private static final String ML = "com.merlab.signals.ml.";
    private static final Supplier<AlgorithmDatabase> NO_DATABASE = () -> new AlgorithmDatabase("", "", "", false);
    private static final String GENERATOR = "com.merlab.signals.core.SignalGenerator";
    private static final String LLM = "com.merlab.signals.llm.";
    private static final String PROCESSOR = "com.merlab.signals.nn.processor.";

    private static Object first(AlgorithmOutcome outcome) {
        return outcome.results().get(0).value();
    }

    @Test
    void enumsAndADistance() {
        String data = "{'ds':{'inputs':[[1,1],[8,8]],'targets':[[0],[1]]},'k':1,'metric':'%s'}";
        assertEquals(List.of(1.0), first(run(ML + "KNearestProcessor2", null, data.formatted("EUCLIDEAN"),
                action("predict", "{'query':[7,7]}")))); // metricParams may be missing: it is a Java "..."
        assertEquals(List.of(1.0), first(run(ML + "KNearestProcessor2", null,
                data.formatted("minkowski").replaceFirst("}$", ",'metricParams':[3]}"),
                action("predict", "{'query':[7,7]}"))));
    }

    @Test
    void textsAndSets() {
        AlgorithmOutcome outcome = run(ML + "AprioriProcessor", null, "{}", action("fit", "{'inputTransactions':"
                + "[['pan','leche'],['pan','cafe'],['pan','leche','cafe']],'minimumSupport':0.5,'minimumConfidence':0.6}"));
        Map<?, ?> itemset = (Map<?, ?>) ((List<?>) outcome.state().get("frequentItemsets")).get(0);
        assertTrue(itemset.values().stream().anyMatch(List.class::isInstance), itemset.toString());
        assertEquals("abbbb", first(run(ML + "MiniGPTProcessor", null,
                "{'vocabulary':{'tokens':['a','b','c']},'embeddingSize':4,'seed':1}",
                action("generate", "{'prompt':'ab','maxNewTokens':3}"))));
    }

    @Test
    void aMap() {
        Object recommendations = run(ML + "ItemBasedCollaborativeFilteringProcessor", null, "{}",
                action("fit", "{'inputRatings':{'ana':{'a':5,'b':4},'eva':{'a':5,'b':4,'c':5},'leo':{'a':4,'c':4}}}"),
                action("recommend", "{'userId':'ana','similarityNeighborCount':2,'limit':1}")).results().get(1).value();
        assertTrue(recommendations.toString().contains("c"), recommendations.toString());
    }

    /** A graph, layers with an enum, and the trainer with its own values. */
    @Test
    void aGraph() {
        Action train = new Action("train", json("{'graph':{'nodeCount':3,'nodeFeatures':[[1,0],[0,1],[1,1]],"
                + "'edges':[{'source':0,'target':1},{'source':1,'target':2}]},'targets':[[0.2],[0.4],[0.6]]}"), null,
                json("{'epochs':50,'learningRate':0.05}"), null);
        AlgorithmOutcome outcome = run(ML + "GraphSAGENetworkProcessor", null,
                "{'layers':[{'projection':[[0.5,0.1,0.2,0.3]],'bias':[0.0],'activation':'IDENTITY'}]}", train);
        Map<?, ?> result = (Map<?, ?>) first(outcome);
        assertEquals(0.002040163072443627, (double) result.get("loss"), 1e-12);
        assertFalse(result.containsKey("model"), "the trained network is in the state");
        assertEquals(1, outcome.state().get("depth"));
        assertTrue(new MerLabCoreAdapter().describeAlgorithm(ML + "GraphSAGENetworkProcessor").actions().stream()
                .anyMatch(call -> call.name().equals("train") && call.trainerInputs().size() == 2), "epochs, learningRate");
    }

    /** A function from a static method, and the name of a function. */
    @Test
    void functions() {
        AlgorithmOutcome outcome = run(ML + "NeuralODEProcessor", null, "{'dimension':1,'stepSize':0.1,'steps':5,"
                + "'dynamics':{'class':'NeuralODEProcessor.neuralDynamics','weights':[[-0.5]],'bias':[0.0],"
                + "'activation':'tanh'}}", action("integrate", "{'initialState':[1.0]}"));
        List<?> path = (List<?>) first(outcome);
        assertEquals(6, path.size());
        assertEquals(0.953788284273999, (double) ((List<?>) path.get(1)).get(0), 1e-12);
    }

    @Test
    void aClassOfAnInterface() {
        AlgorithmOutcome outcome = run(PROCESSOR + "ConfigPerceptronProcessor", null,
                "{'weights':[1,1],'bias':0,'activation':{'class':'LeakyReLUActivation','alpha':0.5}}",
                action("predict", "{'features':[-1,-1]}"));
        assertEquals(List.of(-1.0), first(outcome));
        assertEquals("needs \"class\" with one of ", problem(PROCESSOR + "ConfigPerceptronProcessor",
                "{'weights':[1],'bias':0,'activation':{}}").substring(0, 26));
        assertEquals("must be one of [SIGMOID, ", problem(PROCESSOR + "ConfigPerceptronProcessor",
                "{'weights':[1],'bias':0,'activation':'curve'}").substring(0, 25));
        assertEquals("there is no class Curve in MerLabCore", problem(PROCESSOR + "ConfigPerceptronProcessor",
                "{'weights':[1],'bias':0,'activation':{'class':'Curve'}}"));
    }

    private static String problem(String algorithm, String params) {
        return assertThrows(ValidationFailedException.class, () -> run(algorithm, null, params)).details().get(0)
                .message();
    }

    /** The steps, and what is on the stack at the end. */
    @Test
    void aStackOfSignals() {
        String manager = "com.merlab.signals.core.SignalManager";
        String params = "{'provider':{'class':'%s'},'signalStack':[[1,2,4],[1,1,1]],'doStats':false,'doFeatures':false,"
                + "'doNN':false}";
        AlgorithmOutcome outcome = run(manager, null, params.formatted("SignalGenerator"), action("saveLastSignal", null),
                action("sumLastTwoSignals", null), action("addSignal", "{'signal':[0,5,10]}"),
                action("normalizeLastSignal", null), action("saveLastSignal", null));
        assertEquals(List.of(List.of(2.0, 3.0, 5.0), List.of(0.0, 0.5, 1.0)), outcome.state().get("signalStack"));
        assertEquals(List.of(0.0, 0.5, 1.0), outcome.state().get("lastSignal"));
        assertEquals(List.of(StackElement.signal(List.of(1.0, 1.0, 1.0)), StackElement.signal(List.of(0.0, 0.5, 1.0))),
                outcome.toSave());
        assertEquals("actions[0]: Se requieren al menos 2 señales en el stack para sumar", assertThrows(
                UnprocessableResultException.class, () -> run(manager, null, params.formatted("SignalGenerator")
                        .replace(",[1,1,1]", ""), action("sumLastTwoSignals", null))).getMessage());

        assertFalse(new MerLabCoreAdapter().describeAlgorithm(manager).create().toString().contains("database"));
        assertEquals("needs [], got [url, user, password]", assertThrows(
                ValidationFailedException.class, () -> run(manager, null, params.formatted(
                        "SignalDatabaseLoader','url':'jdbc:x','user':'x','password':'x"))).details().get(0).message());
    }

    /** No request says which database, and no name of a table or a column can carry SQL (E7.8). */
    @Test
    void theDatabaseBelongsToTheServer(@TempDir Path folder) {
        String tables = "com.merlab.signals.persistence.DatabaseManager";
        String loader = "com.merlab.signals.data.DataSetDatabaseLoader";
        String simple = "com.merlab.signals.experimental.data.SimpleDataSetDatabaseLoader";
        for (String id : List.of(tables, loader, simple, "com.merlab.signals.persistence.SignalDatabaseLoader",
                "com.merlab.signals.persistence.SignalPersistenceFacade", "com.merlab.signals.data.DataSetIO")) {
            String shape = new MerLabCoreAdapter().describeAlgorithm(id).toString();
            assertFalse(shape.matches("(?i).*(password|url|databaseManager).*"), shape);
        }
        for (String wrong : List.of("users", "ml_x; DROP TABLE users", "ml_x, users", "stackflowdb.users", "ml_`", "")) {
            assertThrows(ValidationFailedException.class,
                    () -> run(tables, null, null, Action.of("loadDataSet", Map.of("tableName", wrong))), wrong);
            assertThrows(ValidationFailedException.class, () -> run(loader, null,
                    "{'table':'" + wrong + "','inputCols':['x'],'targetCols':['y']}"), wrong);
        }
        for (String wrong : List.of("x FROM users -- ", "(SELECT 1)", "a b", "")) {
            assertThrows(ValidationFailedException.class, () -> run(loader, null,
                    "{'table':'ml_x','inputCols':['x'],'targetCols':['" + wrong + "']}"), wrong);
            assertThrows(ValidationFailedException.class, () -> run(simple, null, null, action("loadFromDatabase",
                    "{'table':'ml_x','inputColumns':['" + wrong + "'],'targetColumns':['y']}")), wrong);
            assertThrows(ValidationFailedException.class, () -> run("com.merlab.signals.data.DataLoaderFactory", null, null,
                    action("create", "{'type':'DATABASE','cfg':{'table':'ml_x','inputCols':'x','targetCols':'" + wrong + "'}}")),
                    wrong);
        }
        assertEquals("actions[0]: the database cannot be reached", assertThrows(UnprocessableResultException.class,
                () -> run(tables, null, null, action("loadDataSet", "{'tableName':'ml_x'}"))).getMessage());
        assertTrue(assertThrows(ValidationFailedException.class, () -> run(
                "com.merlab.signals.persistence.SignalDatabaseLoader", null, null, action("getSignal", null))).details().get(0)
                .message().contains("stackflow.ml.db.url"));
        assertFalse(new AlgorithmDatabase("jdbc:x", "anna", "secret-1", true).toString().contains("secret-1"));
    }

    /** With a database of its own, MerLabCore reads its table {@code signals}, and any other one. */
    @Test
    void aDatabaseOnlyForTheAlgorithms(@TempDir Path folder) throws Exception {
        FakeDriver driver = new FakeDriver(List.of(1.5, 2.5));
        DriverManager.registerDriver(driver);
        try {
            MerLabCoreAdapter merLabCore = new MerLabCoreAdapter(new ServerAccess(() -> folder, () -> "",
                    () -> new AlgorithmDatabase(FakeDriver.URL, "anna", "secret-1", true)));
            assertEquals(List.of(1.5, 2.5), first(merLabCore.runAlgorithm(new AlgorithmRun(
                    "com.merlab.signals.persistence.SignalDatabaseLoader", null, null, List.of(action("getSignal", null))))));
            assertEquals("SELECT y FROM signals ORDER BY x", driver.lastSql());
            merLabCore.checkAlgorithm(new AlgorithmRun("com.merlab.signals.persistence.DatabaseManager", null, null,
                    List.of(action("loadDataSet", "{'tableName':'points'}"))));
        } finally {
            DriverManager.deregisterDriver(driver);
        }
    }

    /** Each function of an enum is created by its name (E8.1). */
    @Test
    void everyActivationFunction() {
        String id = "com.merlab.signals.nn.processor.ActivationFunctions";
        for (ActivationFunctions one : ActivationFunctions.values()) {
            for (double x : new double[] {-1.5, 0, 2}) {
                assertEquals(one.apply(x), first(run(id, one.name(), null, Action.of("apply", Map.of("x", x)))), one.name());
                assertEquals(one.derivative(x), first(run(id, one.name(), null, Action.of("derivative", Map.of("x", x)))));
            }
        }
        assertEquals(Map.of(), run(id, "TANH", null).state());
        for (String wrong : new String[] {null, "tan", "new"}) {
            assertTrue(assertThrows(ValidationFailedException.class, () -> run(id, wrong, null)).details().get(0).message()
                    .startsWith("must be one of [SIGMOID, RELU"), wrong);
        }
        assertEquals("params.size", assertThrows(ValidationFailedException.class, () -> run(
                "com.merlab.signals.nn.processor.BatchNormLayer", null, "{'size':100000}")).details().get(0).field());
    }

    /** A trainer without errors of its own inherits the method; the model still has its real type (E9). */
    @Test
    void theInheritedTrainWithErrors() {
        Map<String, Object> data = json("{'model':{'varianceFloor':0.1},'data':{'inputs':[[1],[2],[8],[9]],"
                + "'targets':[[0],[0],[1],[1]]},'epochs':1,'learningRate':0.1}");
        assertEquals(Map.of("model", Map.of(), "epochErrors", List.of()), run(
                "com.merlab.signals.ml.GaussianNaiveBayesTrainer", null, null, Action.of("trainWithErrors", data)).results()
                .get(0).value());
    }

    /** What these two have learned is only in the state (E10). */
    @Test
    void theStateOfGroupsAndMaps() {
        String points = "{'inputs':[[1,2],[1.2,1.9],[8,9],[8.2,9.1]],'targets':[[0],[0],[0],[0]]}";
        DataSet data = new DataSet(List.of(new Signal(List.of(1.0, 2.0)), new Signal(List.of(1.2, 1.9)),
                new Signal(List.of(8.0, 9.0)), new Signal(List.of(8.2, 9.1))),
                Collections.nCopies(4, new Signal(List.of(0.0))));

        SOMProcessor2 map = new SOMProcessor2(2, 2, 2, 100, 0.5, 1, 42);
        map.train(data);
        assertEquals(map.getWeights().stream().map(row -> Arrays.stream(row).boxed().toList()).toList(),
                run("com.merlab.signals.ml.SOMProcessor2", null, "{'rows':2,'cols':2,'inputDim':2,'totalIterations':100,"
                        + "'initialLearningRate':0.5,'initialRadius':1,'seed':42}", Action.of("train",
                        json("{'ds':" + points + "}"))).state().get("weights"));

        HierarchicalClusteringProcessor groups = new HierarchicalClusteringProcessor(data, DistanceMetrics.Metric.EUCLIDEAN);
        groups.fit(2);
        assertEquals(groups.getDendrogram().stream().map(fusion -> Map.of("distance", fusion.distance, "c1",
                        Map.of("indices", fusion.c1.indices), "c2", Map.of("indices", fusion.c2.indices), "merged",
                        Map.of("indices", fusion.merged.indices))).toList(),
                run("com.merlab.signals.ml.HierarchicalClusteringProcessor", null, "{'ds':" + points
                        + ",'metric':'EUCLIDEAN'}", Action.of("fit", json("{'targetClusters':2}"))).state()
                        .get("dendrogram"));
    }

    /** The function of these two is written in RPN (E11.4, E11.5). */
    @Test
    void formulas() {
        String id = "com.merlab.signals.ml.SimulatedAnnealingProcessor";
        String params = "{'iterations':5,'initialTemperature':1,'minimumTemperature':0.01,'coolingRate':0.9,'seed':1}";
        // the numbers one after the other, and the list as a signal
        Map<String, Double> best = Map.of("x0 1 + x1 1 +", 6.0, "x 1 +", 6.0, "1 x +", 6.0, "x x +", 32.0,
                "x0 1 - 2 * 6 2 / + x1 1 *", 31.0);
        best.forEach((step, highest) -> assertEquals(highest, ((Map<?, ?>) run(id, null, params, Action.of("optimize",
                Map.of("initialState", List.of(0, 1), "objective", "x max", "neighborFunction", step))).results().get(0)
                .value()).get("bestObjective"), step));
        for (String wrong : List.of("y 1 +", " ", "x save")) {
            assertEquals("actions[0].data.objective", assertThrows(ValidationFailedException.class, () -> run(id, null, params,
                    Action.of("optimize", Map.of("initialState", List.of(0, 1), "objective", wrong, "neighborFunction", "x"))))
                    .details().get(0).field(), wrong);
        }
        for (String wrong : List.of("x", "x0 x1", "x7", "x0 +")) {
            assertTrue(assertThrows(UnprocessableResultException.class, () -> run(id, null, params,
                    Action.of("optimize", Map.of("initialState", List.of(0, 1), "objective", wrong, "neighborFunction", "x"))))
                    .getMessage().startsWith("actions[0].data.objective: "), wrong);
        }
    }

    /** What these learn is only in the state (E11.1, E11.2). */
    @Test
    void whatIsBoughtTogether() {
        List<Set<String>> baskets = List.of(Set.of("bread", "milk"), Set.of("bread", "butter", "milk"), Set.of("butter"));
        Map<String, Object> data = new HashMap<>(json("{'inputTransactions':[['bread','milk'],['bread','butter','milk'],"
                + "['butter']],'minimumSupport':0.5}"));
        EclatProcessor eclat = new EclatProcessor().fit(baskets, 0.5);
        Map<String, Object> found = run("com.merlab.signals.ml.EclatProcessor", null, "{}", Action.of("fit", data)).state();
        assertEquals(eclat.getFrequentItemsets().stream().map(one -> Map.of("items", List.copyOf(one.items()), "support",
                one.support())).toList(), found.get("frequentItemsets"));

        data.put("minimumConfidence", 0.9);
        AprioriProcessor apriori = new AprioriProcessor().fit(baskets, 0.5, 0.9);
        found = run("com.merlab.signals.ml.AprioriProcessor", null, "{}", Action.of("fit", data)).state();
        assertEquals(apriori.getFrequentItemsets().size(), ((List<?>) found.get("frequentItemsets")).size());
        assertEquals(apriori.getRules().stream().map(rule -> List.copyOf(rule.antecedent()) + " > " + List.copyOf(
                        rule.consequent()) + " " + rule.confidence()).toList(),
                ((List<?>) found.get("rules")).stream().map(Map.class::cast).map(rule -> rule.get("antecedent") + " > "
                        + rule.get("consequent") + " " + rule.get("confidence")).toList());
    }

    /** What these learn or know is in the state (E12). */
    @Test
    void valuesInTime() {
        List<Double> prices = List.of(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3);
        Arima110Processor arima = new Arima110Processor().fit(new Signal(prices));
        Map<String, Object> state = run("com.merlab.signals.ml.Arima110Processor", null, "{}",
                Action.of("fit", Map.of("series", prices))).state();
        assertEquals(arima.getIntercept(), state.get("intercept"));
        assertEquals(arima.getAutoregressiveCoefficient(), state.get("autoregressiveCoefficient"));

        ProphetStyleProcessor prophet = new ProphetStyleProcessor(4, 1, 0.001).fit(new Signal(prices));
        state = run("com.merlab.signals.ml.ProphetStyleProcessor", null,
                "{'seasonalPeriod':4,'fourierOrder':1,'regularization':0.001}",
                Action.of("fit", Map.of("series", prices))).state();
        assertEquals(Arrays.stream(prophet.getCoefficients()).boxed().toList(), state.get("coefficients"));

        state = run("com.merlab.signals.ml.TemporalConvolutionalNetworkProcessor", null, "{'kernels':[[[0.5,0.5]],[[-1,1]]],"
                + "'biases':[[0],[0]],'dilations':[1,2],'activation':'RELU'}").state();
        assertEquals(4, state.get("receptiveField"));
        assertEquals("RELU", state.get("activation"));
    }

    /** The rule that a model finds and the memory of a network are in the state (E14). */
    @Test
    void memories() {
        Map<String, Object> state = run("com.merlab.signals.ml.StateSpaceSequenceProcessor", null,
                "{'decay':0.5,'inputGain':2}").state();
        assertEquals(0.5, state.get("decay"));
        assertEquals(2.0, state.get("inputGain"));

        // withParameters gives another model, which takes the place of the first one
        List<Double> values = Collections.nCopies(15, 0.1);
        state = run("com.merlab.signals.ml.MambaSequenceProcessor", "random",
                "{'inputWidth':1,'stateWidth':1,'outputWidth':1,'convolutionWidth':1,'seed':42}",
                Action.of("withParameters", Map.of("newParameters", values))).state();
        assertEquals(values, state.get("parameters"));

        S4Processor network = new S4Processor(2, 0.5, 0.9, 42);
        network.step(1);
        state = run("com.merlab.signals.nn.processor.S4Processor", null,
                "{'stateSize':2,'decayMin':0.5,'decayMax':0.9,'seed':42}", Action.of("step", Map.of("input", 1))).state();
        assertEquals(Arrays.stream(network.stateSnapshot()).boxed().toList(), state.get("stateSnapshot"));
        assertEquals(Arrays.stream(network.getParameters()).boxed().toList(), state.get("parameters"));
    }

    /** What an energy network learns and what a network writes to its memory are in the state (E15). */
    @Test
    void weightsAndWrittenMemory() {
        BoltzmannMachineProcessor machine = new BoltzmannMachineProcessor(new double[2][2], new double[2], 1, 42)
                .trainContrastiveDivergence(new int[][] {{1, 1}, {0, 0}}, 50, 0.1, 1, 7);
        Map<String, Object> state = run("com.merlab.signals.ml.BoltzmannMachineProcessor", null,
                "{'weights':[[0,0],[0,0]],'biases':[0,0],'temperature':1,'seed':42}",
                Action.of("trainContrastiveDivergence", Map.of("data", List.of(List.of(1, 1), List.of(0, 0)), "epochs", 50,
                        "learningRate", 0.1, "gibbsSteps", 1, "trainingSeed", 7))).state();
        assertEquals(Arrays.stream(machine.weights()).map(row -> Arrays.stream(row).boxed().toList()).toList(),
                state.get("weights"));
        assertEquals(Arrays.stream(machine.biases()).boxed().toList(), state.get("biases"));

        DifferentiableComputerProcessor computer = new DifferentiableComputerProcessor(3, 1, 1);
        computer.write(10, 5, 1);
        state = run("com.merlab.signals.nn.processor.DifferentiableComputerProcessor", null,
                "{'memorySize':3,'writeRate':1,'temperature':1}",
                Action.of("write", Map.of("key", 10, "value", 5, "erase", 1))).state();
        assertEquals(Arrays.stream(computer.memorySnapshot()).boxed().toList(), state.get("memorySnapshot"));
    }

    /** What a text model learns is in the state (E16). */
    @Test
    void wordsAndTheirCounts() {
        Map<String, Object> state = run("com.merlab.signals.ml.BagOfWordsProcessor", null, "{}",
                Action.of("fit", Map.of("documents", List.of("the cat", "the dog and the cat")))).state();
        assertEquals(List.of("and", "cat", "dog", "the"), state.get("vocabulary"));
        assertEquals(List.of(List.of(0, 1, 0, 1), List.of(1, 1, 1, 2)), state.get("documentVectors"));

        Word2VecProcessor words = new Word2VecProcessor(2, 1, 5, 0.05, 42).fit(List.of("cat dog", "dog fish"));
        state = run("com.merlab.signals.ml.Word2VecProcessor", null,
                "{'embeddingDimension':2,'windowSize':1,'epochs':5,'learningRate':0.05,'seed':42}",
                Action.of("fit", Map.of("documents", List.of("cat dog", "dog fish")))).state();
        assertEquals(words.finalTrainingLoss(), state.get("finalTrainingLoss"));
        assertEquals(words.getVocabulary(), state.get("vocabulary"));
    }

    /** The report of a model is the text that MerLabCore prints (E8.12). */
    @Test
    void theReportOfAModel() {
        String id = "com.merlab.signals.reporter.ModelReporter";
        String text = (String) run(id, null, null, Action.of("report", json(
                "{'info':{'modelName':'\u00e1rbol','layers':[{'inputs':2,'outputs':1,'activation':'TANH'}],'epochs':7}}")))
                .results().get(0).value();
        assertTrue(text.startsWith("=== Modelo: \u00e1rbol ===\n  Capa 1: 2 \u2192 1  (act: TANH)\n"), text);
        assertEquals("actions[0].data.info.size", assertThrows(ValidationFailedException.class, () -> run(id, null, null,
                Action.of("report", json("{'info':{'modelName':'a','size':2}}")))).details().get(0).field());
        assertEquals("actions[0].data.info.modelName", assertThrows(ValidationFailedException.class, () -> run(id, null,
                null, Action.of("report", json("{'info':{'epochs':2}}")))).details().get(0).field());
    }

    /** A signal of two billion values would take all the memory. */
    @Test
    void aSizeHasALimit() {
        assertEquals("must be at most 1000000", assertThrows(ValidationFailedException.class, () -> run(GENERATOR, null, null,
                action("generateDC", "{'size':2000000000,'level':1}"))).details().get(0).message());
        assertEquals("would give more than 1000000 values", assertThrows(ValidationFailedException.class,
                () -> run("com.merlab.signals.core.SignalProcessor", null, null,
                        action("interpolate", "{'inputSignal':[1,2],'factor':2000000000}"))).details().get(0).message());
    }

    /** A language model learns from a text in the request or from a file of the folder, never from others (E16.7). */
    @Test
    void textForALanguageModel(@TempDir Path folder) throws Exception {
        Path inside = Files.createDirectory(folder.resolve("ml"));
        Files.writeString(folder.resolve("secret.txt"), "secret words");
        Files.writeString(inside.resolve("story.txt"), "the cat sat on the mat");
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter(new ServerAccess(() -> inside, () -> "", NO_DATABASE));
        MiniLLMLoader loader = new MiniLLMLoader();
        loader.loadModel("memory:the cat sat on the mat");
        String answer = loader.infer("the", 3, 0.7);
        for (String source : List.of("memory:the cat sat on the mat", "story.txt")) {
            AlgorithmRun run = new AlgorithmRun(LLM + "loader.MiniLLMLoader", null, json("{}"), List.of(
                    action("loadModel", "{'source':'" + source + "'}"),
                    action("infer", "{'prompt':'the','maxTokens':3,'temperature':0.7}")));
            assertEquals(answer, merLabCore.runAlgorithm(run).results().get(1).value(), source);
        }
        for (String outside : List.of("../secret.txt", folder.resolve("secret.txt").toString())) {
            AlgorithmRun run = new AlgorithmRun(LLM + "manager.LLMManager", null, json("{}"), List.of(
                    action("setLoader", "{'loader':{'class':'MiniLLMLoader'}}"),
                    action("loadModel", "{'path':'" + outside.replace('\\', '/') + "'}")));
            assertEquals("must be a file inside the folder of stackflow.ml.filesDir", assertThrows(
                    ValidationFailedException.class, () -> merLabCore.runAlgorithm(run), outside).details().get(0).message());
        }
    }

    /** A foundation model inside the params is loaded when it is created, with the same rule for files (E30.2). */
    @Test
    void foundationModelLoadedWhenCreated(@TempDir Path folder) throws Exception {
        Path inside = Files.createDirectory(folder.resolve("ml"));
        Files.writeString(folder.resolve("secret.txt"), "secret words");
        Files.writeString(inside.resolve("story.txt"), "the cat sat on the mat");
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter(new ServerAccess(() -> inside, () -> "", NO_DATABASE));
        for (String source : List.of("memory:the cat sat on the mat", "story.txt")) {
            AlgorithmRun run = new AlgorithmRun(LLM + "model.RetrievalAugmentedProcessor", null, json("{'generator':{'loader':"
                    + "{'class':'MiniLLMLoader'},'maxTokens':3,'temperature':0.7,'load':'" + source + "'},'topK':1}"), List.of(
                    action("addDocument", "{'id':'a','text':'the cat'}"), action("answer", "{'query':'the'}")));
            assertTrue(merLabCore.runAlgorithm(run).results().get(1).value() instanceof String, source);
        }
        AlgorithmRun outside = new AlgorithmRun(LLM + "model.RetrievalAugmentedProcessor", null, json("{'generator':{'loader':"
                + "{'class':'MiniLLMLoader'},'maxTokens':3,'temperature':0.7,'load':'../secret.txt'},'topK':1}"), List.of());
        assertEquals("must be a file inside the folder of stackflow.ml.filesDir", assertThrows(
                ValidationFailedException.class, () -> merLabCore.runAlgorithm(outside)).details().get(0).message());
    }

    /** llama.cpp runs a language model inside the server only where the configuration allows it (E16.8). */
    @Test
    void nativeModelsAreSwitchedOff(@TempDir Path folder) {
        String off = "is switched off: LlamaCppLoader runs a language model inside this server, and "
                + "stackflow.ml.nativeModels is false";
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter(new ServerAccess(() -> folder, () -> "", NO_DATABASE));
        AlgorithmRun managed = new AlgorithmRun(LLM + "manager.LLMManager", null, json("{}"),
                List.of(action("setLoader", "{'loader':{'class':'LlamaCppLoader'}}")));
        AlgorithmRun alone = new AlgorithmRun(LLM + "loader.LlamaCppLoader", null, json("{}"),
                List.of(action("loadModel", "{'path':'model.gguf'}")));
        for (AlgorithmRun run : List.of(managed, alone)) {
            assertEquals(off, assertThrows(ValidationFailedException.class, () -> merLabCore.runAlgorithm(run))
                    .details().get(0).message());
        }
        MerLabCoreAdapter allowed = new MerLabCoreAdapter(new ServerAccess(() -> folder, () -> "", NO_DATABASE, () -> true));
        assertTrue(assertThrows(UnprocessableResultException.class, () -> allowed.runAlgorithm(alone)).getMessage()
                .contains("model file does not exist"), "it may try, but only with a file of the folder");
        AlgorithmRun outside = new AlgorithmRun(LLM + "loader.LlamaCppLoader", null, json("{}"),
                List.of(action("initModel", "{'arg1':'../model.gguf'}")));
        assertEquals("must be a file inside the folder of stackflow.ml.filesDir", assertThrows(
                ValidationFailedException.class, () -> allowed.runAlgorithm(outside)).details().get(0).message());
    }

    /** The experts of a mixture are formulas in RPN that give a list (E17.12). */
    @Test
    void expertsAreFormulas() {
        String experts = "{'inputDimension':2,'outputDimension':1,'experts':['x0 x1 +','%s'],'routingWeights':[[1,0],[0,1]]}";
        assertEquals(List.of(-4.0), first(run(ML + "MixtureOfExpertsProcessor", null, experts.formatted("x0 x1 -"),
                action("predict", "{'input':[1,5]}"))));
        assertEquals("params.experts[1]: Token 2, -: needs 2 elements, the stack has 1", assertThrows(
                UnprocessableResultException.class, () -> run(ML + "MixtureOfExpertsProcessor", null,
                        experts.formatted("x0 -"), action("predict", "{'input':[1,5]}"))).getMessage());
        assertEquals("actions[0]: expert output must have dimension 1", assertThrows(UnprocessableResultException.class,
                () -> run(ML + "MixtureOfExpertsProcessor", null, experts.formatted("x0 x1"),
                        action("predict", "{'input':[1,5]}"))).getMessage());
    }

    /** Two methods with the same names: the data decides. */
    @Test
    void sameNames() {
        String params = "{'frequencies':[[1.0,0.5]],'amplitudes':[1.0],'phases':[0.0],'outputBias':0.0}";
        assertTrue(first(run(ML + "NeuralFieldProcessor", null, params,
                action("evaluate", "{'coordinates':[1,2]}"))) instanceof Double);
        assertEquals(2, ((List<?>) first(run(ML + "NeuralFieldProcessor", null, params,
                action("evaluate", "{'coordinates':[[1,2],[3,4]]}")))).size());
    }

    /** The function of a deep equilibrium is a formula in RPN: x0, x1, ... the state, then the input (E31.13). */
    @Test
    void equilibriumFormula() {
        String params = "{'dimension':1,'damping':1,'tolerance':0.000001,'maxIterations':100,'function':'%s'}";
        Map<?, ?> result = (Map<?, ?>) first(run(ML + "DeepEquilibriumProcessor", null, params.formatted("x0 0.5 * x1 +"),
                action("solve", "{'input':[3],'initialState':[0]}")));
        assertEquals(6, ((List<?>) result.get("state")).stream().mapToDouble(x -> (Double) x).sum(), 0.00001);
        assertThrows(RuntimeException.class, () -> run(ML + "DeepEquilibriumProcessor", null, params.formatted("x0 +"),
                action("solve", "{'input':[3],'initialState':[0]}")));
    }

    /** Files only in one folder (DA-012). */
    @Test
    void files(@TempDir Path folder) throws Exception {
        Path inside = Files.createDirectory(folder.resolve("ml"));
        Files.writeString(folder.resolve("secret.txt"), "1\n");
        Files.writeString(inside.resolve("signal.txt"), "1\n2\n3\n");
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter(new ServerAccess(() -> inside, () -> "", NO_DATABASE));
        AlgorithmRun good = load("signal.txt");
        merLabCore.checkAlgorithm(good);
        assertEquals(List.of(1.0, 2.0, 3.0), first(merLabCore.runAlgorithm(good)));
        for (String outside : List.of("../secret.txt", folder.resolve("secret.txt").toString(), "", ".", "a/../../x")) {
            AlgorithmRun run = load(outside);
            assertEquals("must be a file inside the folder of stackflow.ml.filesDir", assertThrows(
                    ValidationFailedException.class, () -> merLabCore.runAlgorithm(run), outside).details().get(0).message());
        }

        AlgorithmRun missing = load("missing.txt");
        String reason = assertThrows(UnprocessableResultException.class, () -> merLabCore.runAlgorithm(missing)).getMessage();
        assertTrue(reason.startsWith("actions[0]: missing.txt"), reason); // not the folder of the server

        String generator = "{'type':'%s','size':3,'amplitude':1,'frequency':1,'phase':0,'normalizeToPercent':false,"
                + "'deltaPos':1,'level':0,'filePath':'%s'}";
        assertEquals(List.of(1.0, 2.0, 3.0), first(merLabCore.runAlgorithm(new AlgorithmRun(GENERATOR, null,
                json(generator.formatted("FROM_FILE", "signal.txt")), List.of(action("getSignal", null))))));
        assertEquals(List.of(0.0, 100.0, 0.0), first(run(GENERATOR, null, generator.formatted("DELTA", ""),
                action("getSignal", null))), "no file, no file name");
        assertEquals("actions[0]: A file path is required for FROM_FILE", assertThrows(UnprocessableResultException.class,
                () -> run(GENERATOR, null, generator.formatted("FROM_FILE", ""), action("getSignal", null))).getMessage());

        Map<String, Object> data = json("{'dataSet':{'inputs':[[1],[2],[3]],'targets':[[2],[4],[6]]},"
                + "'modelOutputPath':'models/line.txt'}");
        merLabCore.runAlgorithm(new AlgorithmRun("com.merlab.signals.nn.trainer.LinearRegressionTrainer", null, null,
                List.of(Action.of("train", data))));
        assertTrue(Files.size(inside.resolve("models/line.txt")) > 0);
    }

    /** An algorithm that needs a table can take it from a loader (E7.5); no loader reaches more than the server allows. */
    @Test
    void aTableFromALoader(@TempDir Path folder) {
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter(new ServerAccess(() -> folder,
                () -> "data.example.org, localhost:8090", NO_DATABASE));
        String nearest = "{'ds':{'class':'CSVDataLoader','csvPath':'%s','nColsInput':3,'nColsTarget':1},'k':1,"
                + "'metric':'EUCLIDEAN'}";
        AlgorithmRun good = new AlgorithmRun(ML + "KNearestProcessor2", null, json(nearest.formatted("samples/house_prices.csv")),
                List.of(action("predict", "{'query':[760,2,10]}")));
        merLabCore.checkAlgorithm(good);
        assertEquals(List.of(150000.0), first(merLabCore.runAlgorithm(good)));
        AlgorithmRun missing = new AlgorithmRun(ML + "KNearestProcessor2", null, json(nearest.formatted("no.csv")), List.of());
        assertEquals("params.ds: the server does not have the file no.csv", assertThrows(UnprocessableResultException.class,
                () -> merLabCore.checkAlgorithm(missing)).getMessage());

        String http = "com.merlab.signals.data.HTTPCSVDataLoader";
        for (String allowed : List.of("https://data.example.org/a.csv", "http://DATA.example.org:81/a", "http://localhost:8090/a")) {
            merLabCore.checkAlgorithm(new AlgorithmRun(http, null, address(allowed), List.of(Action.of("load", null))));
        }
        for (String other : List.of("http://localhost/a", "http://localhost:11434/a", "http://169.254.169.254/a",
                "https://data.example.org@evil.org/a", "http://evil.org#data.example.org", "file:///C:/a", "a", "", "http://a b")) {
            AlgorithmRun run = new AlgorithmRun(http, null, address(other), List.of(Action.of("load", null)));
            assertEquals("params.url", assertThrows(ValidationFailedException.class, () -> merLabCore.checkAlgorithm(run),
                    other).details().get(0).field());
        }

        String factory = "com.merlab.signals.data.DataLoaderFactory";
        for (String field : List.of("'csvPath':'../a.csv'", "'httpUrl':'http://evil.org'", "'syntheticN':2000000000",
                "'password':'x'", "'jdbcUrl':'jdbc:x'")) {
            AlgorithmRun run = new AlgorithmRun(factory, null, null,
                    List.of(action("create", "{'type':'CSV','cfg':{" + field + "}}")));
            assertThrows(ValidationFailedException.class, () -> merLabCore.checkAlgorithm(run), field);
        }
        assertTrue(merLabCore.describeAlgorithm(factory).toString().contains("DataLoaderConfig {csvPath, hdf5DatasetInputs"));
        assertFalse(merLabCore.describeAlgorithm(factory).toString().contains("password"));
    }

    private static Map<String, Object> address(String url) {
        return Map.of("url", url, "inputCols", List.of("a"), "targetCols", List.of("b"));
    }

    private static AlgorithmRun load(String file) {
        return new AlgorithmRun(GENERATOR, null, null,
                List.of(Action.of("loadSignalFromFile", Map.of("filePath", file))));
    }

    /** What the server offers fits the classes: every value of 300 algorithms can be written in JSON. */
    @Test
    void everyAlgorithmCanBeUsed() {
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter();
        TreeSet<String> formulas = new TreeSet<>();
        for (CatalogEntry entry : merLabCore.catalog()) {
            if (entry.kind() != CatalogEntry.Kind.ALGORITHM) {
                continue;
            }
            AlgorithmShape shape = merLabCore.describeAlgorithm(entry.id());
            boolean needsFormula = Stream.concat(shape.create().stream(), shape.actions().stream())
                    .flatMap(call -> call.inputs().stream()).anyMatch(input -> input.type().contains("not possible yet"));
            assertFalse(shape.create().isEmpty() && shape.actions().isEmpty(), entry.id());
            if (needsFormula) {
                formulas.add(entry.name());
            }
        }
        TreeSet<String> notExecutable = new TreeSet<>(merLabCore.catalog().stream()
                .filter(entry -> entry.kind() == CatalogEntry.Kind.ALGORITHM && !entry.executable())
                .map(CatalogEntry::name).toList());
        formulas.remove("LlamaCppLoader"); // its NativeBindings exist only in Java; it is also created by a library name
        assertEquals(notExecutable, formulas);
        assertTrue(formulas.isEmpty(), formulas::toString); // the last one, DeepEquilibriumProcessor, came with E31.13
    }

    /** A map without an order of its own comes out sorted by key: the same in every start of Java (E25). */
    @Test
    void unorderedMapsAreSorted() {
        for (Map<GraphDataSet.Edge, Double> weights : List.of(Map.of(new GraphDataSet.Edge(1, 2), 0.1, new GraphDataSet.Edge(0, 1), 0.3),
                Map.of(new GraphDataSet.Edge(0, 1), 0.3, new GraphDataSet.Edge(1, 2), 0.1))) {
            List<?> entries = (List<?>) JavaToJson.value(weights);
            assertEquals("[0, 1]", entries.stream().map(entry -> ((Map<?, ?>) ((Map<?, ?>) entry).get("key")).get("source").toString())
                    .toList().toString());
        }
    }
}
