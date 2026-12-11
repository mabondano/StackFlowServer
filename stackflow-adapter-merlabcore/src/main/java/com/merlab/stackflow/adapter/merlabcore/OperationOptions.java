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

import com.merlab.signals.experimental.rpn.AddOpSimpleAlternative;
import com.merlab.signals.experimental.rpn.AddPadWithZerosManualAlternative;
import com.merlab.signals.experimental.rpn.MultiplyOpSignalOnlyAlternative;
import com.merlab.signals.math.AlignmentPolicy;
import com.merlab.signals.rpn.BinaryLengthModeOp;
import com.merlab.signals.rpn.RPNOperation;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The options that a few operations of MerLabCore have besides their arguments on the stack (E5.2).
 *
 * @param alignment what {@code + - * /} do with signals of different length; {@code null} for the usual
 *                  {@code REQUIRE_EQUAL}
 * @param variant   another class of MerLabCore for the same operation; {@code null} for the usual one
 */
record OperationOptions(AlignmentPolicy alignment, RPNOperation variant) {

    static final OperationOptions NONE = new OperationOptions(null, null);

    private static final String ALIGNMENT = "alignment";
    private static final String VARIANT = "variant";

    private static final Map<String, RPNOperation> VARIANTS = Map.of(
            "+", new AddOpSimpleAlternative(),
            "+pwz", new AddPadWithZerosManualAlternative(),
            "*", new MultiplyOpSignalOnlyAlternative());

    /** @throws ValidationFailedException if the operation does not have such an option or such a value */
    static OperationOptions of(String token, RPNOperation operation, Map<String, Object> options) {
        if (options.isEmpty()) {
            return NONE;
        }
        List<String> known = new ArrayList<>();
        if (operation instanceof BinaryLengthModeOp) {
            known.add(ALIGNMENT);
        }
        if (VARIANTS.containsKey(token)) {
            known.add(VARIANT);
        }
        for (String name : options.keySet()) {
            if (known.isEmpty()) {
                throw invalid("params", token + " has no options; it takes all its arguments from the stack");
            }
            if (!known.contains(name)) {
                throw invalid("params", token + " has no option " + name + ", only " + String.join(" and ", known));
            }
        }
        if (options.size() > 1) {
            throw invalid("params", "choose one: alignment or variant; a variant has no alignment");
        }
        Object alignment = options.get(ALIGNMENT);
        if (options.containsKey(ALIGNMENT)) {
            return new OperationOptions(Arrays.stream(AlignmentPolicy.values()).filter(one -> one.name().equals(alignment))
                    .findFirst().orElseThrow(() -> invalid("params." + ALIGNMENT,
                            "must be one of " + Arrays.toString(AlignmentPolicy.values()))), null);
        }
        RPNOperation variant = VARIANTS.get(token);
        String name = variant.getClass().getSimpleName();
        if (!name.equals(options.get(VARIANT))) {
            throw invalid("params." + VARIANT, "must be " + name);
        }
        return new OperationOptions(null, variant);
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
