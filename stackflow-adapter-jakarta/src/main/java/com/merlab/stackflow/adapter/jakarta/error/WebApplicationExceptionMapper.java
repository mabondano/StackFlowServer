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
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Errors raised by Jakarta REST itself (unknown path 404, method 405, media type 415...): an
 * {@code ErrorDTO} with the real status (see {@link ErrorDTOFactory#forStatus(int, String, String)}).
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    private final ErrorDTOFactory factory;

    @Context
    HttpHeaders headers;

    @Inject
    public WebApplicationExceptionMapper(ErrorDTOFactory factory) {
        this.factory = factory;
    }

    @Override
    public Response toResponse(WebApplicationException error) {
        int status = error.getResponse() == null ? 500 : error.getResponse().getStatus();
        Response response = ErrorResponses.json(
                factory.forStatus(status, error.getMessage(), ErrorResponses.correlationId(headers)));
        if (error.getResponse() != null && error.getResponse().getHeaderString("Allow") != null) {
            // 405 tells the client which methods are allowed; keep that header
            return Response.fromResponse(response).header("Allow", error.getResponse().getHeaderString("Allow"))
                    .build();
        }
        return response;
    }
}
