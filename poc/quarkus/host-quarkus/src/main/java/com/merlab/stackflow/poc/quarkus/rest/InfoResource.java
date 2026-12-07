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

import com.merlab.stackflow.contract.common.InfoDTO;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** {@code GET /info}: what this installation is (contract {@link InfoDTO}). */
@Path("/info")
@Produces(MediaType.APPLICATION_JSON)
public class InfoResource {

    @ConfigProperty(name = "quarkus.application.version")
    String version;

    @GET
    public InfoDTO info() {
        Map<String, String> engines = new LinkedHashMap<>();
        engines.put("merlabcore", "UP");
        engines.put("pegasus", "NOT_INSTALLED");
        engines.put("modelforge", "NOT_INSTALLED");
        return new InfoDTO(version, null, engines, Map.of("rpnOperations", (long) OperationResource.TOKENS.size()));
    }
}
