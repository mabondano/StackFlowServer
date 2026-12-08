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

import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The one mapper for application errors (DISENO_CLASES_REST §3.8): every {@link StackflowException}
 * becomes an {@code ErrorDTO} with the status of its code, and any other unexpected exception becomes
 * 500 {@code INTERNAL_ERROR}. Jakarta REST errors and Bean Validation errors have their own, more
 * specific mappers. The logic lives in {@link ErrorDTOFactory} (R8).
 */
@Provider
public class StackflowExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(StackflowExceptionMapper.class.getName());

    private final ErrorDTOFactory factory;

    @Context
    HttpHeaders headers;

    @Inject
    public StackflowExceptionMapper(ErrorDTOFactory factory) {
        this.factory = factory;
    }

    @Override
    public Response toResponse(Throwable error) {
        String correlationId = ErrorResponses.correlationId(headers);
        if (error instanceof UnprocessableResultException unprocessable && unprocessable.result() != null) {
            // 422: the body is the complete result, not an ErrorDTO (DISENO_CLASES_REST §3.8)
            return Response.status(422).type(MediaType.APPLICATION_JSON_TYPE).entity(unprocessable.result()).build();
        }
        if (error instanceof StackflowException stackflow) {
            return ErrorResponses.json(factory.from(stackflow, correlationId));
        }
        LOG.log(Level.SEVERE, "Unexpected error (correlationId=" + correlationId + ")", error);
        return ErrorResponses.json(factory.internalError(error, correlationId));
    }
}
