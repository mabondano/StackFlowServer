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
package com.merlab.stackflow.host;

import static com.merlab.stackflow.host.DirectAlgorithms.results;
import static com.merlab.stackflow.host.DirectAlgorithms.signal;

import com.merlab.signals.ml.AttentionNetworkProcessor;
import com.merlab.signals.ml.DecoderTransformerProcessor;
import com.merlab.signals.ml.EncoderDecoderTransformerProcessor;
import com.merlab.signals.ml.EncoderTransformerProcessor;
import com.merlab.signals.ml.LongformerProcessor;
import com.merlab.signals.ml.MixtureOfExpertsProcessor;
import com.merlab.signals.ml.MoETransformerProcessor;
import com.merlab.signals.ml.PerceiverIOProcessor;
import com.merlab.signals.ml.PerceiverProcessor;
import com.merlab.signals.ml.PerformerProcessor;
import com.merlab.signals.ml.ReformerProcessor;
import com.merlab.signals.ml.SelfAttentionProcessor;
import com.merlab.signals.ml.TrainableMixtureOfExpertsProcessor;
import com.merlab.signals.ml.TrainableMixtureOfExpertsTrainer;
import com.merlab.signals.ml.TransformerProcessor;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with attention and Transformers (E17). */
final class DirectAttention {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.SelfAttentionProcessor",
            "com.merlab.signals.ml.AttentionNetworkProcessor",
            "com.merlab.signals.ml.TransformerProcessor",
            "com.merlab.signals.ml.EncoderTransformerProcessor",
            "com.merlab.signals.ml.DecoderTransformerProcessor",
            "com.merlab.signals.ml.EncoderDecoderTransformerProcessor",
            "com.merlab.signals.ml.LongformerProcessor",
            "com.merlab.signals.ml.ReformerProcessor",
            "com.merlab.signals.ml.PerformerProcessor",
            "com.merlab.signals.ml.PerceiverProcessor",
            "com.merlab.signals.ml.PerceiverIOProcessor");

    private DirectAttention() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E17.1
        calls.put("com.merlab.signals.ml.SelfAttentionProcessor", () -> {
            SelfAttentionProcessor model = new SelfAttentionProcessor(1);
            return results(model.apply(signal(1, 2, 3, 10)), model.apply(List.of(signal(1, 0, 0), signal(0, 5, 0))),
                    model.getTemperature());
        });
        // E17.2
        calls.put("com.merlab.signals.ml.AttentionNetworkProcessor", () -> {
            AttentionNetworkProcessor model = new AttentionNetworkProcessor(new double[] {0.5, 1, 4});
            return results(model.apply(signal(1, 2, 3, 10)), model.apply(List.of(signal(1, 0, 0), signal(0, 5, 0))),
                    model.headCount());
        });
        // E17.3
        calls.put("com.merlab.signals.ml.TransformerProcessor", () -> {
            TransformerProcessor model = new TransformerProcessor(1, 0.5, 0);
            return results(model.apply(signal(1, 2, 3, 10)), model.apply(List.of(signal(1, 0, 0), signal(0, 5, 0))),
                    model.temperature(),
                    model.feedForwardScale());
        });
        // E17.4
        calls.put("com.merlab.signals.ml.EncoderTransformerProcessor", () -> {
            EncoderTransformerProcessor model = new EncoderTransformerProcessor(List.of(new TransformerProcessor(1, 0.5, 0),
                    new TransformerProcessor(2, 1, 0.1)));
            return results(model.encode(signal(1, 2, 3, 10)), model.encode(List.of(signal(1, 0, 0), signal(0, 5, 0))),
                    model.depth());
        });
        // E17.5
        calls.put("com.merlab.signals.ml.DecoderTransformerProcessor", () -> {
            DecoderTransformerProcessor model = new DecoderTransformerProcessor(1, 0.5, 0);
            return results(model.apply(signal(1, 2, 3, 10)), model.apply(List.of(signal(1, 0, 0), signal(0, 5, 0))));
        });
        // E17.6
        calls.put("com.merlab.signals.ml.EncoderDecoderTransformerProcessor", () -> {
            EncoderDecoderTransformerProcessor model = new EncoderDecoderTransformerProcessor(
                    new EncoderTransformerProcessor(List.of(new TransformerProcessor(1, 0.5, 0))),
                    new DecoderTransformerProcessor(1, 0.5, 0));
            return results(model.decode(signal(1, 2, 3, 10), signal(1, 2)), model.decode(List.of(signal(1, 2), signal(0, 5)),
                    List.of(signal(1), signal(2))), model.encoderDepth());
        });
        // E17.7
        calls.put("com.merlab.signals.ml.LongformerProcessor", () -> {
            LongformerProcessor model = new LongformerProcessor(1, 1, Set.of(0));
            return results(model.apply(signal(1, 2, 3, 10, 4, 5)), model.windowRadius(),
                    List.copyOf(model.globalPositions()));
        });
        // E17.8
        calls.put("com.merlab.signals.ml.ReformerProcessor", () -> {
            ReformerProcessor model = new ReformerProcessor(2, 1);
            return results(model.apply(signal(1, 2, 3, 10, -4, -5)), model.bucketCount());
        });
        // E17.9
        calls.put("com.merlab.signals.ml.PerformerProcessor", () -> {
            PerformerProcessor model = new PerformerProcessor(1);
            return results(model.apply(signal(1, 2, 3, 10)), model.featureDimension());
        });
        // E17.10
        calls.put("com.merlab.signals.ml.PerceiverProcessor", () -> {
            PerceiverProcessor model = new PerceiverProcessor(2, 1);
            return results(model.encode(signal(1, 2, 3, 10, 4, 5)), model.latentCount());
        });
        // E17.11
        calls.put("com.merlab.signals.ml.PerceiverIOProcessor", () -> {
            PerceiverIOProcessor model = new PerceiverIOProcessor(new PerceiverProcessor(2, 1), 3, 1);
            return results(model.decode(signal(1, 2, 3, 10, 4, 5)), model.queryCount());
        });
    }
}
