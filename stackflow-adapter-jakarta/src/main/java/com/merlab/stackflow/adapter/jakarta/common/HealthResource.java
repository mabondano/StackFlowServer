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
package com.merlab.stackflow.adapter.jakarta.common;

import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.HealthDTO;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.runtime.MonitorService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * {@code GET /health/live} and {@code GET /health/ready} (DISENO_REST_UNIFICADO §5.1, DISENO_CLASES_REST §5.5).
 * Public. Readiness is {@code 503} only when the database is down; a failing engine gives {@code 200 DEGRADED}.
 */
@Path(ApiPaths.Health.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
public class HealthResource {

    private final MonitorService monitor;

    @Inject
    public HealthResource(MonitorService monitor) {
        this.monitor = monitor;
    }

    /** The process is alive. Checks nothing else, so it never fails while the server answers. */
    @GET
    @Path(ApiPaths.Health.LIVE)
    public HealthDTO live() {
        return HealthMapper.live();
    }

    /** The server can work: database and engines. */
    @GET
    @Path(ApiPaths.Health.READY)
    public Response ready() {
        EngineHealth health = monitor.health();
        return Response.status(HealthMapper.readyStatus(health)).entity(HealthMapper.toHealth(health)).build();
    }
}
