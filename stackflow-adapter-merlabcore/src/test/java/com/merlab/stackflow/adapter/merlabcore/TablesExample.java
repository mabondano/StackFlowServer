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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmRun.Action;
import java.util.List;
import java.util.Map;

/**
 * Builds, stores and loads tables the way the REST does it (E7), and trains with one of them. To start in the IDE: Run
 * File. The files are in {@code data/ml-files}, below the folder where it runs.
 */
public final class TablesExample {

    private static final String DATA = "com.merlab.signals.data.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private TablesExample() {
    }

    public static void main(String[] args) {
        System.out.println("Build a table");
        show(DATA + "DataSetBuilder", null, action("fromArray", "{'data':[[750,2,10,150000],[900,3,5,200000]],'numInputs':3}"));
        System.out.println("\nSave it as CSV and load it again");
        show(DATA + "DataSetIO", null, action("saveToCsv", "{'ds':{'inputs':[[0,1],[1,1]],'targets':[[1],[0]]},"
                + "'path':'examples/table.csv'}"), action("loadFromCsv", "{'path':'examples/table.csv'}"));
        System.out.println("\nPoints in two circles");
        show(DATA + "synthetic.SyntheticCirclesDataset", null, action("generate", "{'n':3,'rInt':1,'rExt':2.5}"));
        System.out.println("\nThe same houses from CSV, JSON and HDF5");
        show(DATA + "CSVDataLoader", "{'csvPath':'samples/house_prices.csv','nColsInput':3,'nColsTarget':1}",
                action("load", null));
        show(DATA + "JSONDataLoader", "{'jsonPath':'samples/house_prices.json','inputCols':['sqft','bedrooms','age'],"
                + "'targetCols':['price']}", action("load", null));
        show(DATA + "HDF5DataLoader", "{'filePath':'samples/house_prices.h5','inputsDataset':'/inputs',"
                + "'targetsDataset':'/targets'}", action("load", null));
        System.out.println("\nThe price of the house most like this one, learned from the file");
        show("com.merlab.signals.ml.KNearestProcessor2", "{'ds':{'class':'CSVDataLoader','csvPath':"
                + "'samples/house_prices.csv','nColsInput':3,'nColsTarget':1},'k':1,'metric':'EUCLIDEAN'}",
                action("predict", "{'query':[760,2,10]}"));
    }

    private static Action action(String name, String data) {
        return Action.of(name, json(data));
    }

    private static void show(String algorithm, String params, Action... actions) {
        AlgorithmOutcome outcome = MERLAB_CORE.runAlgorithm(
                new AlgorithmRun(algorithm, null, json(params), List.of(actions)));
        outcome.results().forEach(result -> System.out.printf("  %-14s %s%n", result.name(), result.value()));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> json(String text) {
        try {
            return text == null ? null : JSON.readValue(text.replace('\'', '"'), Map.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(text, e);
        }
    }
}
