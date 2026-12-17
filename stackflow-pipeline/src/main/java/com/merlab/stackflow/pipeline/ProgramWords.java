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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.pipeline.ConfigNames;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.rpn.RpnExpression;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/** What the words of an RPN step mean (GSM2.1): an operation, a name of the configuration or a value. Plain Java. */
final class ProgramWords {

    /** Words of an expression that are neither operations nor names. */
    private static final Set<String> RESERVED = Set.of("pad", "true", "false", "NaN", "Infinity");

    private final Supplier<List<OperationDescriptor>> operations;

    /** @param operations every operation of the stack; asked each time, because plugins come and go (L1.4) */
    ProgramWords(Supplier<List<OperationDescriptor>> operations) {
        this.operations = operations;
    }

    /** @throws ValidationFailedException (400) with the detail {@code operation} if a quote is not closed */
    static List<String> tokens(PipelineStep step) {
        try {
            return RpnExpression.tokens(step.operation());
        } catch (IllegalArgumentException e) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("operation", e.getMessage())));
        }
    }

    boolean isOperation(String token) {
        return find(token).isPresent();
    }

    /** How many elements the operation takes from the stack. */
    int arity(String operation) {
        return find(operation).orElseThrow().arity();
    }

    private Optional<OperationDescriptor> find(String token) {
        return operations.get().stream().filter(operation -> operation.token().equals(token)).findFirst();
    }

    boolean isReserved(String token) {
        return RESERVED.contains(token);
    }

    /** Whether the configuration must have this word. */
    boolean isConfigName(String token) {
        return !isOperation(token) && !isReserved(token) && ConfigNames.isName(token);
    }
}
