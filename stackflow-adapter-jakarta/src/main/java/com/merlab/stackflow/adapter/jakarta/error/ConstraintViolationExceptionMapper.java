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

import jakarta.inject.Inject;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Bean Validation errors: 400 {@code VALIDATION_FAILED} with one detail per invalid field. */
@Provider
public class ConstraintViolationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    private final ErrorDTOFactory factory;

    @Context
    HttpHeaders headers;

    @Inject
    public ConstraintViolationExceptionMapper(ErrorDTOFactory factory) {
        this.factory = factory;
    }

    @Override
    public Response toResponse(ConstraintViolationException error) {
        return ErrorResponses.json(
                factory.validationFailed(error.getConstraintViolations(), ErrorResponses.correlationId(headers)));
    }
}
