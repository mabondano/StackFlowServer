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
import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.contract.job.CreateJobDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import com.merlab.stackflow.contract.job.JobExamples;
import com.merlab.stackflow.contract.job.JobResultDTO;
import com.merlab.stackflow.contract.job.JobStatuses;
import com.merlab.stackflow.contract.job.JobTypes;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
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

/**
 * {@code /jobs} (D4.2, DISENO_REST_UNIFICADO §5.5): work that runs in the background. Thin: {@link OrchestratorService}
 * creates and cancels, {@link JobQueueService} reads and checks who may see a job, {@link JobMapper} converts.
 */
@Path(ApiPaths.Jobs.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.VIEWER)
@Tag(name = "Jobs", description = "Work that runs in the background: create a job, follow it, read its result. You see "
        + "your own jobs, an ADMIN sees all.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
public class JobResource {

    private static final String ID = "Id of the job (jobId), from the answer of POST /jobs or from GET /jobs";

    private final OrchestratorService orchestrator;
    private final JobQueueService jobs;

    @Inject
    public JobResource(OrchestratorService orchestrator, JobQueueService jobs) {
        this.orchestrator = orchestrator;
        this.jobs = jobs;
    }

    @POST
    @RolesAllowed(Roles.ANALYST)
    @Operation(summary = "Create a job", description = "Answers at once; the job runs in the background. Copy the jobId of "
            + "the answer to follow it. TEST_ECHO only gives back its text, to try it out: text (optional) and seconds "
            + "(optional, 0 to 60), how long it works.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = CreateJobDTO.class),
            examples = {
                @ExampleObject(name = "echo", summary = "Echo, finished at once", value = JobExamples.CREATE_ECHO),
                @ExampleObject(name = "slow", summary = "Echo that works for 30 seconds, to follow or cancel it",
                        value = JobExamples.CREATE_SLOW)}))
    @APIResponse(responseCode = "202", description = "Accepted; Location is the address of the job",
            headers = @Header(name = "Location", description = "GET it to see the state of the job",
                    schema = @Schema(type = SchemaType.STRING)),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "created", summary = "Waits for a thread",
                            value = JobExamples.CREATED)))
    @APIResponse(responseCode = "400", description = "Unknown type, or the payload does not fit it; there is no job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "payload", summary = "Too many seconds",
                            value = JobExamples.ERROR_PAYLOAD)))
    @APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "forbidden", summary = "A viewer creates a job",
                            value = AuthExamples.ERROR_FORBIDDEN)))
    @APIResponse(responseCode = "409", description = "This server cannot do this kind of work; there is no job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "type", summary = "No predictions here",
                            value = JobExamples.ERROR_TYPE)))
    public Response create(@Valid @NotNull CreateJobDTO body, @Context SecurityContext security,
            @Context HttpHeaders headers, @Context UriInfo uri) {
        JobType type = JobType.valueOf(body.type());
        if (type == JobType.RAG_INDEXING && !admin(security)) {
            throw new ForbiddenException("Only an ADMIN indexes files, as at /rag/indexing");
        }
        JobId id = orchestrator.scheduleJob(type, body.payload(),
                headers.getHeaderString(CorrelationIds.HEADER), name(security));
        return Response.accepted(JobMapper.toDTO(jobs.get(name(security), admin(security), id)))
                .location(uri.getAbsolutePathBuilder().path(id.toString()).build())
                .build();
    }

    @GET
    @Operation(summary = "List my jobs", description = "The newest first; an ADMIN gets the jobs of everybody. All filters "
            + "apply together.")
    @APIResponse(responseCode = "200", description = "One page of the jobs",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = JobDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "page", summary = "Two jobs", value = JobExamples.PAGE)))
    @APIResponse(responseCode = "400", description = "A filter, offset or limit is wrong",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "filter", summary = "Unknown state",
                            value = JobExamples.ERROR_FILTER)))
    public PageDTO<JobDTO> list(
            @Parameter(description = "Only this type; empty for all", schema = @Schema(enumeration = {
                    JobTypes.ML_ALGORITHM, JobTypes.ML_EXAMPLE, JobTypes.ML_PIPELINE, JobTypes.ML_SCENARIO,
                    JobTypes.ML_USE_CASE, JobTypes.MODELFORGE_TRAIN, JobTypes.ML_PREDICT, JobTypes.RAG_QUERY,
                    JobTypes.RAG_SCENARIO, JobTypes.RAG_INDEXING, JobTypes.DATA_IMPORT, JobTypes.SCENARIO_REGRESSION,
                    JobTypes.POST_PROCESS, JobTypes.TEST_ECHO}))
            @QueryParam("type") String type,
            @Parameter(description = "Only this state; empty for all", schema = @Schema(enumeration = {
                    JobStatuses.PENDING, JobStatuses.RUNNING, JobStatuses.CANCELLING, JobStatuses.COMPLETED,
                    JobStatuses.FAILED, JobStatuses.CANCELLED}))
            @QueryParam("status") String status,
            @Parameter(description = "Only with this correlationId; those of a schedule have schedule-<id of the schedule>")
            @QueryParam("correlationId") @Size(max = 128) String correlationId,
            @Parameter(description = "Position of the first job, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Jobs per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        JobQuery query = JobMapper.toQuery(type, status, correlationId, offset, limit);
        return new PageDTO<>(JobMapper.toDTOs(jobs.list(name(security), admin(security), query)),
                jobs.count(name(security), admin(security), query), offset, limit);
    }

    @GET
    @Path(ApiPaths.Jobs.BY_ID)
    @Operation(summary = "Get the state of a job")
    @APIResponse(responseCode = "200", description = "The job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "running", summary = "It is running",
                            value = JobExamples.RUNNING)))
    @APIResponse(responseCode = "404", description = "No such job, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = JobExamples.ERROR_NOT_FOUND)))
    public JobDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.JOB_ID) String jobId,
            @Context SecurityContext security) {
        return JobMapper.toDTO(jobs.get(name(security), admin(security), JobMapper.toId(jobId)));
    }

    @GET
    @Path(ApiPaths.Jobs.EVENTS)
    @Operation(summary = "Follow a job", description = "What the job has reported since your last call. Start with after=0, "
            + "then send the nextSequence of the answer. Once status is COMPLETED, FAILED or CANCELLED, nothing more comes.")
    @APIResponse(responseCode = "200", description = "The new events, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobEventsDTO.class),
                    examples = @ExampleObject(name = "events", summary = "Three events", value = JobExamples.EVENTS)))
    @APIResponse(responseCode = "404", description = "No such job, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = JobExamples.ERROR_NOT_FOUND)))
    public JobEventsDTO events(@Parameter(description = ID) @PathParam(ApiPaths.Params.JOB_ID) String jobId,
            @Parameter(description = "Only events after this sequence; 0 for all")
            @QueryParam("after") @DefaultValue("0") @PositiveOrZero long after, @Context SecurityContext security) {
        JobId id = JobMapper.toId(jobId);
        // the state first: if it is final, the events read afterwards are complete
        Job job = jobs.get(name(security), admin(security), id);
        return JobMapper.toEventsDTO(job, after, jobs.events(name(security), admin(security), id, after));
    }

    @GET
    @Path(ApiPaths.Jobs.RESULT)
    @Operation(summary = "Get the result of a job", description = "Only for a job that has ended. If the job failed, the "
            + "answer is 200 as well, and error says why.")
    @APIResponse(responseCode = "200", description = "The result, or why there is none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobResultDTO.class),
                    examples = {
                        @ExampleObject(name = "completed", summary = "It worked", value = JobExamples.RESULT),
                        @ExampleObject(name = "failed", summary = "It failed", value = JobExamples.RESULT_FAILED)}))
    @APIResponse(responseCode = "404", description = "No such job, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = JobExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The job has not ended yet",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFinished", summary = "Still running",
                            value = JobExamples.ERROR_NOT_FINISHED)))
    public JobResultDTO result(@Parameter(description = ID) @PathParam(ApiPaths.Params.JOB_ID) String jobId,
            @Context SecurityContext security) {
        JobId id = JobMapper.toId(jobId);
        JobResult result = jobs.result(name(security), admin(security), id).orElse(null);
        return JobMapper.toResultDTO(jobs.get(name(security), admin(security), id), result);
    }

    @DELETE
    @Path(ApiPaths.Jobs.BY_ID)
    @RolesAllowed(Roles.ANALYST)
    @Operation(summary = "Cancel a job", description = "A waiting job never starts. A running one is told to stop and is "
            + "CANCELLING until it does; work that cannot be interrupted runs to its end. The job stays in the list.")
    @APIResponse(responseCode = "202", description = "Cancelled, or told to stop",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "cancelling", summary = "It will stop soon",
                            value = JobExamples.CANCELLING)))
    @APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "forbidden", summary = "A viewer cancels a job",
                            value = AuthExamples.ERROR_FORBIDDEN)))
    @APIResponse(responseCode = "404", description = "No such job, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = JobExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The job has already ended",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "finished", summary = "Too late",
                            value = JobExamples.ERROR_FINISHED)))
    public Response cancel(@Parameter(description = ID) @PathParam(ApiPaths.Params.JOB_ID) String jobId,
            @Context SecurityContext security) {
        JobId id = JobMapper.toId(jobId);
        jobs.get(name(security), admin(security), id); // 404 if the caller may not see it
        boolean cancelled = orchestrator.cancel(id);
        Job job = jobs.get(name(security), admin(security), id);
        if (!cancelled) {
            throw new ConflictException("Job " + id + " is " + job.status() + " and cannot be cancelled");
        }
        return Response.accepted(JobMapper.toDTO(job)).build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
