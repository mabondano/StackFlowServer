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
package com.merlab.stackflow.adapter.jakarta.alert;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.alert.AlertDTO;
import com.merlab.stackflow.contract.alert.AlertExamples;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.scenario.AlertService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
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

/** {@code /alerts}: what the alert rules have raised (I3.2). */
@Path(ApiPaths.Alerts.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Alerts")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
public class AlertResource {

    private final AlertService alerts;

    @Inject
    public AlertResource(AlertService alerts) {
        this.alerts = alerts;
    }

    @GET
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "List the alerts", description = "Those of your rules, the newest first; an ADMIN gets all. They "
            + "also arrive at once over the WebSocket /stackflow/ws/alerts.")
    @APIResponse(responseCode = "200", description = "One page of the alerts, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = AlertDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "alerts", summary = "Nobody has seen it yet",
                            value = AlertExamples.PAGE)))
    @APIResponse(responseCode = "400", description = "state or from is wrong")
    public PageDTO<AlertDTO> list(@Parameter(description = "OPEN or ACKNOWLEDGED; both without it")
            @QueryParam("state") @Pattern(regexp = "OPEN|ACKNOWLEDGED") String state,
            @Parameter(description = "Only from this moment on, such as 2026-12-16T12:00:00Z")
            @QueryParam("from") String from,
            @Parameter(description = "Position of the first alert, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Alerts per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        String name = security.getUserPrincipal().getName();
        boolean admin = security.isUserInRole(Roles.ADMIN);
        Instant first = moment(from);
        return new PageDTO<>(alerts.alerts(name, admin, state, first, offset, limit).stream().map(AlertMapper::toDTO)
                .toList(), alerts.countAlerts(name, admin, state, first), offset, limit);
    }

    private static Instant moment(String text) {
        try {
            return text == null || text.isBlank() ? null : Instant.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("from", "must be a moment such as 2026-12-16T12:00:00Z")));
        }
    }

    @PUT
    @Path(ApiPaths.Alerts.ACK)
    @Consumes(MediaType.WILDCARD)
    @RolesAllowed(Roles.ANALYST)
    @Operation(summary = "Acknowledge an alert", description = "Without a body: you have seen it. A second time changes "
            + "nothing.")
    @APIResponse(responseCode = "200", description = "Acknowledged",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = AlertDTO.class),
                    examples = @ExampleObject(name = "acknowledged", summary = "With user and time",
                            value = AlertExamples.ACKNOWLEDGED)))
    @APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST")
    @APIResponse(responseCode = "404", description = "You have no such alert",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = AlertExamples.ERROR_NOT_FOUND)))
    public AlertDTO acknowledge(@Parameter(description = "Id of the alert, from GET /alerts")
            @PathParam(ApiPaths.Params.ID) long id, @Context SecurityContext security) {
        return AlertMapper.toDTO(
                alerts.acknowledge(security.getUserPrincipal().getName(), security.isUserInRole(Roles.ADMIN), id));
    }
}
