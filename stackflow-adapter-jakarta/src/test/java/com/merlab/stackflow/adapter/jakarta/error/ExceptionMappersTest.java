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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.merlab.stackflow.contract.auth.LoginDTO;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.ErrorDetailDTO;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.ws.rs.NotSupportedException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Unit tests of the exception mappers (no server; HttpHeaders not set, so no correlation id). */
class ExceptionMappersTest {

    private final ErrorDTOFactory factory = new ErrorDTOFactory(ErrorDetailPolicy.PROD);

    @Test
    void stackflowExceptionBecomesItsStatus() {
        Response response = new StackflowExceptionMapper(factory).toResponse(new NotFoundException("Job 4711 does not exist"));

        assertEquals(404, response.getStatus());
        assertEquals(MediaType.APPLICATION_JSON_TYPE, response.getMediaType());
        assertEquals(new ErrorDTO("NOT_FOUND", 404, "Job 4711 does not exist", null, List.of()), response.getEntity());
    }

    @Test
    void unexpectedExceptionBecomes500WithoutInternals() {
        Response response = new StackflowExceptionMapper(factory)
                .toResponse(new IllegalStateException("password for stackflow@localhost:3307 rejected"));
        ErrorDTO body = (ErrorDTO) response.getEntity();

        assertEquals(500, response.getStatus());
        assertEquals("INTERNAL_ERROR", body.code());
        assertEquals(ErrorDetailPolicy.INTERNAL_ERROR_MESSAGE, body.message());
    }

    @Test
    void unprocessableResultSendsTheResultItself() {
        Map<String, Object> result = Map.of("valid", false, "errors", List.of("no sources found"));

        Response response = new StackflowExceptionMapper(factory)
                .toResponse(new UnprocessableResultException("Answer failed the audit", result));

        assertEquals(422, response.getStatus());
        assertSame(result, response.getEntity());
    }

    @Test
    void constraintViolationsBecome400WithOneDetailPerField() {
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.ENGLISH);
        try (ValidatorFactory validation = Validation.buildDefaultValidatorFactory()) {
            var violations = validation.getValidator().validate(new LoginDTO("", "s3cret-Pass".repeat(20)));

            Response response = new ConstraintViolationExceptionMapper(factory)
                    .toResponse(new ConstraintViolationException(violations));
            ErrorDTO body = (ErrorDTO) response.getEntity();

            assertEquals(400, response.getStatus());
            assertEquals("VALIDATION_FAILED", body.code());
            assertEquals(ErrorDTOFactory.VALIDATION_MESSAGE, body.message());
            assertEquals(List.of(
                    new ErrorDetailDTO("password", "size must be between 0 and 200"),
                    new ErrorDetailDTO("username", "must not be blank")), body.details());
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void unknownPathKeeps404() {
        Response response = new WebApplicationExceptionMapper(factory)
                .toResponse(new jakarta.ws.rs.NotFoundException("HTTP 404 Not Found"));
        ErrorDTO body = (ErrorDTO) response.getEntity();

        assertEquals(404, response.getStatus());
        assertEquals("NOT_FOUND", body.code());
    }

    @Test
    void methodNotAllowedKeeps405AndTheAllowHeader() {
        Response response = new WebApplicationExceptionMapper(factory)
                .toResponse(new WebApplicationException(Response.status(405).header("Allow", "GET, HEAD").build()));
        ErrorDTO body = (ErrorDTO) response.getEntity();

        assertEquals(405, response.getStatus());
        assertEquals(405, body.status());
        assertEquals("VALIDATION_FAILED", body.code());
        assertEquals("GET, HEAD", response.getHeaderString("Allow"));
    }

    @Test
    void unsupportedMediaTypeKeeps415() {
        Response response = new WebApplicationExceptionMapper(factory).toResponse(new NotSupportedException());

        assertEquals(415, response.getStatus());
        assertEquals("VALIDATION_FAILED", ((ErrorDTO) response.getEntity()).code());
        assertNull(response.getHeaderString("Allow"));
    }

    @Test
    void unknownJsonFieldBecomes400WithTheField() {
        MismatchedInputException error = assertThrows(MismatchedInputException.class, () -> new ObjectMapper()
                .readValue("{\"username\":\"merly\",\"password\":\"s3cret-Pass\",\"role\":\"ADMIN\"}", LoginDTO.class));

        Response response = new JsonMappingExceptionMapper(factory).toResponse(error);
        ErrorDTO body = (ErrorDTO) response.getEntity();

        assertEquals(400, response.getStatus());
        assertEquals("VALIDATION_FAILED", body.code());
        assertEquals(ErrorDTOFactory.INVALID_JSON_MESSAGE, body.message());
        assertEquals(List.of(new ErrorDetailDTO("role", "unknown field")), body.details());
    }

    @Test
    void wrongJsonTypeBecomes400InvalidValue() {
        MismatchedInputException error = assertThrows(MismatchedInputException.class, () -> new ObjectMapper()
                .readValue("{\"username\":[\"merly\"],\"password\":\"s3cret-Pass\"}", LoginDTO.class));

        ErrorDTO body = (ErrorDTO) new JsonMappingExceptionMapper(factory).toResponse(error).getEntity();

        assertEquals(List.of(new ErrorDetailDTO("username", "invalid value")), body.details());
    }

    @Test
    void serverErrorWithoutOwnCodeIsInternalError() {
        Response response = new WebApplicationExceptionMapper(factory).toResponse(new WebApplicationException(502));

        assertEquals(502, response.getStatus());
        assertEquals("INTERNAL_ERROR", ((ErrorDTO) response.getEntity()).code());
    }
}
