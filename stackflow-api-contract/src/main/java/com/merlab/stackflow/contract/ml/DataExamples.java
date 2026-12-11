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

/** The requests of {@link AlgorithmExamples} for tables of numbers (E7): build, store and load them. */
final class DataExamples {

    private static final String DATA = "com.merlab.signals.data.";

    private static final String PERSISTENCE = "com.merlab.signals.persistence.";

    static final List<Example> ALL = List.of(
            // E7.3
            new Example(DATA + "DataSetBuilder", "a table becomes inputs and targets", """
                    {"actions":[
                       {"name":"fromArray","data":{"data":[[750,2,10,150000],[900,3,5,200000]],"numInputs":3}},
                       {"name":"fromArray","data":{"data":[[0,0,0],[0,1,1],[1,0,1],[1,1,0]]}},
                       {"name":"fromArray2","data":{"data":[[0.5,0.2,0],[2.1,-0.3,1]]}}],
                     "mode":"sync"}"""),
            new Example(DATA + "DataSetIO", "save as CSV on the server and load it again", """
                    {"actions":[
                       {"name":"saveToCsv","data":{"ds":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[1],[1],[0]]},
                         "path":"examples/xor.csv"}},
                       {"name":"loadFromCsv","data":{"path":"examples/xor.csv"}},
                       {"name":"toArray","data":{"ds":{"inputs":[[0,0],[0,1]],"targets":[[0],[1]]}}}],
                     "mode":"sync"}"""),
            // E7.4
            new Example(DATA + "synthetic.SyntheticCirclesDataset", "points in two circles, always the same ones", """
                    {"actions":[{"name":"generate","data":{"n":8,"rInt":1,"rExt":2.5}}],
                     "mode":"sync"}"""),
            new Example(DATA + "synthetic.SyntheticCirclesLoader", "points in two circles, other ones each time", """
                    {"params":{"n":100,"rInt":1,"rExt":2.5},
                     "actions":[{"name":"load"}],
                     "mode":"sync"}"""),
            // E7.5
            new Example(DATA + "CSVDataLoader", "a CSV of the server; samples/house_prices.csv is always there", """
                    {"params":{"csvPath":"samples/house_prices.csv","nColsInput":3,"nColsTarget":1},
                     "actions":[{"name":"load"}],
                     "mode":"sync"}"""),
            new Example(DATA + "JSONDataLoader", "a JSON of the server, with the names of its fields", """
                    {"params":{"jsonPath":"samples/house_prices.json","inputCols":["sqft","bedrooms","age"],
                       "targetCols":["price"]},
                     "actions":[{"name":"load"}],
                     "mode":"sync"}"""),
            new Example("com.merlab.signals.experimental.data.SimpleCSVDataLoader", "a CSV, without creating the loader", """
                    {"actions":[{"name":"load","data":{"csvPath":"samples/house_prices.csv","nColsInput":3,"nColsTarget":1}}],
                     "mode":"sync"}"""),
            new Example(DATA + "DataLoaderFactory", "the kind of loader as a text; cfg has the fields that it needs", """
                    {"actions":[
                       {"name":"create","data":{"type":"CSV",
                         "cfg":{"csvPath":"samples/house_prices.csv","numInputs":3,"numTargets":1}}},
                       {"name":"load"}],
                     "mode":"sync"}"""),
            new Example("com.merlab.signals.ml.KNearestProcessor2 file", "an algorithm takes its table from a file", """
                    {"params":{"ds":{"class":"CSVDataLoader","csvPath":"samples/house_prices.csv","nColsInput":3,
                       "nColsTarget":1},"k":1,"metric":"EUCLIDEAN"},
                     "actions":[{"name":"predict","data":{"query":[760,2,10]}}],
                     "mode":"sync"}"""),
            // E7.6
            new Example(DATA + "HTTPCSVDataLoader", "a CSV of a server in stackflow.ml.httpHosts", """
                    {"params":{"url":"http://localhost:8090/stackflow/samples/house_prices.csv",
                       "inputCols":["sqft","bedrooms","age"],"targetCols":["price"]},
                     "actions":[{"name":"load"}],
                     "mode":"sync"}"""),
            new Example(DATA + "HTTPJSONDataLoader", "a JSON of a server in stackflow.ml.httpHosts", """
                    {"params":{"url":"http://localhost:8090/stackflow/samples/house_prices.json",
                       "inputCols":["sqft","bedrooms","age"],"targetCols":["price"]},
                     "actions":[{"name":"load"}],
                     "mode":"sync"}"""),
            // E7.7
            new Example(DATA + "HDF5DataLoader", "an HDF5 file of the server, with the places of its two tables", """
                    {"params":{"filePath":"samples/house_prices.h5","inputsDataset":"/inputs","targetsDataset":"/targets"},
                     "actions":[{"name":"load"}],
                     "mode":"sync"}"""),
            // E7.8
            new Example(PERSISTENCE + "DatabaseManager", "store points in the table ml_points and read them all; and a signal",
                    """
                    {"actions":[
                       {"name":"saveRawArray","data":{"raw":[[0.5,0.2,0],[2.1,-0.3,1]],"tableName":"ml_points"}},
                       {"name":"saveDataSet","data":{"ds":{"inputs":[[0.1,0.4],[-1.8,1.2]],"targets":[[0],[1]]},
                         "tableName":"ml_points"}},
                       {"name":"loadDataSet","data":{"tableName":"ml_points"}},
                       {"name":"saveSignal","data":{"signal":[1,2,3]}}],
                     "mode":"sync"}"""),
            new Example(DATA + "DataSetIO database", "store a table in the database and read it", """
                    {"actions":[
                       {"name":"saveToDatabase","data":{"ds":{"inputs":[[0,0],[0,1],[1,0],[1,1]],
                         "targets":[[0],[1],[1],[0]]},"tableName":"ml_xor"}},
                       {"name":"loadFromDatabase","data":{"tableName":"ml_xor"}}],
                     "mode":"sync"}"""),
            new Example(DATA + "DataSetDatabaseLoader", "any columns of a table; the example of DatabaseManager creates it", """
                    {"params":{"table":"ml_points","inputCols":["x","y"],"targetCols":["label"]},
                     "actions":[{"name":"load"}],
                     "mode":"sync"}"""),
            new Example("com.merlab.signals.experimental.data.SimpleDataSetDatabaseLoader",
                    "the same table, without creating the loader", """
                    {"actions":[{"name":"loadFromDatabase","data":{"table":"ml_points","inputColumns":["x","y"],
                       "targetColumns":["label"]}}],
                     "mode":"sync"}"""),
            new Example(PERSISTENCE + "SignalPersistenceFacade", "store a signal; the answer says which one it is", """
                    {"actions":[{"name":"saveSignal","data":{"signal":[10,20,30]}}],
                     "mode":"sync"}""")
    );

    private DataExamples() {
    }
}
