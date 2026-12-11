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

/** Creates, processes and measures signals the way the REST does it (E6). To start in the IDE: Run File. */
public final class SignalsExample {

    private static final String CORE = "com.merlab.signals.core.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private SignalsExample() {
    }

    public static void main(String[] args) {
        System.out.println("Generate");
        show(CORE + "SignalGenerator", null, Action.of("generateSineWave", json("{'length':8,'amplitude':1,'phase':0}")),
                Action.of("generateSquare", json("{'size':8,'amplitude':1,'frequency':1}")),
                Action.of("generateWhiteNoise", json("{'size':4,'amplitude':0.5,'seed':42}")));
        System.out.println("\nDistributions");
        for (String type : List.of("NORMAL", "BINOMIAL", "POISSON")) {
            show(CORE + "DistributionGenerator", "{'type':'" + type + "','size':6,'p1':10,'p2':0.5,'seed':42}",
                    Action.of("getSignal", null));
        }
        System.out.println("\nArithmetic, filters, convolutions");
        show(CORE + "SignalProcessor", null,
                Action.of("addSignals", json("{'a':[10,20,30],'b':[1],'mode':'PAD_WITH_ZEROS'}")),
                Action.of("lowPassFilter", json("{'signal':[0,10,10,10],'alpha':0.5}")),
                Action.of("convolve", json("{'x':[0,0,5,5,0],'h':[1,0,-1]}")));
        System.out.println("\nSpectrum and resampling");
        show(CORE + "SignalProcessor", null,
                Action.of("fft", json("{'signal':[0,1,0,-1]}")),
                Action.of("interpolate", json("{'inputSignal':[0,10,20],'factor':4}")),
                Action.of("derivative", json("{'signal':[0,1,3,6,10]}")));
        System.out.println("\nMeasures");
        show(CORE + "StatisticalProcessor", null,
                Action.of("rms", json("{'input':[0.5,-1.2,2.1,-0.4]}")),
                Action.of("crestFactor", json("{'input':[0.5,-1.2,2.1,-0.4]}")),
                Action.of("movingMedian", json("{'input':[1,9,2,3,8,4],'window':3}")));
        System.out.println("\nStandard scaling");
        show("com.merlab.signals.preprocessing.StandardScaler", "{}",
                Action.of("fit", json("{'signals':[[1,200],[2,300],[3,700]]}")),
                Action.of("transform", json("{'signals':[[1,200],[2,300],[3,700]]}")));
        System.out.println("\nPipeline");
        show(CORE + "SignalPipelineFacade", "{'provider':{'class':'SignalGenerator'},'signalStack':[],'doStats':true,"
                + "'doFeatures':false}", Action.of("addSignal", json("{'signal':[10,20,30,40]}")),
                Action.of("normalizeLastSignal", null), Action.of("statsLastSignal", null));
    }

    private static void show(String algorithm, String params, Action... actions) {
        AlgorithmOutcome outcome = MERLAB_CORE.runAlgorithm(
                new AlgorithmRun(algorithm, null, json(params), List.of(actions)));
        outcome.results().forEach(result -> System.out.printf("  %-28s %s%n", result.name(), result.value()));
        outcome.state().forEach((name, value) -> System.out.printf("  %-28s %s%n", name, value));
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
