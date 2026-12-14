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
package com.merlab.stackflow.rpn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.SignalStore;
import com.merlab.stackflow.ports.StoredData;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link RPNStackServiceBean} with a pretended MerLabCore and a clock that the test moves. */
class RPNStackServiceBeanTest {

    private static final StackElement ONE = StackElement.scalar(1);
    private static final StackElement TWO = StackElement.scalar(2);
    private static final StackElement STORED = StackElement.ofRef(ElementType.SIGNAL, "signal:12");
    private static final StackElement MISSING = StackElement.ofRef(ElementType.SIGNAL, "signal:99");
    private static final StackElement LOADED = new StackElement(ElementType.SIGNAL, null, List.of(1.0, 2.0),
            Map.of("name", "ramp"));

    private final MerLabCorePort merLabCore = mock(MerLabCorePort.class);
    private final SignalStore signals = mock(SignalStore.class);
    private final StoredData stored = mock(StoredData.class);
    private final StackLimitsBean limits = mock(StackLimitsBean.class);
    private final Clock clock = mock(Clock.class);
    private final RPNStackService service = new RPNStackServiceBean(merLabCore, signals, stored, limits, clock);

    @BeforeEach
    void storedData() {
        when(stored.load("ana", "signal:12")).thenReturn(LOADED);
        when(stored.load("ana", "signal:99")).thenThrow(new NotFoundException("Signal not found: 99"));
    }

    @BeforeEach
    void prepare() {
        OperationDescriptor mean = mock(OperationDescriptor.class);
        when(mean.token()).thenReturn("mean");
        when(merLabCore.listRpnOperations()).thenReturn(List.of(mean));
        when(limits.sessionTtl()).thenReturn(Duration.ofMinutes(30));
        when(limits.sessionsPerUser()).thenReturn(2);
        when(limits.maxDepth()).thenReturn(3);
        at("10:00");
    }

    private static Instant time(String time) {
        return Instant.parse("2026-12-11T" + time + ":00Z");
    }

    private void at(String time) {
        when(clock.instant()).thenReturn(time(time));
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    @Test
    void evaluateSplitsTheExpression() {
        RpnResult result = new RpnResult(List.of(TWO), List.of());
        when(merLabCore.evaluate(eq(List.of("'My title'", "a", "plot")), eq(List.of(ONE)), eq(Map.of("a", TWO)), any()))
                .thenReturn(result);
        assertSame(result, service.evaluate("ana", "'My title' a plot", List.of(ONE), Map.of("a", TWO)));
        verify(signals, never()).together(any());
    }

    /** Only then the calculation needs a transaction. */
    @Test
    void saveIsAllOrNothing() {
        RpnResult result = new RpnResult(List.of(TWO), List.of(), List.of("signal:1"));
        when(signals.<RpnResult>together(any())).thenReturn(result);
        assertSame(result, service.evaluate("ana", "a save", List.of(), Map.of("a", TWO)));
        verify(merLabCore, never()).evaluate(any(), any(), any(), any());
    }

    @Test
    void evaluateRefusesWhatCannotWork() {
        assertEquals("expression", assertThrows(ValidationFailedException.class,
                () -> service.evaluate("ana", "'open", List.of(), Map.of())).details().get(0).field());
        for (String name : List.of("mean", "pad", "true", "NaN")) {
            assertEquals("variables", assertThrows(ValidationFailedException.class,
                    () -> service.evaluate("ana", "a", List.of(), Map.of(name, ONE))).details().get(0).field());
        }
        assertThrows(NotFoundException.class, () -> service.evaluate("ana", "mean", List.of(MISSING), Map.of()));
        assertThrows(NotFoundException.class, () -> service.evaluate("ana", "a", List.of(), Map.of("a", MISSING)));
        verify(merLabCore, never()).evaluate(any(), any(), any(), any());
    }

    @Test
    void storedDataIsLoadedBeforeTheCalculation() {
        RpnResult result = new RpnResult(List.of(TWO), List.of());
        when(merLabCore.evaluate(eq(List.of("mean")), eq(List.of(LOADED)), eq(Map.of()), any())).thenReturn(result);
        assertSame(result, service.evaluate("ana", "mean", List.of(STORED), Map.of()));
        when(merLabCore.evaluate(eq(List.of("a")), eq(List.of()), eq(Map.of("a", LOADED)), any())).thenReturn(result);
        assertSame(result, service.evaluate("ana", "a", List.of(), Map.of("a", STORED)));
        String id = service.createSession("ana").id();
        assertEquals(List.of(LOADED), service.push("ana", id, List.of(STORED)).elements());
    }

    private static OperationDescriptor operation(String token, OperationSource source) {
        return new OperationDescriptor(token, token, "c", 1, null, null, source, false);
    }

    @Test
    void executeRunsOneOperation() {
        OperationDescriptor mean = operation("mean", OperationSource.MERLABCORE_RPN);
        when(merLabCore.applyRpn(eq("mean"), eq(List.of(ONE)), eq(Map.of()), any())).thenReturn(List.of(TWO));
        assertEquals(List.of(TWO), service.execute("ana", mean, List.of(ONE), Map.of()));
        assertEquals("mean needs 1 input, not 2", assertThrows(ValidationFailedException.class,
                () -> service.execute("ana", mean, List.of(ONE, TWO), Map.of())).details().get(0).message());
        assertThrows(NotFoundException.class, () -> service.execute("ana", mean, List.of(MISSING), Map.of()));
        when(merLabCore.applyRpn(eq("mean"), eq(List.of(LOADED)), eq(Map.of()), any())).thenReturn(List.of(ONE));
        assertEquals(List.of(ONE), service.execute("ana", mean, List.of(STORED), Map.of()));
        assertThrows(CapabilityNotSupportedException.class,
                () -> service.execute("ana", operation("x.KMeans", OperationSource.MERLABCORE_ALGORITHM), List.of(ONE), Map.of()));

        when(merLabCore.applyRpn(eq("mean"), eq(List.of(TWO)), eq(Map.of()), any()))
                .thenThrow(new ConflictException("mean: no"));
        assertEquals("inputs", assertThrows(ValidationFailedException.class,
                () -> service.execute("ana", mean, List.of(TWO), Map.of())).details().get(0).field());
        when(merLabCore.applyRpn(eq("save"), eq(List.of(TWO)), eq(Map.of()), any()))
                .thenThrow(new CapabilityNotSupportedException("no database"));
        assertThrows(CapabilityNotSupportedException.class,
                () -> service.execute("ana", operation("save", OperationSource.MERLABCORE_RPN), List.of(TWO), Map.of()));
    }

    @Test
    void theLifeOfASession() {
        StackState empty = service.createSession("ana");
        assertEquals(new StackState(empty.id(), 3, List.of(), time("10:30")), empty);
        assertEquals(List.of(ONE, TWO), service.push("ana", empty.id(), List.of(ONE, TWO)).elements());
        when(merLabCore.applyRpn(eq("+"), eq(List.of(ONE, TWO)), eq(Map.of()), any()))
                .thenReturn(List.of(StackElement.scalar(3)));
        assertEquals(StackElement.scalar(3), service.apply("ana", empty.id(), "+", Map.of()).top());
        assertEquals(List.of(), service.pop("ana", empty.id()).elements());
        assertThrows(ConflictException.class, () -> service.pop("ana", empty.id()));
        service.deleteSession("ana", empty.id());
        assertThrows(NotFoundException.class, () -> service.get("ana", empty.id()));
    }

    @Test
    void aFailedCallLeavesTheStackAsItWas() {
        String id = service.createSession("ana").id();
        service.push("ana", id, List.of(ONE, TWO));
        when(merLabCore.applyRpn(any(), any(), any(), any())).thenThrow(new ConflictException("no"));
        assertThrows(ConflictException.class, () -> service.apply("ana", id, "norm", Map.of()));
        assertThrows(ConflictException.class, () -> service.push("ana", id, List.of(ONE, ONE)));
        assertThrows(NotFoundException.class, () -> service.push("ana", id, List.of(ONE, MISSING)));
        assertEquals(List.of(ONE, TWO), service.get("ana", id).elements());
    }

    @Test
    void aSessionBelongsToItsUser() {
        String id = service.createSession("ana").id();
        assertThrows(NotFoundException.class, () -> service.get("ben", id));
        assertThrows(NotFoundException.class, () -> service.push("ben", id, List.of(ONE)));
        assertThrows(NotFoundException.class, () -> service.deleteSession("ben", id));
        assertEquals(List.of(), service.get("ana", id).elements());
    }

    @Test
    void aSessionEndsWhenNobodyUsesIt() {
        String id = service.createSession("ana").id();
        at("10:20");
        assertEquals(time("10:50"), service.get("ana", id).expiresAt(), "every call starts the time again");
        at("10:49");
        service.get("ana", id);
        at("11:19");
        assertThrows(NotFoundException.class, () -> service.get("ana", id));
    }

    @Test
    void everyUserHasALimit() {
        String first = service.createSession("ana").id();
        service.createSession("ana");
        assertThrows(ConflictException.class, () -> service.createSession("ana"));
        service.createSession("ben");
        service.deleteSession("ana", first);
        service.createSession("ana");
        assertThrows(ConflictException.class, () -> service.createSession("ana"));
        at("10:30");
        service.createSession("ana"); // the old ones have expired
    }
}
