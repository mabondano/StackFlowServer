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

import com.merlab.signals.core.Signal;
import com.merlab.signals.core.SignalManager;
import com.merlab.signals.core.SignalPipelineFacade;
import com.merlab.signals.core.SignalProvider;
import com.merlab.signals.core.SignalStack;
import com.merlab.signals.persistence.DatabaseManager;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a {@link SignalManager} or a {@link SignalPipelineFacade} needs on a server (E6.7): the place to save is StackFlow,
 * and {@code runPipeline} gives its charts as numbers (DA-010). Its original opens a window for each chart, so here the
 * steps of MerLabCore run one after the other (ACOMODO_MERLABCORE, P2).
 */
final class ServerPipeline {

    static final String RUN = "runPipeline";

    /** Collects what is saved instead of opening a database. */
    private static final class Collector extends DatabaseManager {

        private final List<StackElement> saved = new ArrayList<>();

        private Collector() {
            super("", "", "");
        }

        @Override
        public void saveSignal(Signal signal) {
            saved.add(StackElement.signal(List.copyOf(signal.getValues())));
        }
    }

    private final Collector database = new Collector();
    private final SignalProvider provider;
    private final SignalStack stack;
    private final Map<String, Boolean> wanted;

    private ServerPipeline(SignalProvider provider, SignalStack stack, Map<String, Boolean> wanted) {
        this.provider = provider;
        this.stack = stack;
        this.wanted = wanted;
    }

    /**
     * Prepares the arguments of the constructor.
     *
     * @return {@code null} for any other class
     */
    static ServerPipeline of(Class<?> type, List<String> names, Object[] arguments) {
        if (type != SignalManager.class && type != SignalPipelineFacade.class) {
            return null;
        }
        Map<String, Boolean> wanted = new HashMap<>();
        SignalProvider provider = null;
        SignalStack stack = null;
        for (int i = 0; i < arguments.length; i++) {
            if (arguments[i] instanceof Boolean flag) {
                wanted.put(names.get(i), flag);
            } else if (arguments[i] instanceof SignalProvider given) {
                provider = given;
            } else if (arguments[i] instanceof SignalStack given) {
                stack = given;
            }
        }
        ServerPipeline pipeline = new ServerPipeline(provider, stack, wanted);
        int place = names.indexOf("databaseManager");
        if (place >= 0) {
            arguments[place] = pipeline.database;
        }
        return pipeline;
    }

    /** The same steps and charts as the original. */
    List<Map<String, Object>> run(Object self) {
        List<Map<String, Object>> charts = new ArrayList<>();
        SignalPipelineFacade steps = self instanceof SignalPipelineFacade own ? own
                : new SignalPipelineFacade(provider, stack, wanted.get("doStats"), wanted.get("doFeatures"));
        steps.addSignal(provider.getSignal());
        charts.add(chart("Señal Original"));
        steps.normalizeLastSignal();
        charts.add(chart("Señal Procesada"));
        if (wanted.get("doStats")) {
            steps.statsLastSignal();
            charts.add(chart("Media & Varianza"));
        }
        if (wanted.get("doFeatures")) {
            steps.featuresLastSignal();
            charts.add(chart("Características"));
        }
        if (self instanceof SignalManager manager) {
            if (wanted.get("doNN")) {
                manager.nnLastSignal();
                charts.add(chart("Salida NN"));
            }
            manager.saveLastSignal();
        }
        return charts;
    }

    private Map<String, Object> chart(String title) {
        return Map.of("title", title, "values", List.copyOf(stack.peek().getValues()));
    }

    List<StackElement> saved() {
        return database.saved;
    }

    /** Bottom first, as on every stack of StackFlow. */
    List<List<Double>> stack() {
        List<List<Double>> signals = new ArrayList<>();
        stack.getStack().forEach(signal -> signals.add(List.copyOf(signal.getValues())));
        Collections.reverse(signals);
        return signals;
    }
}
