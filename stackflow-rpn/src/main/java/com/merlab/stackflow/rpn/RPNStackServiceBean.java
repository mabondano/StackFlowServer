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

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.monitor.MetricSource;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.SignalStore;
import com.merlab.stackflow.ports.StoredData;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * {@link RPNStackService} (E2.4). The sessions live only in the memory: a restart of the server ends them all. Calls to
 * the same session wait for each other; different sessions calculate at the same time.
 */
@ApplicationScoped
public class RPNStackServiceBean implements RPNStackService, MetricSource {

    /** Words of an expression that are no operations, so no variable can have these names. */
    private static final Set<String> RESERVED = Set.of("pad", "true", "false", "NaN", "Infinity");

    /** The operation that stores a signal. */
    private static final String SAVE = "save";

    private final MerLabCorePort merLabCore;
    private final SignalStore signals;
    private final StoredData stored;
    private final StackLimitsBean limits;
    private final Clock clock;
    private final Map<String, Entry> sessions = new ConcurrentHashMap<>();

    @Inject
    public RPNStackServiceBean(MerLabCorePort merLabCore, SignalStore signals, StoredData stored,
            StackLimitsBean limits) {
        this(merLabCore, signals, stored, limits, Clock.systemUTC());
    }

    RPNStackServiceBean(MerLabCorePort merLabCore, SignalStore signals, StoredData stored, StackLimitsBean limits,
            Clock clock) {
        this.merLabCore = merLabCore;
        this.signals = signals;
        this.stored = stored;
        this.limits = limits;
        this.clock = clock;
    }

    private static final class Entry {

        private final String owner;
        private final StackSession stack;
        private volatile Instant expiresAt;

        private Entry(String owner, StackSession stack, Instant expiresAt) {
            this.owner = owner;
            this.stack = stack;
            this.expiresAt = expiresAt;
        }
    }

    @Override
    public RpnResult evaluate(String username, String expression, List<StackElement> given,
            Map<String, StackElement> named) {
        List<StackElement> inputs = load(username, given);
        Map<String, StackElement> variables = new LinkedHashMap<>();
        named.forEach((name, element) -> variables.put(name, load(username, element)));
        Set<String> taken = merLabCore.listRpnOperations().stream().map(OperationDescriptor::token).collect(Collectors.toSet());
        for (String name : variables.keySet()) {
            if (taken.contains(name) || RESERVED.contains(name)) {
                throw invalid("variables", name + " already means something in an expression; choose another name");
            }
        }
        List<String> tokens = tokens(expression);
        Supplier<RpnResult> calculation = () -> merLabCore.evaluate(tokens, inputs, variables, save(username));
        return tokens.contains(SAVE) ? signals.together(calculation) : calculation.get();
    }

    private static List<String> tokens(String expression) {
        try {
            return RpnExpression.tokens(expression);
        } catch (IllegalArgumentException e) {
            throw invalid("expression", e.getMessage());
        }
    }

    private Function<StackElement, String> save(String username) {
        return signal -> signals.save(username, signal);
    }

    @Override
    public List<StackElement> execute(String username, OperationDescriptor operation, List<StackElement> given,
            Map<String, Object> options) {
        if (operation.source() == OperationSource.MERLABCORE_ALGORITHM) {
            throw new CapabilityNotSupportedException(
                    operation.token() + " is an algorithm; run it with POST /ml/algorithms/{id}/runs");
        }
        List<StackElement> inputs = load(username, given);
        int arity = operation.arity();
        if (inputs.size() != arity) {
            throw invalid("inputs", operation.token() + " needs " + arity + (arity == 1 ? " input" : " inputs") + ", not "
                    + inputs.size());
        }
        try {
            return merLabCore.applyRpn(operation.token(), inputs, options, save(username));
        } catch (CapabilityNotSupportedException e) {
            throw e;
        } catch (ConflictException e) {
            throw invalid("inputs", e.getMessage()); // the stack came with the request
        }
    }

    @Override
    public synchronized StackState createSession(String username) {
        removeExpired();
        int most = limits.sessionsPerUser();
        if (sessions.values().stream().filter(entry -> entry.owner.equals(username)).count() >= most) {
            throw new ConflictException("You have " + most + " stack sessions, the most allowed; delete one first");
        }
        StackSession stack = new StackSession(UUID.randomUUID().toString(), limits.maxDepth(), MerLabCorePort.MAX_VALUES);
        Entry entry = new Entry(username, stack, expiry());
        sessions.put(stack.id(), entry);
        return state(entry);
    }

    @Override
    public StackState get(String username, String id) {
        return use(username, id, stack -> { });
    }

    @Override
    public StackState push(String username, String id, List<StackElement> elements) {
        List<StackElement> values = load(username, elements);
        return use(username, id, stack -> stack.push(values));
    }

    @Override
    public StackState pop(String username, String id) {
        return use(username, id, StackSession::pop);
    }

    @Override
    public StackState apply(String username, String id, String token, Map<String, Object> options) {
        return use(username, id,
                stack -> stack.replace(merLabCore.applyRpn(token, stack.snapshot(), options, save(username))));
    }

    @Override
    public void deleteSession(String username, String id) {
        find(username, id);
        sessions.remove(id);
    }

    private StackState use(String username, String id, Consumer<StackSession> work) {
        Entry entry = find(username, id);
        synchronized (entry) {
            entry.expiresAt = expiry();
            work.accept(entry.stack);
            entry.expiresAt = expiry();
            return state(entry);
        }
    }

    private Entry find(String username, String id) {
        removeExpired();
        Entry entry = sessions.get(id);
        if (entry == null || !entry.owner.equals(username)) {
            throw new NotFoundException("Stack session not found: " + id);
        }
        return entry;
    }

    @Override
    public Map<String, Double> metrics() {
        removeExpired();
        return Map.of("stack.sessions", (double) sessions.size());
    }

    private void removeExpired() {
        Instant now = clock.instant();
        sessions.values().removeIf(entry -> !entry.expiresAt.isAfter(now));
    }

    private Instant expiry() {
        return clock.instant().plus(limits.sessionTtl());
    }

    private static StackState state(Entry entry) {
        return new StackState(entry.stack.id(), entry.stack.maxDepth(), entry.stack.snapshot(), entry.expiresAt);
    }

    /** The elements with every reference, such as {@code signal:12}, replaced by its values (DoD of group F). */
    private List<StackElement> load(String username, List<StackElement> elements) {
        return elements.stream().map(element -> load(username, element)).toList();
    }

    private StackElement load(String username, StackElement element) {
        if (!element.isReference()) {
            return element;
        }
        return stored.load(username, element.ref()); // its own type: a saved vector comes back as a signal
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
