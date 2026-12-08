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

import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import java.util.Map;

/** Test-only resource (exists only in {@code src/test}): throws errors for {@link ErrorMappingTest}. */
@Path("/error-check")
@Produces(MediaType.APPLICATION_JSON)
public class ErrorCheckResource {

    @GET
    @Path("not-found")
    public String notFound() {
        throw new NotFoundException("Job 4711 does not exist");
    }

    @GET
    @Path("engine")
    public String engineNotInstalled() {
        throw new EngineNotInstalledException("pegasus");
    }

    @GET
    @Path("unprocessable")
    public String unprocessable() {
        throw new UnprocessableResultException("Answer failed the audit",
                Map.of("valid", false, "errors", List.of("no sources found")));
    }

    @GET
    @Path("unexpected")
    public String unexpected() {
        throw new IllegalStateException("Simulated failure of ErrorMappingTest (internal detail X-4711)");
    }
}
