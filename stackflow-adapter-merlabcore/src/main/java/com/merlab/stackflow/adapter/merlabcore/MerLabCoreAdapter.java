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

import com.merlab.signals.core.Signal;
import com.merlab.signals.rpn.RPNEngine;
import com.merlab.signals.rpn.RPNOperation;
import com.merlab.signals.rpn.RPNOperationProfiles;
import com.merlab.signals.rpn.RPNStack;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.ports.MerLabCorePort;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@link MerLabCorePort} with the real MerLabCore (E1.5). Plain Java (R3); {@link MerLabCoreProducer} makes it a bean.
 */
public final class MerLabCoreAdapter implements MerLabCorePort {

    private static final Logger LOG = Logger.getLogger(MerLabCoreAdapter.class.getName());

    /** They also do something outside the stack: draw, store. */
    private static final Set<String> SIDE_EFFECTS = Set.of("plot", "save");

    /** Operations whose own example is incomplete (E1.3): how to write them here. */
    private static final Map<String, String> EXAMPLES = Map.of(
            "scale", "sig1 2.0 false scale",
            "acor", "sig1 1 acor",
            "lqr", "sig1 0.5 lqr",
            "gsin", "gsin");

    /** {@code lqr} says it takes one argument, but reads two: signal and threshold (E1.3). */
    private static final Map<String, Integer> ARITIES = Map.of("lqr", 2);

    private final RPNEngine engine = new RPNEngine();
    private final List<OperationDescriptor> operations;

    public MerLabCoreAdapter() {
        RPNOperationProfiles.registerGeneral(engine);
        operations = engine.listOperations().stream().map(MerLabCoreAdapter::describe).toList();
    }

    @Override
    public List<OperationDescriptor> listRpnOperations() {
        return operations;
    }

    @Override
    public EngineHealth health() {
        return EngineHealth.of(ENGINE, works() ? HealthState.UP : HealthState.DOWN);
    }

    /** The mean of 1, 2 and 3, calculated by MerLabCore, is 2. */
    private boolean works() {
        try {
            RPNStack stack = new RPNStack();
            stack.push(new Signal(List.of(1.0, 2.0, 3.0)));
            return Double.valueOf(2.0).equals(engine.execute("mean", stack));
        } catch (RuntimeException | LinkageError ex) {
            LOG.log(Level.WARNING, "MerLabCore does not work", ex);
            return false;
        }
    }

    private static OperationDescriptor describe(RPNOperation operation) {
        String token = operation.getName();
        return new OperationDescriptor(token, token, operation.getCategory(),
                ARITIES.getOrDefault(token, operation.arity()), operation.getDescription(),
                EXAMPLES.getOrDefault(token, operation.getExample()), OperationSource.MERLABCORE_RPN,
                SIDE_EFFECTS.contains(token));
    }
}
