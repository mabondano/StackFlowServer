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

import com.merlab.signals.miniserver.AlgorithmCatalog;
import com.merlab.signals.rpn.RPNOperation;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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

    /** Categories of the catalog whose classes draw, store or open a port. */
    private static final Set<String> OUTSIDE = Set.of("plot", "persistence", "miniserver");

    /** They also do something outside the stack: store. On the server, plot does not draw (DA-010). */
    private static final Set<String> SIDE_EFFECTS = Set.of("save");

    private final Map<String, OperationDescriptor> operations = new LinkedHashMap<>();

    public MerLabCoreAdapter() {
        ServerOperations.engine((title, signal) -> { }).listOperations().stream().map(MerLabCoreAdapter::describe)
                .forEach(operation -> operations.put(operation.token(), operation));
    }

    @Override
    public List<OperationDescriptor> listRpnOperations() {
        return List.copyOf(operations.values());
    }

    /** A demo of the catalog has an example class; everything else is a class of the library. */
    @Override
    public List<OperationDescriptor> listAlgorithms() {
        return AlgorithmCatalog.defaultCatalog().list().stream().filter(entry -> entry.exampleClass().isBlank())
                .map(entry -> new OperationDescriptor(entry.id(), entry.displayName(), entry.category(), 0,
                        entry.description(), null, OperationSource.MERLABCORE_ALGORITHM, OUTSIDE.contains(entry.category())))
                .toList();
    }

    @Override
    public List<StackElement> applyRpn(String token, List<StackElement> stack) {
        OperationDescriptor operation = operations.get(token);
        if (operation == null) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("token", "there is no operation " + token)));
        }
        int rest = Math.max(0, stack.size() - operation.arity());
        try {
            List<StackElement> result = new ArrayList<>(stack.subList(0, rest));
            result.addAll(calculate(List.of(token), stack.subList(rest, stack.size()), Map.of()).stack());
            return result;
        } catch (RpnCalculation.Problem ex) {
            throw new ConflictException(token + ": " + ex.reason());
        }
    }

    @Override
    public RpnResult evaluate(List<String> tokens, List<StackElement> inputs, Map<String, StackElement> variables) {
        try {
            return calculate(tokens, inputs, variables);
        } catch (RpnCalculation.Problem ex) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("expression", ex.getMessage())));
        }
    }

    private static RpnResult calculate(List<String> tokens, List<StackElement> inputs, Map<String, StackElement> variables) {
        return QuietConsole.quietly(() -> {
            RpnCalculation calculation = new RpnCalculation(inputs);
            calculation.run(tokens, variables);
            return calculation.result();
        });
    }

    @Override
    public EngineHealth health() {
        return EngineHealth.of(ENGINE, works() ? HealthState.UP : HealthState.DOWN);
    }

    /** The mean of 1, 2 and 3, calculated by MerLabCore, is 2. */
    private boolean works() {
        try {
            return List.of(StackElement.scalar(2))
                    .equals(applyRpn("mean", List.of(StackElement.signal(List.of(1.0, 2.0, 3.0)))));
        } catch (RuntimeException | LinkageError ex) {
            LOG.log(Level.WARNING, "MerLabCore does not work", ex);
            return false;
        }
    }

    private static OperationDescriptor describe(RPNOperation operation) {
        String token = operation.getName();
        return new OperationDescriptor(token, token, operation.getCategory(),
                operation.arity(), operation.getDescription(), operation.getExample(), OperationSource.MERLABCORE_RPN,
                SIDE_EFFECTS.contains(token));
    }
}
