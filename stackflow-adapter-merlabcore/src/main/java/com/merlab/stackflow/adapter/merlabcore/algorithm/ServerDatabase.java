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
import com.merlab.signals.persistence.DatabaseManager;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.ArrayList;
import java.util.List;

/**
 * The {@link DatabaseManager} that the algorithms get on the server: its tables are the ones of MerLabCore, but a signal is
 * stored by StackFlow, with its owner (E6.7). The original puts all signals into one table and hides every error
 * (ACOMODO_MERLABCORE, P5).
 */
final class ServerDatabase extends DatabaseManager {

    private final List<StackElement> signals = new ArrayList<>();

    ServerDatabase(String url, String user, String password) {
        super(url, user, password);
    }

    @Override
    public void saveSignal(Signal signal) {
        signals.add(StackElement.signal(List.copyOf(signal.getValues())));
    }

    /** What it was asked to save, in that order. Not public: it is no state of the algorithm. */
    List<StackElement> signals() {
        return signals;
    }
}
