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
package com.merlab.stackflow.application.ml;

import com.merlab.stackflow.ports.TrainedAlgorithm;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Trained models in memory (H2.2, DA-022). If they need more than the limit, the ones that nobody has used for the longest
 * time go; they are trained again when somebody needs them. Two callers never train the same one at the same time.
 * Plain Java.
 */
public class TrainedModelCache {

    private static final class Entry {

        private TrainedAlgorithm model;
        private long bytes;
    }

    /** By the id of the recipe, the one used last at the end. */
    private final Map<Long, Entry> entries = new LinkedHashMap<>(16, 0.75f, true);
    private final LongSupplier maxBytes;

    /** @param maxBytes asked again each time; with 0 nothing is kept */
    public TrainedModelCache(LongSupplier maxBytes) {
        this.maxBytes = maxBytes;
    }

    /**
     * @param training trains it if it is not here; what it throws goes to the caller
     */
    public TrainedAlgorithm get(long recipe, Supplier<TrainedAlgorithm> training) {
        Entry entry;
        synchronized (entries) {
            entry = entries.computeIfAbsent(recipe, id -> new Entry());
        }
        TrainedAlgorithm model;
        synchronized (entry) {
            if (entry.model == null) {
                try {
                    entry.model = training.get();
                    entry.bytes = entry.model.bytes();
                } finally {
                    if (entry.model == null) {
                        synchronized (entries) {
                            entries.remove(recipe, entry);
                        }
                    }
                }
            }
            model = entry.model;
        }
        makeRoom();
        return model;
    }

    /** How many models are here. */
    public int size() {
        synchronized (entries) {
            return entries.size();
        }
    }

    private void makeRoom() {
        long most = maxBytes.getAsLong();
        synchronized (entries) {
            long all = entries.values().stream().mapToLong(entry -> entry.bytes).sum();
            Iterator<Entry> oldest = entries.values().iterator();
            while (all > most && oldest.hasNext()) {
                long bytes = oldest.next().bytes;
                if (bytes > 0) { // 0: it is still being trained
                    all -= bytes;
                    oldest.remove();
                }
            }
        }
    }
}
