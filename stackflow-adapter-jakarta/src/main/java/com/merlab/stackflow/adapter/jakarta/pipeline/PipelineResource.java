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
package com.merlab.stackflow.adapter.jakarta.pipeline;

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
import com.merlab.stackflow.contract.pipeline.CurrentVersionDTO;
import com.merlab.stackflow.contract.pipeline.PipelineDTO;
import com.merlab.stackflow.contract.pipeline.PipelineExamples;
import com.merlab.stackflow.contract.pipeline.PipelineRunRequestDTO;
import com.merlab.stackflow.contract.pipeline.PipelineTraceDTO;
import com.merlab.stackflow.contract.pipeline.PipelineTraceRequestDTO;
import com.merlab.stackflow.contract.project.ProjectExamples;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.PipelineService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.ws.rs.Consumes;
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

/** {@code /projects/{id}/pipeline} (GSM2.4, DA-015): the program of a project and its versions. */
@Path(ApiPaths.Projects.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Pipeline", description = "The program of a project: steps that run one after the other on the stack. Who sees "
        + "the project sees its pipeline; only the owner and an ADMIN change it.")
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
@APIResponse(responseCode = "404", description = "No such project, or you may not see it",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                        value = ProjectExamples.ERROR_NOT_FOUND)))
public class PipelineResource {

    private static final String ID = "Id of the project, from GET /projects or the answer of POST /projects";

    private final PipelineService pipelines;
    private final PipelineExecutor executor;
    private final OrchestratorService orchestrator;
    private final JobQueueService jobs;

    @Inject
    public PipelineResource(PipelineService pipelines, PipelineExecutor executor, OrchestratorService orchestrator,
            JobQueueService jobs) {
        this.pipelines = pipelines;
        this.executor = executor;
        this.orchestrator = orchestrator;
        this.jobs = jobs;
    }

    @GET
    @Path(ApiPaths.Projects.PIPELINE)
    @Operation(summary = "Get the pipeline", description = "The version in use. A project whose pipeline was never saved "
            + "answers with no steps and no version.")
    @APIResponse(responseCode = "200", description = "The pipeline",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = PipelineDTO.class),
                    examples = {
                        @ExampleObject(name = "pipeline", summary = "The version in use",
                                value = PipelineExamples.PIPELINE),
                        @ExampleObject(name = "empty", summary = "Never saved", value = PipelineExamples.EMPTY)}))
    public PipelineDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return PipelineMapper.toDTO(pipelines.get(name(security), admin(security), id));
    }

    @PUT
    @Path(ApiPaths.Projects.PIPELINE)
    @Operation(summary = "Save the pipeline", description = "Saves all the steps as a new version and puts it in use; the "
            + "older versions stay. Only steps is read. A step is LOAD (signal:12), RPN (an operation or a short "
            + "expression, such as 3 movavg), ALGORITHM (an id of GET /ml/algorithms), SAVE (signal:name) or MERLYNIX "
            + "(the text of a program in params.code). A word that is no operation, such as cutoff in cutoff lpf, is a "
            + "name of the configuration, which comes when it runs.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = PipelineDTO.class),
            examples = {
                @ExampleObject(name = "voice", summary = "Spectrum of a voice", value = PipelineExamples.SAVE_VOICE),
                @ExampleObject(name = "prices", summary = "Smooth prices and store them",
                        value = PipelineExamples.SAVE_PRICES),
                @ExampleObject(name = "clusters", summary = "Group the rows of a dataset",
                        value = PipelineExamples.SAVE_CLUSTERS),
                @ExampleObject(name = "merlynix", summary = "A Merlynix program with two means and alerts",
                        value = PipelineExamples.SAVE_MERLYNIX),
                @ExampleObject(name = "empty", summary = "An empty program", value = PipelineExamples.SAVE_EMPTY)}))
    @APIResponse(responseCode = "200", description = "Saved; the new version is in use",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = PipelineDTO.class),
                    examples = @ExampleObject(name = "pipeline", summary = "The new version",
                            value = PipelineExamples.PIPELINE)))
    @APIResponse(responseCode = "400", description = "A step is wrong; every wrong step is named and nothing is saved",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "steps", summary = "Two wrong steps",
                            value = PipelineExamples.ERROR_STEPS)))
    @APIResponse(responseCode = "403", description = "You are a member, not the owner",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notOwner", summary = "A member saves it",
                            value = PipelineExamples.ERROR_NOT_OWNER)))
    public PipelineDTO save(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull PipelineDTO body, @Context SecurityContext security) {
        return PipelineMapper.toDTO(
                pipelines.save(name(security), admin(security), id, PipelineMapper.toProgram(body)));
    }

    @GET
    @Path(ApiPaths.Projects.PIPELINE_VERSIONS)
    @Operation(summary = "List the versions", description = "The newest first, with their steps; current marks the one in "
            + "use.")
    @APIResponse(responseCode = "200", description = "One page of the versions, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = PipelineDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "versions", summary = "Two versions",
                            value = PipelineExamples.VERSIONS)))
    public PageDTO<PipelineDTO> versions(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "Position of the first version, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Versions per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        String name = name(security);
        boolean admin = admin(security);
        return new PageDTO<>(pipelines.versions(name, admin, id, offset, limit).stream().map(PipelineMapper::toDTO)
                .toList(), pipelines.countVersions(name, admin, id), offset, limit);
    }

    @PUT
    @Path(ApiPaths.Projects.PIPELINE_CURRENT_VERSION)
    @Operation(summary = "Use another version", description = "Goes back to an older version, or forward again. No version "
            + "is lost.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = CurrentVersionDTO.class),
            examples = @ExampleObject(name = "first", summary = "Back to version 1",
                    value = PipelineExamples.USE_VERSION)))
    @APIResponse(responseCode = "200", description = "The version now in use",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = CurrentVersionDTO.class),
                    examples = @ExampleObject(name = "current", summary = "Version 1",
                            value = PipelineExamples.CURRENT_VERSION)))
    @APIResponse(responseCode = "400", description = "The pipeline has no such version",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "version", summary = "Unknown version",
                            value = PipelineExamples.ERROR_VERSION)))
    @APIResponse(responseCode = "403", description = "You are a member, not the owner",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notOwner", summary = "A member changes it",
                            value = PipelineExamples.ERROR_NOT_OWNER)))
    public CurrentVersionDTO use(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull CurrentVersionDTO body, @Context SecurityContext security) {
        return new CurrentVersionDTO(id,
                pipelines.use(name(security), admin(security), id, body.version()).version());
    }

    @POST
    @Path(ApiPaths.Projects.PIPELINE_TRACE)
    @Operation(summary = "Try steps and see the stack after each one", description = "Needs the role ANALYST. The steps come "
            + "from the body and are not saved, and a SAVE step or save stores nothing. If a step fails, the answer ends with "
            + "it and its message. At most 60 seconds and as many values as one stack may hold; for more, save the pipeline "
            + "and run it.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = PipelineTraceRequestDTO.class),
            examples = @ExampleObject(name = "means", summary = "The difference of two means, step by step",
                    value = PipelineExamples.TRACE)))
    @APIResponse(responseCode = "200", description = "The stack before the first step and after each one",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = PipelineTraceDTO.class),
                    examples = @ExampleObject(name = "failed", summary = "The second step fails",
                            value = PipelineExamples.TRACE_RESULT)))
    @APIResponse(responseCode = "400", description = "A step is wrong; one detail for each",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "steps", summary = "Unknown operation",
                            value = PipelineExamples.ERROR_STEPS)))
    @APIResponse(responseCode = "409", description = "Something is missing, or it is too long or too much",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "missing", summary = "A name and the data",
                            value = PipelineExamples.ERROR_MISSING)))
    public PipelineTraceDTO trace(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull PipelineTraceRequestDTO body, @Context SecurityContext security) {
        return PipelineMapper.toDTO(executor.trace(name(security), admin(security), PipelineMapper.toProgram(body),
                PipelineMapper.toTraceRequest(id, body)));
    }

    @POST
    @Path(ApiPaths.Projects.PIPELINE_RUNS)
    @Operation(summary = "Run the pipeline", description = "Runs what is saved, in the background. Every field is "
            + "optional: version is the one in use, data are stored signals, datasets and files for the stack, config has "
            + "the names that the program uses, and stackSnapshot are values written here. batch "
            + "calculates long data in parts; not every operation allows it. Follow the job with GET "
            + "/jobs/{jobId}/events or by WebSocket; GET /jobs/{jobId}/result has the final stack. A member may run it, "
            + "too, and what a SAVE step stores belongs to the one who runs it.")
    @RequestBody(content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = PipelineRunRequestDTO.class),
            examples = {
                @ExampleObject(name = "voice", summary = "For the pipeline voice", value = PipelineExamples.RUN_VOICE),
                @ExampleObject(name = "prices", summary = "For the pipeline prices",
                        value = PipelineExamples.RUN_PRICES),
                @ExampleObject(name = "parts", summary = "For the pipeline prices, in three parts",
                        value = PipelineExamples.RUN_PARTS),
                @ExampleObject(name = "clusters", summary = "For the pipeline clusters",
                        value = PipelineExamples.RUN_CLUSTERS),
                @ExampleObject(name = "merlynix", summary = "For the pipeline merlynix",
                        value = PipelineExamples.RUN_MERLYNIX),
                @ExampleObject(name = "stored", summary = "Version 1 with a stored signal; write your own id",
                        value = PipelineExamples.RUN_STORED)}))
    @APIResponse(responseCode = "202", description = "It runs in the background; Location is the address of the job",
            headers = @Header(name = "Location", description = "GET it to see the state of the job",
                    schema = @Schema(type = SchemaType.STRING)),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "It starts now",
                            value = PipelineExamples.RUN_JOB)))
    @APIResponse(responseCode = "400", description = "No such version, a wrong value, or a pipeline that cannot run "
            + "in parts; there is no job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "version", summary = "Unknown version",
                                value = PipelineExamples.ERROR_VERSION),
                        @ExampleObject(name = "batch", summary = "fft in parts", value = PipelineExamples.ERROR_BATCH)}))
    @APIResponse(responseCode = "409", description = "Something is missing, named in the details; there is no job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "missing", summary = "No cut-off frequency and no data",
                            value = PipelineExamples.ERROR_MISSING)))
    public Response run(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid PipelineRunRequestDTO body, @Context SecurityContext security, @Context HttpHeaders headers,
            @Context UriInfo uri) {
        String name = name(security);
        boolean admin = admin(security);
        PipelineRunRequest request = executor.check(name, admin, PipelineMapper.toRequest(id, body));
        JobId job = orchestrator.scheduleJob(JobType.ML_PIPELINE, request.toPayload(),
                headers.getHeaderString(CorrelationIds.HEADER), name);
        return Response.accepted(JobMapper.toDTO(jobs.get(name, admin, job)))
                .location(uri.getBaseUriBuilder().path(ApiPaths.Jobs.RESOURCE).path(job.toString()).build()).build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
