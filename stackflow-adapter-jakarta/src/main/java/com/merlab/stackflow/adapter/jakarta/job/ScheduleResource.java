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
package com.merlab.stackflow.adapter.jakarta.job;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobExamples;
import com.merlab.stackflow.contract.job.ScheduleDTO;
import com.merlab.stackflow.contract.job.ScheduleExamples;
import com.merlab.stackflow.jobs.ScheduleService;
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

/**
 * {@code /schedules} (D6.4, DISENO_REST_UNIFICADO Annex A.5): jobs that start at certain times. Thin:
 * {@link ScheduleService} does the work, {@link JobMapper} converts.
 */
@Path(ApiPaths.Schedules.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Schedules", description = "Jobs that start at certain times. cron has five fields: minute, hour, day of month, "
        + "month, day of week (0 and 7 are Sunday), in the local time of the server. 0 8 * * * is every day at 08:00, "
        + "30 6 * * 1-5 is 06:30 from Monday to Friday. You see your own schedules, an ADMIN sees all.")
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
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls it",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class ScheduleResource {

    private static final String ID = "Id of the schedule, from GET /schedules or the answer of POST /schedules";

    private final ScheduleService schedules;

    @Inject
    public ScheduleResource(ScheduleService schedules) {
        this.schedules = schedules;
    }

    @GET
    @Operation(summary = "List my schedules", description = "By name; an ADMIN gets all. Times are in UTC.")
    @APIResponse(responseCode = "200", description = "The schedules, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ScheduleDTO.class),
                    examples = @ExampleObject(name = "schedules", summary = "One paused, one active",
                            value = ScheduleExamples.LIST)))
    public List<ScheduleDTO> list(@Context SecurityContext security) {
        return schedules.list(name(security), admin(security)).stream().map(JobMapper::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.Schedules.BY_ID)
    @Operation(summary = "Get a schedule")
    @APIResponse(responseCode = "200", description = "The schedule",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScheduleDTO.class),
                    examples = @ExampleObject(name = "schedule", summary = "The schedule",
                            value = ScheduleExamples.SCHEDULE)))
    @APIResponse(responseCode = "404", description = "No such schedule, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScheduleExamples.ERROR_NOT_FOUND)))
    public ScheduleDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id, @Context SecurityContext security) {
        return JobMapper.toDTO(schedules.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a schedule", description = "It starts a new job each time, which belongs to you and carries "
            + "the correlationId schedule-<id>; GET /jobs shows it. While the last job has not ended, no second one starts. "
            + "What was due while the server was off is not made up for. ML_SCENARIO runs scenarios: one that was deleted or "
            + "is not ready is left out, and the result of the job says so. SCENARIO_REGRESSION without scenarioIds runs all "
            + "that have a reference run then.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScheduleDTO.class),
            examples = {
                @ExampleObject(name = "daily", summary = "Every day at 08:00", value = ScheduleExamples.CREATE_DAILY),
                @ExampleObject(name = "everyMinute", summary = "Every minute, to see it work",
                        value = ScheduleExamples.CREATE_EVERY_MINUTE),
                @ExampleObject(name = "scenarios", summary = "Scenarios every night; use your own ids",
                        value = ScheduleExamples.CREATE_SCENARIOS),
                @ExampleObject(name = "regression", summary = "Every Monday, compare with the reference runs",
                        value = ScheduleExamples.CREATE_REGRESSION)}))
    @APIResponse(responseCode = "201", description = "Created; nextFireAt is the first time",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScheduleDTO.class),
                    examples = @ExampleObject(name = "schedule", summary = "The schedule",
                            value = ScheduleExamples.SCHEDULE)))
    @APIResponse(responseCode = "400", description = "No name, a wrong cron expression, or the payload does not fit the type",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "cron", summary = "There is no hour 24",
                            value = ScheduleExamples.ERROR_CRON)))
    @APIResponse(responseCode = "409", description = "This server cannot do this kind of work",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "type", summary = "No pipelines here",
                            value = JobExamples.ERROR_TYPE)))
    public Response create(@Valid @NotNull ScheduleDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(JobMapper.toDTO(schedules.create(name(security), JobMapper.toSettings(body))))
                .build();
    }

    @PUT
    @Path(ApiPaths.Schedules.BY_ID)
    @Operation(summary = "Change a schedule", description = "Replaces name, cron, jobType, payload and enabled; without enabled "
            + "it is active. A job that is already running goes on.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScheduleDTO.class),
            examples = @ExampleObject(name = "weekdays", summary = "Now 06:30, Monday to Friday",
                    value = ScheduleExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScheduleDTO.class),
                    examples = @ExampleObject(name = "schedule", summary = "The schedule",
                            value = ScheduleExamples.UPDATED)))
    @APIResponse(responseCode = "400", description = "No name, a wrong cron expression, or the payload does not fit the type",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "cron", summary = "There is no hour 24",
                            value = ScheduleExamples.ERROR_CRON)))
    @APIResponse(responseCode = "404", description = "No such schedule, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScheduleExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "This server cannot do this kind of work",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "type", summary = "No pipelines here",
                            value = JobExamples.ERROR_TYPE)))
    public ScheduleDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ScheduleDTO body, @Context SecurityContext security) {
        return JobMapper.toDTO(schedules.update(name(security), admin(security), id, JobMapper.toSettings(body)));
    }

    @DELETE
    @Path(ApiPaths.Schedules.BY_ID)
    @Operation(summary = "Delete a schedule", description = "The jobs it has started stay.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such schedule, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScheduleExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        schedules.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @POST
    @Path(ApiPaths.Schedules.PAUSE)
    @Consumes(MediaType.WILDCARD)
    @Operation(summary = "Pause a schedule", description = "It starts no more jobs until you resume it. A job that is already "
            + "running goes on.")
    @APIResponse(responseCode = "200", description = "Paused; it has no nextFireAt",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScheduleDTO.class),
                    examples = @ExampleObject(name = "paused", summary = "The schedule",
                            value = ScheduleExamples.PAUSED)))
    @APIResponse(responseCode = "404", description = "No such schedule, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScheduleExamples.ERROR_NOT_FOUND)))
    public ScheduleDTO pause(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return JobMapper.toDTO(schedules.setEnabled(name(security), admin(security), id, false));
    }

    @POST
    @Path(ApiPaths.Schedules.RESUME)
    @Consumes(MediaType.WILDCARD)
    @Operation(summary = "Resume a schedule", description = "It goes on with the next time of its cron expression.")
    @APIResponse(responseCode = "200", description = "Active again",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScheduleDTO.class),
                    examples = @ExampleObject(name = "schedule", summary = "The schedule",
                            value = ScheduleExamples.SCHEDULE)))
    @APIResponse(responseCode = "404", description = "No such schedule, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScheduleExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "This server cannot do this kind of work",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "type", summary = "No pipelines here",
                            value = JobExamples.ERROR_TYPE)))
    public ScheduleDTO resume(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return JobMapper.toDTO(schedules.setEnabled(name(security), admin(security), id, true));
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
