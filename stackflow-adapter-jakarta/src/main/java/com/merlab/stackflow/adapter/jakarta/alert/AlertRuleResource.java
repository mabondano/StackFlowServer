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
import com.merlab.stackflow.contract.alert.AlertExamples;
import com.merlab.stackflow.contract.alert.AlertRuleDTO;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.scenario.AlertService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** {@code /alert-rules}: when a number in the results of a stream crosses a threshold, there is an alert (I3.2). */
@Path(ApiPaths.AlertRules.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Alerts", description = "A rule watches a number in the results of a stream. You see your own rules and their "
        + "alerts; an ADMIN sees all.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls /alert-rules",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class AlertRuleResource {

    private static final String ID = "Id of the rule, from GET /alert-rules or the answer of POST /alert-rules";

    private final AlertService alerts;

    @Inject
    public AlertRuleResource(AlertService alerts) {
        this.alerts = alerts;
    }

    @GET
    @Operation(summary = "List the alert rules", description = "Yours, ordered by id; an ADMIN gets all.")
    @APIResponse(responseCode = "200", description = "The rules, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = AlertRuleDTO.class),
                    examples = @ExampleObject(name = "rules", summary = "One rule", value = AlertExamples.RULES)))
    public List<AlertRuleDTO> list(@Context SecurityContext security) {
        return alerts.rules(name(security), admin(security)).stream().map(AlertMapper::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.AlertRules.BY_ID)
    @Operation(summary = "Get an alert rule")
    @APIResponse(responseCode = "200", description = "The rule",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = AlertRuleDTO.class),
                    examples = @ExampleObject(name = "rule", summary = "It is checked", value = AlertExamples.RULE)))
    @APIResponse(responseCode = "404", description = "You have no such rule",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = AlertExamples.ERROR_RULE_NOT_FOUND)))
    public AlertRuleDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return AlertMapper.toDTO(alerts.rule(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create an alert rule", description = "metric is a name in metrics of GET /streams/{id}/results, "
            + "or output for the last number of the last output, such as a mean or the last forecast price. condition: GT = "
            + "greater than threshold, LT = less, RATE = it has changed by more since the window before, CROSS_UP and "
            + "CROSS_DOWN = it was on the other side in the window before, so there is one alert at each crossing. After an "
            + "alert the rule rests for cooldownSeconds (60 without it). An alert may also carry a signal (BUY, SELL or REVIEW; only "
            + "a word, the server never sends an order) and run a saved scenario or use case. They run with the data they "
            + "have, not with the window, and with your rights; the alert has the ids of the jobs.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = AlertRuleDTO.class),
            examples = {
                @ExampleObject(name = "output", summary = "The last forecast price; use your stream id",
                        value = AlertExamples.CREATE),
                @ExampleObject(name = "rate", summary = "A metric has changed", value = AlertExamples.CREATE_RATE),
                @ExampleObject(name = "cross", summary = "Only at the crossing of two means; use your stream id",
                        value = AlertExamples.CREATE_CROSS),
                @ExampleObject(name = "actions", summary = "Says SELL and runs a scenario and a use case; use your ids",
                        value = AlertExamples.CREATE_ACTIONS),
                @ExampleObject(name = "memory", summary = "ADMIN: the server has little memory left",
                        value = AlertExamples.CREATE_MEMORY),
                @ExampleObject(name = "failures", summary = "ADMIN: a job has failed",
                        value = AlertExamples.CREATE_FAILURES),
                @ExampleObject(name = "queue", summary = "ADMIN: too many jobs wait",
                        value = AlertExamples.CREATE_QUEUE)}))
    @APIResponse(responseCode = "201", description = "Created; it counts from the next window on",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = AlertRuleDTO.class),
                    examples = @ExampleObject(name = "rule", summary = "It is checked", value = AlertExamples.RULE)))
    @APIResponse(responseCode = "400", description = "A field is wrong, or you see no such stream, scenario or use case",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "stream", summary = "Unknown stream", value = AlertExamples.ERROR_STREAM),
                        @ExampleObject(name = "scenario", summary = "Unknown scenario",
                                value = AlertExamples.ERROR_SCENARIO)}))
    public Response create(@Valid @NotNull AlertRuleDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED).entity(AlertMapper.toDTO(
                alerts.createRule(name(security), admin(security), AlertMapper.toContent(body)))).build();
    }

    @PUT
    @Path(ApiPaths.AlertRules.BY_ID)
    @Operation(summary = "Change an alert rule", description = "Replaces everything. With enabled false it is not checked. "
            + "The alerts it has raised stay as they are.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = AlertRuleDTO.class),
            examples = @ExampleObject(name = "low", summary = "Another threshold; use your stream id",
                    value = AlertExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = AlertRuleDTO.class),
                    examples = @ExampleObject(name = "rule", summary = "It is checked", value = AlertExamples.RULE)))
    @APIResponse(responseCode = "400", description = "A field is wrong, or you see no such stream, scenario or use case",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "stream", summary = "Unknown stream", value = AlertExamples.ERROR_STREAM),
                        @ExampleObject(name = "scenario", summary = "Unknown scenario",
                                value = AlertExamples.ERROR_SCENARIO)}))
    @APIResponse(responseCode = "404", description = "You have no such rule",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = AlertExamples.ERROR_RULE_NOT_FOUND)))
    public AlertRuleDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull AlertRuleDTO body, @Context SecurityContext security) {
        return AlertMapper.toDTO(alerts.updateRule(name(security), admin(security), id, AlertMapper.toContent(body)));
    }

    @DELETE
    @Path(ApiPaths.AlertRules.BY_ID)
    @Operation(summary = "Delete an alert rule", description = "Its alerts stay.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "You have no such rule",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = AlertExamples.ERROR_RULE_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        alerts.deleteRule(name(security), admin(security), id);
        return Response.noContent().build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
