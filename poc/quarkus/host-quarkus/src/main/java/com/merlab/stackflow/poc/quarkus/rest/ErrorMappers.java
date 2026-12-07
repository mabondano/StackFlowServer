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
package com.merlab.stackflow.poc.quarkus.rest;

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.ErrorDetailDTO;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/** Turns errors into the contract's {@link ErrorDTO}, as the WildFly mappers will do (group B). */
public class ErrorMappers {

    @ServerExceptionMapper
    public Response invalid(ConstraintViolationException e) {
        List<ErrorDetailDTO> details = e.getConstraintViolations().stream()
                .map(v -> new ErrorDetailDTO(v.getPropertyPath().toString(), v.getMessage()))
                .sorted((a, b) -> a.field().compareTo(b.field()))
                .toList();
        return error(new ErrorDTO("VALIDATION_FAILED", 400, "Request is not valid", null, details));
    }

    @ServerExceptionMapper
    public Response badRequest(IllegalArgumentException e) {
        return error(new ErrorDTO("BAD_REQUEST", 400, e.getMessage(), null, null));
    }

    @ServerExceptionMapper
    public Response notFound(NotFoundException e) {
        return error(new ErrorDTO("NOT_FOUND", 404, e.getMessage(), null, null));
    }

    private static Response error(ErrorDTO error) {
        return Response.status(error.status()).type(MediaType.APPLICATION_JSON).entity(error).build();
    }
}
