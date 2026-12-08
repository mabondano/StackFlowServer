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

import com.merlab.stackflow.contract.auth.LoginDTO;
import com.merlab.stackflow.contract.common.ErrorDTO;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Test-only resource (exists only in {@code src/test}): sends and receives contract DTOs so that
 * {@link JsonSettingsTest} can check the JSON settings of {@code application.properties}.
 */
@Path("/json-check")
public class JsonCheckResource {

    /** An {@link ErrorDTO} whose optional fields ({@code correlationId}, {@code details}) are null. */
    @GET
    @Path("error")
    @Produces(MediaType.APPLICATION_JSON)
    public ErrorDTO error() {
        return new ErrorDTO("JOB_NOT_FOUND", 404, "Job 4711 does not exist", null, null);
    }

    /** Reads a {@link LoginDTO} (a record) and answers with its user name. */
    @POST
    @Path("login")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.TEXT_PLAIN)
    public String login(LoginDTO login) {
        return login.username();
    }
}
