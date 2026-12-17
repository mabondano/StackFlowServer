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
package com.merlab.stackflow.registry;

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.ports.MerLabCorePort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * {@link OperationRegistry} (E3.1). It reads the list of MerLabCore once, at start; the operations of the plugins (L1.4)
 * come and go, so it asks for them each time.
 */
@ApplicationScoped
public class OperationRegistryBean implements OperationRegistry {

    private final MerLabCorePort merLabCore;
    private final Map<String, OperationDescriptor> operations;

    @Inject
    public OperationRegistryBean(MerLabCorePort merLabCore) {
        this.merLabCore = merLabCore;
        Map<String, OperationDescriptor> all = new LinkedHashMap<>();
        Stream.concat(merLabCore.listRpnOperations().stream().filter(operation -> !isAdded(operation)),
                merLabCore.listAlgorithms().stream()).forEach(operation -> {
            if (all.putIfAbsent(operation.token(), operation) != null) {
                throw new IllegalStateException("two operations with the same token: " + operation.token());
            }
        });
        operations = Collections.unmodifiableMap(all);
    }

    @Override
    public OperationDescriptor get(String token) {
        OperationDescriptor operation = operations.get(token);
        return operation != null ? operation : all().filter(other -> other.token().equals(token)).findFirst()
                .orElseThrow(() -> new NotFoundException("Operation not found: " + token));
    }

    @Override
    public List<OperationDescriptor> search(OperationQuery query) {
        return all().filter(query::matches).toList();
    }

    @Override
    public long count(OperationSource source) {
        return all().filter(operation -> operation.source() == source).count();
    }

    /** MerLabCore first, then the plugins. */
    private Stream<OperationDescriptor> all() {
        return Stream.concat(operations.values().stream(),
                merLabCore.listRpnOperations().stream().filter(OperationRegistryBean::isAdded));
    }

    private static boolean isAdded(OperationDescriptor operation) {
        return operation.source() == OperationSource.PLUGIN || operation.source() == OperationSource.MERLYNIX;
    }
}
