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

import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/**
 * RPN calculations with MerLabCore (DISENO_REVISION_3 §5, step E2.4): a whole expression at once, or step by step on a
 * stack that stays in the memory of the server between the calls.
 *
 * <p>A session belongs to the user who has created it and to nobody else; for all others, and after it has expired, it is
 * a {@code NotFoundException} (404). Elements that point to stored data ({@code signal:12}) are a
 * {@code CapabilityNotSupportedException} (409) until the server can load them (F2.3).</p>
 */
public interface RPNStackService {

    /**
     * Calculates an expression without a session.
     *
     * @param inputs    lie on the stack at the beginning, bottom first
     * @param variables values that the expression calls by name
     * @param username  owner of what {@code save} stores; if the expression fails, nothing of it is stored
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if the expression or the name of a variable is
     *         wrong, or an operation cannot work with its arguments
     */
    RpnResult evaluate(String username, String expression, List<StackElement> inputs, Map<String, StackElement> variables);

    /**
     * Runs one operation on its own (E3.3).
     *
     * @param inputs  exactly as many as it takes, the last one on top
     * @param options what a few operations can do differently (E5.2); usually empty
     * @return what it leaves, bottom first
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if it cannot work with the inputs
     * @throws com.merlab.stackflow.domain.error.CapabilityNotSupportedException if it is no RPN operation
     */
    List<StackElement> execute(String username, OperationDescriptor operation, List<StackElement> inputs,
            Map<String, Object> options);

    /** @throws com.merlab.stackflow.domain.error.ConflictException if the user has too many sessions */
    StackState createSession(String username);

    /** Like every other call, it starts the time until the end of the session again. */
    StackState get(String username, String id);

    /** @throws com.merlab.stackflow.domain.error.ConflictException if the stack would become too large */
    StackState push(String username, String id, List<StackElement> elements);

    /** Takes the top element away. @throws com.merlab.stackflow.domain.error.ConflictException if there is none */
    StackState pop(String username, String id);

    /**
     * Runs one operation on the stack. If it fails, the stack stays as it was.
     *
     * @param options as in {@link #execute}
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if there is no such operation or option
     * @throws com.merlab.stackflow.domain.error.ConflictException if it cannot work with what lies on the stack
     */
    StackState apply(String username, String id, String token, Map<String, Object> options);

    void deleteSession(String username, String id);
}
