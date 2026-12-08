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
package com.merlab.stackflow.adapter.jakarta.error;

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.ErrorDetailDTO;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.StackflowException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Builds the {@link ErrorDTO} of every error response. Pure Java (rule R8): the exception mappers of
 * step B2.4 only call this class and wrap the result in a {@code Response}.
 */
public final class ErrorDTOFactory {

    private final ErrorDetailPolicy policy;

    public ErrorDTOFactory(ErrorDetailPolicy policy) {
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    /** Error body for a {@link StackflowException}: its code, status, message and details. */
    public ErrorDTO from(StackflowException error, String correlationId) {
        List<ErrorDetailDTO> details = new ArrayList<>(toDtos(error.details()));
        details.addAll(toDtos(policy.internalDetails(error)));
        return build(error.code(), policy.message(error, error.code()), details, correlationId);
    }

    /** Error body for an unexpected exception: 500 {@code INTERNAL_ERROR}. */
    public ErrorDTO internalError(Throwable error, String correlationId) {
        return build(ErrorCode.INTERNAL_ERROR, policy.message(error, ErrorCode.INTERNAL_ERROR),
                toDtos(policy.internalDetails(error)), correlationId);
    }

    /** Error body with a given code, for the other mappers (Bean Validation, Jakarta REST errors). */
    public ErrorDTO of(ErrorCode code, String message, List<ErrorDetailDTO> details, String correlationId) {
        return build(code, message, details == null ? List.of() : details, correlationId);
    }

    private ErrorDTO build(ErrorCode code, String message, List<ErrorDetailDTO> details, String correlationId) {
        String text = message == null || message.isBlank() ? code.name() : message;
        return new ErrorDTO(code.name(), code.httpStatus(), text, correlationId, List.copyOf(details));
    }

    private static List<ErrorDetailDTO> toDtos(List<ErrorDetail> details) {
        return details.stream().map(d -> new ErrorDetailDTO(d.field(), d.message())).toList();
    }
}
