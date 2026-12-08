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

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.stream.Collectors;

/**
 * A JSON body that does not fit the DTO (unknown field, wrong type): 400 {@code VALIDATION_FAILED}
 * with the field as detail. Quarkus has its own mapper for this Jackson exception, which does not
 * answer with an {@code ErrorDTO}; this one replaces it (added in B2.4 with the user's approval, so
 * that every error leaves as {@code ErrorDTO}).
 */
@Provider
public class JsonMappingExceptionMapper implements ExceptionMapper<MismatchedInputException> {

    private final ErrorDTOFactory factory;

    @Context
    HttpHeaders headers;

    @Inject
    public JsonMappingExceptionMapper(ErrorDTOFactory factory) {
        this.factory = factory;
    }

    @Override
    public Response toResponse(MismatchedInputException error) {
        String reason = error instanceof UnrecognizedPropertyException ? "unknown field" : "invalid value";
        return ErrorResponses.json(factory.invalidJson(fieldPath(error), reason, ErrorResponses.correlationId(headers)));
    }

    /** Field names of the path, joined with dots: {@code steps.params}; {@code null} if there are none. */
    static String fieldPath(JsonMappingException error) {
        String path = error.getPath().stream()
                .map(JsonMappingException.Reference::getFieldName)
                .filter(name -> name != null)
                .collect(Collectors.joining("."));
        return path.isEmpty() ? null : path;
    }
}
