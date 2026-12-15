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
package com.merlab.stackflow.adapter.jakarta.usecase;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.adapter.jakarta.job.JobMapper;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.usecase.MerLabUseCaseDTO;
import com.merlab.stackflow.contract.usecase.UseCaseExamples;
import com.merlab.stackflow.contract.usecase.UseCaseRunDTO;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.scenario.UseCaseRunOrder;
import com.merlab.stackflow.scenario.UseCaseRunService;
import com.merlab.stackflow.scenario.UseCaseService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.media.SchemaProperty;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** {@code /usecases} (GSM8.3, GSM10.3, GSM11.4, DISENO_GSM §7): applications that use projects and scenarios. */
@Path(ApiPaths.UseCases.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Use cases", description = "Applications of MerLabCore that solve a problem with projects, scenarios and "
        + "operations of their own. Their steps run one after the other. A use case is personal: only "
        + "you and an ADMIN see and run it.")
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
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls /usecases",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class UseCaseResource {

    private static final String ID = "Id of the use case, from GET /usecases or the answer of POST /usecases";

    private final UseCaseService useCases;
    private final UseCaseRunService runs;
    private final OrchestratorService orchestrator;
    private final JobQueueService jobs;

    @Inject
    public UseCaseResource(UseCaseService useCases, UseCaseRunService runs, OrchestratorService orchestrator,
            JobQueueService jobs) {
        this.useCases = useCases;
        this.runs = runs;
        this.orchestrator = orchestrator;
        this.jobs = jobs;
    }

    @GET
    @Operation(summary = "List my use cases", description = "Ordered by id; an ADMIN gets all. available is false if the "
            + "project or scenario was deleted or you may no longer see it. status is READY when every step could run; "
            + "missing says what is not there.")
    @APIResponse(responseCode = "200", description = "The use cases, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = MerLabUseCaseDTO.class),
                    examples = @ExampleObject(name = "useCases", summary = "Two use cases",
                            value = UseCaseExamples.LIST)))
    public List<MerLabUseCaseDTO> list(@Context SecurityContext security) {
        return useCases.list(name(security), admin(security)).stream().map(UseCaseMapper::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.UseCases.BY_ID)
    @Operation(summary = "Get a use case")
    @APIResponse(responseCode = "200", description = "The use case",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerLabUseCaseDTO.class),
                    examples = @ExampleObject(name = "useCase", summary = "The use case",
                            value = UseCaseExamples.USE_CASE)))
    @APIResponse(responseCode = "404", description = "No such use case, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UseCaseExamples.ERROR_NOT_FOUND)))
    public MerLabUseCaseDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return UseCaseMapper.toDTO(useCases.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a use case", description = "steps is what runs, in this order. A step "
            + "uses the results of earlier steps by their name, in input. Its kind is SCENARIO (with its own data, so "
            + "without input), PROJECT, RPN, ALGORITHM, SAVE or COMPARE (two results). config has named values for the "
            + "steps that are no scenario. Without steps it is a draft. references and operations are notes and never run. "
            + "The ids come from GET /projects and GET /scenarios.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = MerLabUseCaseDTO.class),
            examples = {
                @ExampleObject(name = "steps", summary = "Ready to run, without projects and scenarios",
                        value = UseCaseExamples.CREATE_STEPS),
                @ExampleObject(name = "idea", summary = "Only an idea, without references",
                        value = UseCaseExamples.CREATE_IDEA),
                @ExampleObject(name = "markets", summary = "Two markets with one program; use your own ids",
                        value = UseCaseExamples.CREATE),
                @ExampleObject(name = "trading", summary = "Two averages of a price; use your own ids",
                        value = UseCaseExamples.CREATE_TRADING),
                @ExampleObject(name = "audio", summary = "Clean and analyze a voice; use your own ids",
                        value = UseCaseExamples.CREATE_AUDIO)}))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerLabUseCaseDTO.class),
                    examples = @ExampleObject(name = "useCase", summary = "The use case",
                            value = UseCaseExamples.USE_CASE)))
    @APIResponse(responseCode = "400", description = "A field or a step is wrong, or you do not see a "
            + "project or a scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "reference", summary = "Unknown scenario",
                                value = UseCaseExamples.ERROR_REFERENCE),
                        @ExampleObject(name = "step", summary = "A step uses a later result",
                                value = UseCaseExamples.ERROR_STEP)}))
    public Response create(@Valid @NotNull MerLabUseCaseDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(UseCaseMapper.toDTO(useCases.create(name(security), admin(security),
                        UseCaseMapper.toContent(body))))
                .build();
    }

    @PUT
    @Path(ApiPaths.UseCases.BY_ID)
    @Operation(summary = "Change a use case", description = "Replaces everything, also the steps. What was already there "
            + "may stay, also if their project or scenario is gone.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = MerLabUseCaseDTO.class),
            examples = @ExampleObject(name = "update", summary = "Other references; use your own ids",
                    value = UseCaseExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerLabUseCaseDTO.class),
                    examples = @ExampleObject(name = "useCase", summary = "The use case",
                            value = UseCaseExamples.USE_CASE)))
    @APIResponse(responseCode = "400", description = "A field or a step is wrong, or you do not see a "
            + "project or a scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "reference", summary = "Unknown scenario",
                                value = UseCaseExamples.ERROR_REFERENCE),
                        @ExampleObject(name = "step", summary = "A step uses a later result",
                                value = UseCaseExamples.ERROR_STEP)}))
    @APIResponse(responseCode = "404", description = "No such use case, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UseCaseExamples.ERROR_NOT_FOUND)))
    public MerLabUseCaseDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull MerLabUseCaseDTO body, @Context SecurityContext security) {
        return UseCaseMapper.toDTO(useCases.update(name(security), admin(security), id,
                UseCaseMapper.toContent(body)));
    }

    @DELETE
    @Path(ApiPaths.UseCases.BY_ID)
    @Operation(summary = "Delete a use case", description = "Its runs and old versions go too; its projects and "
            + "scenarios stay.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such use case, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UseCaseExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        useCases.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @POST
    @Path(ApiPaths.UseCases.RUNS)
    @Operation(summary = "Run a use case", description = "In the background, without a body: one step after the other. If a "
            + "step fails, the later ones do not run and the rest stays. A comparison with differences is no failure. "
            + "Follow the job with GET /jobs/{jobId}/events or by WebSocket; the result is in "
            + "GET /usecases/{id}/runs. It only calculates and stores; it sends no orders.")
    @APIResponse(responseCode = "202", description = "It runs in the background; Location is the address of the job",
            headers = @Header(name = "Location", description = "GET it to see the state of the job",
                    schema = @Schema(type = SchemaType.STRING)),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "It starts now",
                            value = UseCaseExamples.RUN_JOB)))
    @APIResponse(responseCode = "404", description = "No such use case, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UseCaseExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "Something is missing, named in the details; there is no job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notReady", summary = "A draft",
                            value = UseCaseExamples.ERROR_NOT_READY)))
    public Response run(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security, @Context HttpHeaders headers, @Context UriInfo uri) {
        runs.check(name(security), admin(security), id);
        JobDTO job = start(JobType.ML_USE_CASE, new UseCaseRunOrder(id).toPayload(), security, headers);
        return Response.accepted(job).location(location(job, uri)).build();
    }

    private JobDTO start(JobType type, Map<String, Object> payload, SecurityContext security, HttpHeaders headers) {
        JobId job = orchestrator.scheduleJob(type, payload,
                headers.getHeaderString(CorrelationIds.HEADER), name(security));
        return JobMapper.toDTO(jobs.get(name(security), admin(security), job));
    }

    private static URI location(JobDTO job, UriInfo uri) {
        return uri.getBaseUriBuilder().path(ApiPaths.Jobs.RESOURCE).path(job.jobId()).build();
    }

    @GET
    @Path(ApiPaths.UseCases.RUNS)
    @Operation(summary = "List the runs of a use case", description = "The newest first, with the state of every step. The "
            + "outputs of the steps are only in GET /usecases/{id}/runs/{runId}. A run appears when its job starts.")
    @APIResponse(responseCode = "200", description = "One page of the runs, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = UseCaseRunDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "runs", summary = "The second step failed",
                            value = UseCaseExamples.RUNS)))
    @APIResponse(responseCode = "404", description = "No such use case, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UseCaseExamples.ERROR_NOT_FOUND)))
    public PageDTO<UseCaseRunDTO> runs(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "Position of the first run, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Runs per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        String name = name(security);
        boolean admin = admin(security);
        return new PageDTO<>(runs.history(name, admin, id, offset, limit).stream().map(UseCaseRunMapper::toListItem)
                .toList(), runs.countHistory(name, admin, id), offset, limit);
    }

    @GET
    @Path(ApiPaths.UseCases.RUN)
    @Operation(summary = "Get a run of a use case", description = "What ran and what came out of every step. The result of "
            + "the use case is the one of the step named in output.")
    @APIResponse(responseCode = "200", description = "The run",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = UseCaseRunDTO.class),
                    examples = @ExampleObject(name = "run", summary = "Two averages of a price",
                            value = UseCaseExamples.RUN)))
    @APIResponse(responseCode = "404", description = "No such use case for you, or it has no such run",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noRun", summary = "Unknown run",
                            value = UseCaseExamples.ERROR_NO_RUN)))
    public UseCaseRunDTO getRun(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "Id of the run, from GET /usecases/{id}/runs") 
            @PathParam(ApiPaths.Params.RUN_ID) long runId,
            @Context SecurityContext security) {
        return UseCaseRunMapper.toDTO(runs.get(name(security), admin(security), id, runId));
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
