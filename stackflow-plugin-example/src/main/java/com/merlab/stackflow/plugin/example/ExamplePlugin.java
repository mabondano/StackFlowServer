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
package com.merlab.stackflow.plugin.example;

import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.plugin.ImporterPlugin;
import com.merlab.stackflow.plugin.OperationPlugin;
import com.merlab.stackflow.plugin.PluginContext;
import com.merlab.stackflow.plugin.PluginImporter;
import com.merlab.stackflow.plugin.PluginOperation;
import java.util.List;

/**
 * A plugin to copy (L1.5). {@code sig1 2 ex.above} counts the values above 2, {@code sig1 ex.peak} uses an operation of
 * MerLabCore, and the format {@code LINES} reads a text file with one number per line.
 */
public class ExamplePlugin implements OperationPlugin, ImporterPlugin {

    private PluginContext context;

    @Override
    public void start(PluginContext context) {
        this.context = context;
        context.log("ready");
    }

    @Override
    public List<PluginOperation> operations() {
        return List.of(
                new PluginOperation("ex.above", "Values above a limit", "Example", 2,
                        "Counts the values of a signal that are above a limit.", "sig1 2 ex.above", ExamplePlugin::above),
                new PluginOperation("ex.peak", "Largest value", "Example", 1,
                        "Shows how a plugin calculates with MerLabCore: it only calls max.", "sig1 ex.peak",
                        input -> context.apply("max", input.get(0))));
    }

    @Override
    public List<PluginImporter> importers() {
        return List.of(new LinesImporter());
    }

    private static List<StackElement> above(List<StackElement> input) {
        if (!(input.get(0).value() instanceof List<?> values) || !(input.get(1).value() instanceof Double limit)) {
            throw new IllegalArgumentException("needs a signal and a number");
        }
        long count = values.stream().filter(value -> value instanceof Double number && number > limit).count();
        return List.of(StackElement.scalar(count));
    }
}
