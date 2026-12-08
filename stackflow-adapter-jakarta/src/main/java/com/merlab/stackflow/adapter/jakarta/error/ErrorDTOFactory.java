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
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Builds the {@link ErrorDTO} of every error response. Pure Java (rule R8): the exception mappers
 * only call this class and wrap the result in a {@code Response}.
 */
public final class ErrorDTOFactory {

    /** Message of a Bean Validation error; the details name each field. */
    static final String VALIDATION_MESSAGE = "Request is invalid";

    /** Message of a JSON body that does not fit the DTO (unknown field, wrong type). */
    static final String INVALID_JSON_MESSAGE = "Request body does not match the expected JSON";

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

    /** Error body with a given code. */
    public ErrorDTO of(ErrorCode code, String message, List<ErrorDetailDTO> details, String correlationId) {
        return build(code, code.httpStatus(), message, details == null ? List.of() : details, correlationId);
    }

    /** 400 {@code VALIDATION_FAILED} for Bean Validation errors: one detail per field, sorted by field. */
    public ErrorDTO validationFailed(Set<? extends ConstraintViolation<?>> violations, String correlationId) {
        List<ErrorDetailDTO> details = violations.stream()
                .map(v -> new ErrorDetailDTO(leafName(v.getPropertyPath()), v.getMessage()))
                .sorted(Comparator.comparing(ErrorDetailDTO::field, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(ErrorDetailDTO::message))
                .toList();
        return build(ErrorCode.VALIDATION_FAILED, 400, VALIDATION_MESSAGE, details, correlationId);
    }

    /**
     * 400 {@code VALIDATION_FAILED} for a JSON body that does not fit the DTO.
     *
     * @param field  path of the field, for example {@code role} or {@code steps.params}; may be {@code null}
     * @param reason what is wrong with it, for example {@code unknown field}
     */
    public ErrorDTO invalidJson(String field, String reason, String correlationId) {
        return build(ErrorCode.VALIDATION_FAILED, 400, INVALID_JSON_MESSAGE,
                List.of(new ErrorDetailDTO(field, reason)), correlationId);
    }

    /**
     * Error body for an HTTP error of Jakarta REST (404 unknown path, 405, 415...). The real status is
     * kept; the code is the one of {@link #codeForStatus(int)} (decided by the user on 08.12.2026).
     */
    public ErrorDTO forStatus(int status, String message, String correlationId) {
        return build(codeForStatus(status), status, message, List.of(), correlationId);
    }

    /**
     * The {@link ErrorCode} for an HTTP status: the code with that status, if there is one; otherwise
     * {@code VALIDATION_FAILED} for 4xx and {@code INTERNAL_ERROR} for 5xx.
     */
    static ErrorCode codeForStatus(int status) {
        return switch (status) {
            case 400 -> ErrorCode.VALIDATION_FAILED;
            case 401 -> ErrorCode.UNAUTHORIZED;
            case 403 -> ErrorCode.FORBIDDEN;
            case 404 -> ErrorCode.NOT_FOUND;
            case 409 -> ErrorCode.CONFLICT;
            case 422 -> ErrorCode.UNPROCESSABLE_RESULT;
            case 503 -> ErrorCode.ENGINE_UNAVAILABLE;
            case 504 -> ErrorCode.UPSTREAM_TIMEOUT;
            default -> status >= 400 && status < 500 ? ErrorCode.VALIDATION_FAILED : ErrorCode.INTERNAL_ERROR;
        };
    }

    private ErrorDTO build(ErrorCode code, int status, String message, List<ErrorDetailDTO> details,
            String correlationId) {
        String text = message == null || message.isBlank() ? code.name() : message;
        return new ErrorDTO(code.name(), status, text, correlationId, List.copyOf(details));
    }

    private ErrorDTO build(ErrorCode code, String message, List<ErrorDetailDTO> details, String correlationId) {
        return build(code, code.httpStatus(), message, details, correlationId);
    }

    /** Last name of a property path: {@code login.arg0.username} gives {@code username}. */
    private static String leafName(Path path) {
        String name = null;
        for (Path.Node node : path) {
            if (node.getName() != null) {
                name = node.getName();
            }
        }
        return name;
    }

    private static List<ErrorDetailDTO> toDtos(List<ErrorDetail> details) {
        return details.stream().map(d -> new ErrorDetailDTO(d.field(), d.message())).toList();
    }
}
