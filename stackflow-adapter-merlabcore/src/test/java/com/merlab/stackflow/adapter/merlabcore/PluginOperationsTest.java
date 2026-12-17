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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmDatabase;
import com.merlab.stackflow.adapter.merlabcore.algorithm.ServerAccess;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.plugin.PluginImporter;
import com.merlab.stackflow.plugin.PluginOperation;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.OperationExtensions;
import com.merlab.stackflow.ports.PluginExtensions;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

/** Operations of plugins between those of MerLabCore (L1.4). */
class PluginOperationsTest {

    private static final StackElement SIGNAL = StackElement.signal(List.of(1.0, 2.0, 3.0));

    private final List<PluginOperation> operations = new ArrayList<>(List.of(
            operation("t.both", 2, input -> List.of(input.get(1), input.get(0))),
            operation("t.none", 1, input -> List.of()),
            operation("t.no", 1, input -> {
                throw new IllegalArgumentException("not this one");
            }),
            operation("t.bug", 1, input -> List.of(input.get(7))),
            operation("t.ref", 1, input -> List.of(StackElement.ofRef(ElementType.SIGNAL, "signal:1")))));

    private final MerLabCorePort merLabCore = new MerLabCoreAdapter(new ServerAccess(() -> Path.of("target"), () -> "",
            () -> new AlgorithmDatabase("", "", "", false), () -> false), OperationExtensions.of(new PluginExtensions() {
                @Override
                public List<PluginOperation> operations() {
                    return operations;
                }

                @Override
                public List<PluginImporter> importers() {
                    return List.of();
                }
            }));

    private static PluginOperation operation(String token, int arity,
            Function<List<StackElement>, List<StackElement>> calculation) {
        return new PluginOperation(token, token, "Test", arity, null, null, calculation);
    }

    private List<StackElement> evaluate(String expression) {
        return merLabCore.evaluate(List.of(expression.split(" ")), List.of(), Map.of("a", SIGNAL)).stack();
    }

    private String problem(String expression) {
        return assertThrows(ValidationFailedException.class, () -> evaluate(expression)).details().get(0).message();
    }

    @Test
    void theyWorkBetweenThoseOfMerLabCore() {
        assertEquals(List.of(StackElement.scalar(2), SIGNAL), evaluate("a a mean t.both"));
        assertEquals(List.of(StackElement.scalar(3)), evaluate("a a 5 t.both t.none t.none max"));
        assertEquals(List.of(SIGNAL, StackElement.scalar(7), SIGNAL),
                merLabCore.applyRpn("t.both", List.of(SIGNAL, SIGNAL, StackElement.scalar(7))), "the rest stays");
    }

    @Test
    void theyAreInTheListWhileTheyAreThere() {
        int all = merLabCore.listRpnOperations().size();
        assertEquals(5,
                merLabCore.listRpnOperations().stream().filter(one -> one.source() == OperationSource.PLUGIN).count());
        operations.clear();
        assertEquals(all - 5, merLabCore.listRpnOperations().size());
        assertEquals("Token 2, t.none is no operation, variable or number", problem("a t.none"));
    }

    @Test
    void theirProblemsAreSaid() {
        Logger log = Logger.getLogger(RpnCalculation.class.getName());
        log.setLevel(Level.OFF);
        try {
            assertEquals("Token 2, t.no: not this one", problem("a t.no"));
            assertEquals("Token 2, t.both: needs 2 elements, the stack has 1", problem("a t.both"));
            assertThrows(ConflictException.class, () -> merLabCore.applyRpn("t.both", List.of(SIGNAL)));
            assertThrows(ValidationFailedException.class, () -> merLabCore.applyRpn("t.none", List.of(SIGNAL),
                    Map.of("alignment", "PAD_WITH_ZEROS"), MerLabCorePort.NOWHERE));
            assertTrue(assertThrows(UnprocessableResultException.class, () -> evaluate("a t.bug")).getMessage()
                    .endsWith("IndexOutOfBoundsException"));
            assertThrows(UnprocessableResultException.class, () -> evaluate("a t.ref"));
        } finally {
            log.setLevel(null);
        }
    }
}
