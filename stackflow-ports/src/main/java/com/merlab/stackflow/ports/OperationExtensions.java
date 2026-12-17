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
package com.merlab.stackflow.ports;

import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.plugin.PluginOperation;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Operations that come and go while the server runs: those of the plugins (L1.4) and the functions of the saved Merlynix
 * programs (N2.4). They work in the same expressions as those of MerLabCore.
 */
public interface OperationExtensions {

    OperationExtensions NONE = new OperationExtensions() {
        @Override
        public List<OperationDescriptor> descriptors() {
            return List.of();
        }

        @Override
        public Added operation(String token) {
            return null;
        }
    };

    /** @param calculation takes {@code arity} values, the last one from the top, and gives those that lie there after it */
    record Added(OperationDescriptor descriptor, Function<List<StackElement>, List<StackElement>> calculation) {
    }

    List<OperationDescriptor> descriptors();

    /** @return {@code null} if there is none */
    Added operation(String token);

    /** Both together; if they have the same token, the one here counts. */
    default OperationExtensions and(OperationExtensions other) {
        OperationExtensions first = this;
        return new OperationExtensions() {
            @Override
            public List<OperationDescriptor> descriptors() {
                return Stream.concat(first.descriptors().stream(), other.descriptors().stream()).toList();
            }

            @Override
            public Added operation(String token) {
                Added operation = first.operation(token);
                return operation != null ? operation : other.operation(token);
            }
        };
    }

    static OperationExtensions of(PluginExtensions plugins) {
        return new OperationExtensions() {
            @Override
            public List<OperationDescriptor> descriptors() {
                return plugins.operations().stream().map(PluginOperation::descriptor).toList();
            }

            @Override
            public Added operation(String token) {
                PluginOperation operation = plugins.operation(token);
                return operation == null ? null : new Added(operation.descriptor(), operation.calculation());
            }
        };
    }
}
