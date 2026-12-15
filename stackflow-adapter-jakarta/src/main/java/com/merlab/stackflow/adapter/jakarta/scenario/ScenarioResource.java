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
package com.merlab.stackflow.adapter.jakarta.scenario;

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
import com.merlab.stackflow.contract.scenario.ScenarioBatchRunDTO;
import com.merlab.stackflow.contract.scenario.ScenarioBatchRunRequestDTO;
import com.merlab.stackflow.contract.scenario.ScenarioCompareDTO;
import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import com.merlab.stackflow.contract.scenario.ScenarioEntityDTO;
import com.merlab.stackflow.contract.scenario.ScenarioExamples;
import com.merlab.stackflow.contract.scenario.ScenarioGoldenDTO;
import com.merlab.stackflow.contract.scenario.ScenarioRegressionRequestDTO;
import com.merlab.stackflow.contract.scenario.ScenarioRunDTO;
import com.merlab.stackflow.contract.scenario.ScenarioRunRequestDTO;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.scenario.Revision;
import com.merlab.stackflow.scenario.ScenarioManager;
import com.merlab.stackflow.scenario.ScenarioRegressionOrder;
import com.merlab.stackflow.scenario.ScenarioRunOrder;
import com.merlab.stackflow.scenario.ScenarioRunService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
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

/**
 * {@code /scenarios} with their data (GSM5.4, DISENO_GSM §4) and their runs (GSM6.3 and GSM7.4, §6). Thin:
 * {@link ScenarioMapper} and {@link ScenarioRunMapper} convert.
 */
@Path(ApiPaths.Scenarios.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Scenarios", description = "The program of a project with data and a configuration. Who sees the project sees "
        + "its scenarios; without a project only you and an ADMIN do. Only its creator and an ADMIN change it.")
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
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls /scenarios",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class ScenarioResource {

    private static final String ID = "Id of the scenario, from GET /scenarios or the answer of POST /scenarios";

    private final ScenarioManager scenarios;
    private final ScenarioRunService runs;
    private final OrchestratorService orchestrator;
    private final JobQueueService jobs;

    @Inject
    public ScenarioResource(ScenarioManager scenarios, ScenarioRunService runs, OrchestratorService orchestrator,
            JobQueueService jobs) {
        this.scenarios = scenarios;
        this.runs = runs;
        this.orchestrator = orchestrator;
        this.jobs = jobs;
    }

    @GET
    @Operation(summary = "List the scenarios", description = "Yours and those of your projects, ordered by id; an ADMIN "
            + "gets all.")
    @APIResponse(responseCode = "200", description = "One page of the scenarios, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = ScenarioDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "scenarios", summary = "One ready, one draft",
                            value = ScenarioExamples.PAGE)))
    public PageDTO<ScenarioDTO> list(@Parameter(description = "Position of the first scenario, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Scenarios per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        String name = name(security);
        boolean admin = admin(security);
        return new PageDTO<>(scenarios.list(name, admin, offset, limit).stream().map(ScenarioMapper::toDTO).toList(),
                scenarios.count(name, admin), offset, limit);
    }

    @GET
    @Path(ApiPaths.Scenarios.BY_ID)
    @Operation(summary = "Get a scenario", description = "status is READY if it can be started; otherwise missing tells "
            + "what it needs: projectId, steps, data, a value such as config.cutoff, or data such as signal:12 that is gone "
            + "or no longer lent.")
    @APIResponse(responseCode = "200", description = "The scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioDTO.class),
                    examples = @ExampleObject(name = "scenario", summary = "It can run",
                            value = ScenarioExamples.SCENARIO)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public ScenarioDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return ScenarioMapper.toDTO(scenarios.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a scenario", description = "Only the name is needed; the rest can come later. Without "
            + "pipelineVersion it keeps the version in use now. data is stored data of yours, or lent in the project; "
            + "the last one lies on top of the stack, above stackSnapshot.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioDTO.class),
            examples = {
                @ExampleObject(name = "draft", summary = "Without a project yet",
                        value = ScenarioExamples.CREATE_DRAFT),
                @ExampleObject(name = "project", summary = "A project with a stored signal; use your own ids",
                        value = ScenarioExamples.CREATE)}))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioDTO.class),
                    examples = @ExampleObject(name = "scenario", summary = "It can run",
                            value = ScenarioExamples.SCENARIO)))
    @APIResponse(responseCode = "400", description = "A field is wrong, or the scenario cannot use the data",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "data", summary = "Unknown signal",
                            value = ScenarioExamples.ERROR_DATA)))
    @APIResponse(responseCode = "404", description = "No such project, or you may not see it")
    public Response create(@Valid @NotNull ScenarioDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(ScenarioMapper.toDTO(
                        scenarios.create(name(security), admin(security), ScenarioMapper.toContent(body))))
                .build();
    }

    @PUT
    @Path(ApiPaths.Scenarios.BY_ID)
    @Operation(summary = "Change a scenario", description = "Replaces everything: what you leave out is removed, and the "
            + "data list gets new ids. Without pipelineVersion it takes the version in use now.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioDTO.class),
            examples = @ExampleObject(name = "project", summary = "The draft gets its project",
                    value = ScenarioExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioDTO.class),
                    examples = @ExampleObject(name = "scenario", summary = "It can run",
                            value = ScenarioExamples.SCENARIO)))
    @APIResponse(responseCode = "400", description = "A field is wrong, or the scenario cannot use the data",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "data", summary = "Unknown signal",
                            value = ScenarioExamples.ERROR_DATA)))
    @APIResponse(responseCode = "403", description = "Somebody else created it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notCreator", summary = "Not yours",
                            value = ScenarioExamples.ERROR_NOT_CREATOR)))
    @APIResponse(responseCode = "404", description = "No such scenario or project, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public ScenarioDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ScenarioDTO body, @Context SecurityContext security) {
        return ScenarioMapper.toDTO(
                scenarios.update(name(security), admin(security), id, ScenarioMapper.toContent(body)));
    }

    @DELETE
    @Path(ApiPaths.Scenarios.BY_ID)
    @Operation(summary = "Delete a scenario", description = "Its runs and old versions go too; the data and the project "
            + "stay. The owner of "
            + "the project may delete every scenario of it.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "403", description = "Somebody else created it, and the project is not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notCreator", summary = "Not yours",
                            value = ScenarioExamples.ERROR_DELETE)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        scenarios.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @GET
    @Path(ApiPaths.Scenarios.ENTITIES)
    @Operation(summary = "List the data", description = "The same list as data in GET /scenarios/{id}, in its order.")
    @APIResponse(responseCode = "200", description = "The data, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ScenarioEntityDTO.class),
                    examples = @ExampleObject(name = "data", summary = "The dataset is gone",
                            value = ScenarioExamples.DATA_LIST)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public List<ScenarioEntityDTO> data(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return scenarios.get(name(security), admin(security), id).data().stream().map(ScenarioMapper::toDTO).toList();
    }

    @POST
    @Path(ApiPaths.Scenarios.ENTITIES)
    @Operation(summary = "Add data", description = "It lies on top of the rest. ref is signal:, dataset: or file: with the "
            + "id of stored data of yours, or lent in the project.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioEntityDTO.class),
            examples = @ExampleObject(name = "signal", summary = "A stored signal; use your own id",
                    value = ScenarioExamples.ADD_DATA)))
    @APIResponse(responseCode = "201", description = "Added",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioEntityDTO.class),
                    examples = @ExampleObject(name = "data", summary = "The signal", value = ScenarioExamples.DATA)))
    @APIResponse(responseCode = "400", description = "The scenario cannot use the data, or has already "
            + ScenarioDTO.MAX_DATA,
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "ref", summary = "Unknown signal",
                            value = ScenarioExamples.ERROR_REF)))
    @APIResponse(responseCode = "403", description = "Somebody else created the scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notCreator", summary = "Not yours",
                            value = ScenarioExamples.ERROR_NOT_CREATOR)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public Response addData(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ScenarioEntityDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(ScenarioMapper.toDTO(
                        scenarios.addData(name(security), admin(security), id, ScenarioMapper.toData(body))))
                .build();
    }

    @DELETE
    @Path(ApiPaths.Scenarios.ENTITY)
    @Operation(summary = "Remove data", description = "Takes it off the list; the stored data itself stays.")
    @APIResponse(responseCode = "204", description = "Removed")
    @APIResponse(responseCode = "403", description = "Somebody else created the scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notCreator", summary = "Not yours",
                            value = ScenarioExamples.ERROR_NOT_CREATOR)))
    @APIResponse(responseCode = "404", description = "No such scenario, or the data is not in it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noData", summary = "Not in the list",
                            value = ScenarioExamples.ERROR_NO_DATA)))
    public Response removeData(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "id in the data list, from GET /scenarios/{id}/entities")
            @PathParam(ApiPaths.Params.ENTITY_ID) long entityId, @Context SecurityContext security) {
        scenarios.removeData(name(security), admin(security), id, entityId);
        return Response.noContent().build();
    }

    @POST
    @Path(ApiPaths.Scenarios.RUNS)
    @Operation(summary = "Run a scenario", description = "In the background. FIXED, also without a body, runs the version "
            + "that the scenario keeps; LATEST the one in use in the project. Follow the job with GET "
            + "/jobs/{jobId}/events or by WebSocket; the result is in GET /scenarios/{id}/runs. Every member of the "
            + "project may run it.")
    @RequestBody(content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioRunRequestDTO.class),
            examples = {
                @ExampleObject(name = "fixed", summary = "The version of the scenario",
                        value = ScenarioExamples.RUN_FIXED),
                @ExampleObject(name = "latest", summary = "The version in use in the project",
                        value = ScenarioExamples.RUN_LATEST)}))
    @APIResponse(responseCode = "202", description = "It runs in the background; Location is the address of the job",
            headers = @Header(name = "Location", description = "GET it to see the state of the job",
                    schema = @Schema(type = SchemaType.STRING)),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "It starts now",
                            value = ScenarioExamples.RUN_JOB)))
    @APIResponse(responseCode = "403", description = "You are no longer a member of the project",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notMember", summary = "You left the project",
                            value = ScenarioExamples.ERROR_NOT_MEMBER)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "Something is missing, named in the details; there is no job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notReady", summary = "A draft",
                            value = ScenarioExamples.ERROR_NOT_READY)))
    public Response run(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid ScenarioRunRequestDTO body, @Context SecurityContext security, @Context HttpHeaders headers,
            @Context UriInfo uri) {
        Revision revision = ScenarioRunMapper.toRevision(body == null ? null : body.revision());
        runs.checkOne(name(security), admin(security), id, revision);
        JobDTO job = start(JobType.ML_SCENARIO, new ScenarioRunOrder(List.of(id), revision).toPayload(), security,
                headers);
        return Response.accepted(job).location(location(job, uri)).build();
    }

    @POST
    @Path(ApiPaths.Scenarios.BATCH_RUNS)
    @Operation(summary = "Run many scenarios", description = "1 to 500 in one job, one after the other. What cannot run is "
            + "left out and named in skipped; a failure does not stop the others. Each scenario gets a run of its own.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioBatchRunRequestDTO.class),
            examples = @ExampleObject(name = "many", summary = "Three scenarios; use your own ids",
                    value = ScenarioExamples.RUN_MANY)))
    @APIResponse(responseCode = "202", description = "It runs in the background; Location is the address of the job",
            headers = @Header(name = "Location", description = "GET it to see the state of the job",
                    schema = @Schema(type = SchemaType.STRING)),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioBatchRunDTO.class),
                    examples = @ExampleObject(name = "one", summary = "One runs, two are left out",
                            value = ScenarioExamples.RUN_MANY_ANSWER)))
    @APIResponse(responseCode = "409", description = "None can run; there is no job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "none", summary = "A draft and an unknown id",
                            value = ScenarioExamples.ERROR_NONE_READY)))
    public Response runMany(@Valid @NotNull ScenarioBatchRunRequestDTO body, @Context SecurityContext security,
            @Context HttpHeaders headers, @Context UriInfo uri) {
        Revision revision = ScenarioRunMapper.toRevision(body.revision());
        ScenarioRunService.Batch batch = runs.checkMany(name(security), admin(security),
                new ScenarioRunOrder(body.scenarioIds(), revision));
        JobDTO job = start(JobType.ML_SCENARIO, new ScenarioRunOrder(batch.accepted(), revision).toPayload(), security,
                headers);
        return Response.accepted(ScenarioRunMapper.toDTO(job, batch)).location(location(job, uri)).build();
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
    @Path(ApiPaths.Scenarios.RUNS)
    @Operation(summary = "List the runs", description = "The history, the newest first: what ran (version, steps, "
            + "configuration, data with fingerprints) and what came out. A run appears when its job starts.")
    @APIResponse(responseCode = "200", description = "One page of the runs, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = ScenarioRunDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "runs", summary = "One failed, one completed",
                            value = ScenarioExamples.RUNS)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public PageDTO<ScenarioRunDTO> runs(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "Position of the first run, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Runs per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        String name = name(security);
        boolean admin = admin(security);
        return new PageDTO<>(ScenarioRunMapper.toDTOs(runs.history(name, admin, id, offset, limit)),
                runs.countHistory(name, admin, id), offset, limit);
    }

    @GET
    @Path(ApiPaths.Scenarios.COMPARE)
    @Operation(summary = "Compare two runs", description = "Type and value of the outputs, and the metrics. Two numbers are "
            + "equal if they are not further apart than tolerance. changed names what was not the same before they ran: "
            + "program, config or data.")
    @APIResponse(responseCode = "200", description = "How b differs from a; the first 100 differences, and their number",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioCompareDTO.class),
                    examples = @ExampleObject(name = "compare", summary = "Another configuration",
                            value = ScenarioExamples.COMPARE)))
    @APIResponse(responseCode = "404", description = "No such scenario for you, or it has no such run",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown run",
                            value = ScenarioExamples.ERROR_NO_RUN)))
    @APIResponse(responseCode = "409", description = "A run has no result",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noResult", summary = "It failed",
                            value = ScenarioExamples.ERROR_NO_RESULT)))
    public ScenarioCompareDTO compare(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "Id of the first run, from GET /scenarios/{id}/runs") @PathParam("a") long a,
            @Parameter(description = "Id of the second run") @PathParam("b") long b,
            @Parameter(description = "0 or more")
            @QueryParam("tolerance") @DefaultValue("" + ScenarioCompareDTO.DEFAULT_TOLERANCE)
            @PositiveOrZero @DecimalMax(ScenarioRegressionRequestDTO.MAX_TOLERANCE) double tolerance,
            @Context SecurityContext security) {
        return ScenarioRunMapper.toDTO(runs.compare(name(security), admin(security), id, a, b, tolerance));
    }

    @PUT
    @Path(ApiPaths.Scenarios.GOLDEN)
    @Operation(summary = "Choose the reference run", description = "A completed run becomes the reference (golden) of its "
            + "scenario. A regression compares with it. Who may change the scenario may do it.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioGoldenDTO.class),
            examples = @ExampleObject(name = "golden", summary = "Use the id of one of your runs",
                    value = ScenarioExamples.GOLDEN)))
    @APIResponse(responseCode = "200", description = "The scenario with its reference",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioDTO.class),
                    examples = @ExampleObject(name = "scenario", summary = "golden is true",
                            value = ScenarioExamples.GOLDEN_SCENARIO)))
    @APIResponse(responseCode = "400", description = "The scenario has no such run",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "wrongRun", summary = "Unknown run",
                            value = ScenarioExamples.ERROR_WRONG_RUN)))
    @APIResponse(responseCode = "403", description = "It belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "foreign", summary = "You are a member, but not its creator",
                            value = ScenarioExamples.PAGE)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The run has no result",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noResult", summary = "It failed",
                            value = ScenarioExamples.ERROR_NO_RESULT)))
    public ScenarioDTO setGolden(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ScenarioGoldenDTO body, @Context SecurityContext security) {
        return ScenarioMapper.toDTO(scenarios.setReference(name(security), admin(security), id, body.runId()));
    }

    @POST
    @Path(ApiPaths.Scenarios.GOLDEN_RUNS)
    @Operation(summary = "Run the regression", description = "Runs all your scenarios with a reference run, in one job, "
            + "and compares each result with it. The result of the job says passed, and for each scenario the comparison. A "
            + "difference is no error: the job is COMPLETED. The body is optional: FIXED and 1e-9.")
    @RequestBody(content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioRegressionRequestDTO.class),
            examples = @ExampleObject(name = "latest", summary = "The program in use in each project",
                    value = ScenarioExamples.REGRESSION)))
    @APIResponse(responseCode = "202", description = "It runs in the background; Location is the address of the job",
            headers = @Header(name = "Location", description = "GET it to see the state of the job",
                    schema = @Schema(type = SchemaType.STRING)),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioBatchRunDTO.class),
                    examples = @ExampleObject(name = "one", summary = "One scenario has a reference",
                            value = ScenarioExamples.REGRESSION_ANSWER)))
    @APIResponse(responseCode = "409", description = "No scenario has a reference, or none of them can run; there is no job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "none", summary = "No reference yet",
                            value = ScenarioExamples.ERROR_NO_GOLDEN)))
    public Response runGolden(@Valid ScenarioRegressionRequestDTO body, @Context SecurityContext security,
            @Context HttpHeaders headers, @Context UriInfo uri) {
        Revision revision = ScenarioRunMapper.toRevision(body == null ? null : body.revision());
        double tolerance = body == null ? ScenarioCompareDTO.DEFAULT_TOLERANCE : body.toleranceOrDefault();
        ScenarioRunService.Batch batch = runs.checkMany(name(security), admin(security),
                new ScenarioRunOrder(runs.withReference(name(security), admin(security)), revision));
        JobDTO job = start(JobType.SCENARIO_REGRESSION,
                new ScenarioRegressionOrder(batch.accepted(), revision, tolerance).toPayload(), security, headers);
        return Response.accepted(ScenarioRunMapper.toDTO(job, batch)).location(location(job, uri)).build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
