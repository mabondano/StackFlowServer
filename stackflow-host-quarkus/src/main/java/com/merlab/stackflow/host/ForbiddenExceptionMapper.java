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
package com.merlab.stackflow.host;

import com.merlab.stackflow.adapter.jakarta.error.ErrorDTOFactory;
import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.domain.error.ErrorCode;
import io.quarkus.security.ForbiddenException;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.List;

/**
 * {@code @RolesAllowed} refused the call (C3.4): 403 {@code FORBIDDEN} as {@code ErrorDTO}. Quarkus throws its own
 * exception for this and would answer without a body. The class is in the host because only the host may know
 * Quarkus. The answer does not say which role is missing.
 */
@Provider
public class ForbiddenExceptionMapper implements ExceptionMapper<ForbiddenException> {

    /** Message of every 403. */
    public static final String MESSAGE = "Your role does not allow this call";

    private final ErrorDTOFactory errors;

    @Context
    HttpHeaders headers;

    @Inject
    public ForbiddenExceptionMapper(ErrorDTOFactory errors) {
        this.errors = errors;
    }

    @Override
    public Response toResponse(ForbiddenException error) {
        return Response.status(Response.Status.FORBIDDEN).type(MediaType.APPLICATION_JSON_TYPE)
                .entity(errors.of(ErrorCode.FORBIDDEN, MESSAGE, List.of(),
                        headers.getHeaderString(CorrelationIds.HEADER)))
                .build();
    }
}
