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
package com.merlab.stackflow.adapter.merlabcore;

import com.merlab.stackflow.domain.ml.CatalogEntry.Kind;
import java.lang.reflect.Modifier;
import java.util.Set;

/**
 * Tells the algorithms of MerLabCore from the classes that help them (E4.1, DA-008 point 4): its catalog marks both the
 * same way. An algorithm is a class one can create or call, in a category that calculates, or
 * that gets data for them.
 */
final class LibraryClasses {

    private static final Set<String> CALCULATE =
            Set.of("ml", "processor", "trainer", "simple", "model", "distance", "features", "preprocessing");

    /** In a category that calculates, but they only hold data or create others. */
    private static final Set<String> HELPERS = Set.of("DecisionTreeNode", "GraphDataSet", "MeshDataSet", "TokenVocabulary",
            "LLMRequest", "LLMResponse", "TrainerFactory", "TrainerFactory2");

    /** The category {@code core} has both. */
    private static final Set<String> CORE = Set.of("SignalProcessor", "StatisticalProcessor", "SignalGenerator",
            "CustomSignalGenerator", "DistributionGenerator", "SignalManager", "SignalPipelineFacade");

    /** In {@code data}, {@code synthetic} and {@code persistence}: they read, build or store tables of numbers (E7). */
    private static final Set<String> TABLES = Set.of("DataSetBuilder", "DataSetIO",
            "CSVDataLoader", "JSONDataLoader", "SimpleCSVDataLoader", "DataLoaderFactory", "HTTPCSVDataLoader",
            "HTTPJSONDataLoader", "HDF5DataLoader", "DatabaseManager", "SignalDatabaseLoader", "SignalPersistenceFacade",
            "DataSetDatabaseLoader", "SimpleDataSetDatabaseLoader",
            "SyntheticCirclesDataset", "SyntheticCirclesLoader");

    /** Enums whose constants calculate (E8): one of them is created by its name. */
    private static final Set<String> CHOICES = Set.of("ActivationFunctions", "VectorActivationFunctions");

    /** They receive a function written in Java; as a formula it comes with the step of their family (DA-012). */
    private static final Set<String> FORMULA = Set.of("DeepEquilibriumProcessor",
            "MixtureOfExpertsProcessor", "MoETransformerProcessor", "PhysicsInformedOperatorProcessor",
            "PhysicsResidualProcessor");

    private LibraryClasses() {
    }

    static Kind kind(String className, String category) {
        String name = className.substring(className.lastIndexOf('.') + 1);
        boolean calculates = switch (category) {
            case "core" -> CORE.contains(name);
            case "data", "synthetic", "persistence" -> TABLES.contains(name);
            case "manager" -> name.equals("NeuralNetworkManager") || name.equals("LLMManager");
            case "loader" -> name.equals("MiniLLMLoader"); // LlamaCppLoader comes with E16.8
            case "reporter" -> name.equals("ModelReporter");
            default -> CALCULATE.contains(category) && !HELPERS.contains(name);
        };
        return calculates && concrete(className) ? Kind.ALGORITHM : Kind.COMPONENT;
    }

    static boolean needsFormula(String className) {
        return FORMULA.contains(className.substring(className.lastIndexOf('.') + 1));
    }

    /** No interface, enum or abstract class. The class is not initialized. */
    private static boolean concrete(String className) {
        try {
            Class<?> type = Class.forName(className, false, LibraryClasses.class.getClassLoader());
            return type.isEnum() ? CHOICES.contains(type.getSimpleName()) : !Modifier.isAbstract(type.getModifiers());
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
