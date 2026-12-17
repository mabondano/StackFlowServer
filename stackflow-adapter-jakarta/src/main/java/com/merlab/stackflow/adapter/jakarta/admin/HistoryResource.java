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
package com.merlab.stackflow.adapter.jakarta.admin;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.application.history.HistoryService;
import com.merlab.stackflow.contract.admin.HistoryDTO;
import com.merlab.stackflow.contract.admin.HistoryExamples;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.HistoryFilter;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.media.SchemaProperty;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code /history} (C5.4, DISENO_REST_UNIFICADO Annex A.3): who changed what and when, for an AUDITOR (and an ADMIN).
 * Read only. Thin: {@link HistoryService} does the work, {@link HistoryMapper} converts.
 */
@Path(ApiPaths.History.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.AUDITOR)
@Tag(name = "History", description = "Who changed what and when (AUDITOR, ADMIN). The server writes it: users, API keys, "
        + "projects, configuration and logins. The entries of a deleted user stay, with the name.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role AUDITOR",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "An analyst calls it",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class HistoryResource {

    private final HistoryService history;

    @Inject
    public HistoryResource(HistoryService history) {
        this.history = history;
    }

    @GET
    @Operation(summary = "Search the history", description = "The newest entry first. Without any filter: everything. "
            + "Several filters apply together.")
    @APIResponse(responseCode = "200", description = "One page of the entries",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = HistoryDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "page", summary = "Three entries", value = HistoryExamples.PAGE)))
    @APIResponse(responseCode = "400", description = "A time, offset or limit is wrong",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "time", summary = "Not a time", value = HistoryExamples.ERROR_TIME)))
    public PageDTO<HistoryDTO> search(
            @Parameter(description = "Only this kind of entity; empty for all (logins have none)",
                    schema = @Schema(enumeration = {EntityChangedEvent.USER, EntityChangedEvent.API_KEY,
                        EntityChangedEvent.PROJECT, EntityChangedEvent.CONFIG, EntityChangedEvent.PLUGIN,
                        EntityChangedEvent.MERLYNIX}))
            @QueryParam("entity") String entity,
            @Parameter(description = "Only changes made by this user name, for example admin")
            @QueryParam("user") String user,
            @Parameter(description = "Only from this time on (UTC), for example 2026-12-10T00:00:00Z")
            @QueryParam("from") String from,
            @Parameter(description = "Only before this time (UTC), for example 2026-12-11T00:00:00Z")
            @QueryParam("to") String to,
            @Parameter(description = "Position of the first entry, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Entries per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit) {
        HistoryFilter filter = HistoryMapper.toFilter(entity, user, from, to);
        return new PageDTO<>(HistoryMapper.toDTOs(history.find(filter, offset, limit)), history.count(filter),
                offset, limit);
    }
}
