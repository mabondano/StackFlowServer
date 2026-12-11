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
package com.merlab.stackflow.adapter.jakarta.stack;

import com.merlab.stackflow.contract.stack.RpnResultDTO;
import com.merlab.stackflow.contract.stack.StackApplyDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import com.merlab.stackflow.contract.stack.StackSessionDTO;
import com.merlab.stackflow.contract.stack.StackSnapshotDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.rpn.StackState;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** {@code /stack} (E2.5): DTOs → {@code domain.stack} and back. Pure Java (R8). */
public final class StackMapper {

    private StackMapper() {
    }

    /**
     * @param field    name of the list in the request, for the message
     * @param elements already validated; {@code null} is an empty list
     * @throws ValidationFailedException (400) if a value does not fit its type
     */
    public static List<StackElement> toElements(String field, List<StackElementDTO> elements) {
        List<StackElement> result = new ArrayList<>();
        if (elements != null) {
            for (StackElementDTO element : elements) {
                result.add(toElement(field + "[" + result.size() + "]", element));
            }
        }
        return result;
    }

    /** @throws ValidationFailedException (400) if a value does not fit its type */
    public static Map<String, StackElement> toVariables(Map<String, StackElementDTO> variables) {
        Map<String, StackElement> result = new LinkedHashMap<>();
        if (variables != null) {
            variables.forEach((name, element) -> result.put(name, toElement("variables." + name, element)));
        }
        return result;
    }

    /** @throws ValidationFailedException (400) if there are options */
    public static String toToken(StackApplyDTO body) {
        refuseOptions(body.token(), body.params());
        return body.token();
    }

    /** @throws ValidationFailedException (400) if there are options: no operation of MerLabCore has some */
    public static void refuseOptions(String token, Map<String, Object> params) {
        if (params != null && !params.isEmpty()) {
            throw invalid("params", token + " has no options; it takes all its arguments from the stack");
        }
    }

    public static RpnResultDTO toDTO(RpnResult result) {
        return new RpnResultDTO(toDTOs(result.stack()), result.plots().isEmpty() ? null : toDTOs(result.plots()));
    }

    public static StackSessionDTO toDTO(StackState state) {
        return new StackSessionDTO(state.id(), state.elements().size(), state.maxDepth(),
                state.top() == null ? null : toDTO(state.top()), state.expiresAt().toString());
    }

    public static StackSnapshotDTO toSnapshotDTO(StackState state, Instant takenAt) {
        return new StackSnapshotDTO(state.id(), toDTOs(state.elements()), takenAt.toString());
    }

    private static StackElement toElement(String field, StackElementDTO element) {
        try {
            return new StackElement(ElementType.valueOf(element.type()), element.ref(), element.value(), element.meta());
        } catch (IllegalArgumentException e) {
            throw invalid(field + ".value", element.type() + ": " + e.getMessage());
        }
    }

    public static List<StackElementDTO> toDTOs(List<StackElement> elements) {
        return elements.stream().map(StackMapper::toDTO).toList();
    }

    private static StackElementDTO toDTO(StackElement element) {
        return new StackElementDTO(element.type().name(), element.ref(), element.value(),
                element.meta().isEmpty() ? null : element.meta());
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
