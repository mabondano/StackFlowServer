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
package com.merlab.stackflow.adapter.jakarta.rag;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.adapter.jakarta.job.JobMapper;
import com.merlab.stackflow.application.rag.PegasusRagService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.rag.FlowListDTO;
import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.contract.rag.RagExportDTO;
import com.merlab.stackflow.contract.rag.RagIndexingDTO;
import com.merlab.stackflow.contract.rag.RagRequestDTO;
import com.merlab.stackflow.contract.rag.RagResponseDTO;
import com.merlab.stackflow.contract.rag.UseCaseListDTO;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.jobs.OrchestratorService.StartedJob;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code /rag} (J1.3, DISENO_REST_UNIFICADO §5.4): questions to PegasusRAG. Each one is a job, so its answer stays and
 * can be exported. The answers are passed on as the engine gives them.
 */
@Path(ApiPaths.Rag.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "RAG", description = "Ask PegasusRAG about your documents. It is optional: without it, everything here answers "
        + "503 ENGINE_NOT_INSTALLED.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role it needs",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "The role is missing",
                        value = AuthExamples.ERROR_FORBIDDEN)))
@APIResponse(responseCode = "503", description = "PegasusRAG is not installed, or it cannot be used now",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = {
                    @ExampleObject(name = "notInstalled", summary = "This server has no PegasusRAG",
                            value = RagExamples.ERROR_NOT_INSTALLED),
                    @ExampleObject(name = "unavailable", summary = "The Mac mini is off",
                            value = RagExamples.ERROR_UNAVAILABLE)}))
public class PegasusRagResource {

    /** How long a question waits for its answer; then the answer is the job. A model on a Mac mini needs its time. */
    private static final Duration WAIT = Duration.ofMinutes(2);

    private final PegasusRagPort pegasus;
    private final PegasusRagService service;
    private final OrchestratorService orchestrator;
    private final JobQueueService jobs;

    @Inject
    public PegasusRagResource(PegasusRagPort pegasus, PegasusRagService service, OrchestratorService orchestrator,
            JobQueueService jobs) {
        this.pegasus = pegasus;
        this.service = service;
        this.orchestrator = orchestrator;
        this.jobs = jobs;
    }

    @POST
    @Path(ApiPaths.Rag.QUERY)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ANALYST)
    @Operation(summary = "Ask a question", description = "Waits for the answer. If it takes longer than two minutes you get "
            + "a job instead; its result is at GET /jobs/{id}/result. The header Location always names the job.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = RagRequestDTO.class),
            examples = {
                @ExampleObject(name = "summary", summary = "Summarize a text", value = RagExamples.QUERY),
                @ExampleObject(name = "model", summary = "Ask the language model", value = RagExamples.QUERY_LIVE),
                @ExampleObject(name = "bible", summary = "Ask the Bible (needs its files on the server)",
                        value = RagExamples.QUERY_BIBLE)}))
    @APIResponse(responseCode = "200", description = "The answer",
            headers = @Header(name = HttpHeaders.LOCATION, description = "The job of this question",
                    schema = @Schema(implementation = String.class)),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RagResponseDTO.class),
                    examples = @ExampleObject(name = "answer", summary = "A summary", value = RagExamples.RESPONSE)))
    @APIResponse(responseCode = "202", description = "It takes longer: the job that goes on",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "The job", value = RagExamples.JOB)))
    @APIResponse(responseCode = "404", description = "PegasusRAG has no such use case",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "useCase", summary = "Unknown use case",
                            value = RagExamples.ERROR_USE_CASE)))
    @APIResponse(responseCode = "422", description = "PegasusRAG answered, but it does not accept its own answer, or it "
            + "stopped. The body is the whole answer.",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RagResponseDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "Not valid",
                            value = RagExamples.RESPONSE_INVALID)))
    @APIResponse(responseCode = "504", description = "The model takes too long",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "timeout", summary = "No answer in time",
                            value = RagExamples.ERROR_TIMEOUT)))
    public Response query(@Valid @NotNull RagRequestDTO body, @Context SecurityContext security,
            @Context HttpHeaders headers, @Context UriInfo uri) {
        StartedJob started = start(JobType.RAG_QUERY, PegasusRagMapper.toPayload(body), security, headers);
        Optional<JobResult> result = started.await(WAIT);
        if (result.isEmpty()) {
            return accepted(started, security, uri);
        }
        ErrorDTO error = JobMapper.toResultDTO(job(started, security), result.get()).error();
        if (error != null) {
            return Response.status(error.status()).entity(error).build();
        }
        Object answer = result.get().value();
        boolean valid = answer instanceof Map<?, ?> fields && Boolean.TRUE.equals(fields.get("valid"));
        return Response.status(valid ? 200 : 422).entity(answer).location(location(started, uri)).build();
    }

    @GET
    @Path(ApiPaths.Rag.USE_CASES)
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "List the use cases of PegasusRAG", description = "What you can ask. They are not the use cases of "
            + "GET /usecases, which belong to MerLabCore.")
    @APIResponse(responseCode = "200", description = "The use cases",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = UseCaseListDTO.class),
                    examples = @ExampleObject(name = "useCases", summary = "Two use cases",
                            value = RagExamples.USE_CASES)))
    public UseCaseListDTO useCases() {
        return PegasusRagMapper.toUseCases(pegasus.useCases());
    }

    @GET
    @Path(ApiPaths.Rag.FLOWS)
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "List the flows of PegasusRAG", description = "The flows that are registered in the engine.")
    @APIResponse(responseCode = "200", description = "Their names",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FlowListDTO.class),
                    examples = @ExampleObject(name = "flows", summary = "The flows", value = RagExamples.FLOWS)))
    public FlowListDTO flows() {
        return new FlowListDTO(pegasus.flows());
    }

    @POST
    @Path(ApiPaths.Rag.SCENARIO_RUNS)
    @RolesAllowed(Roles.ANALYST)
    @Operation(summary = "Run a technical scenario of PegasusRAG", description = "It checks a part of the engine. You get a "
            + "job; its result is at GET /jobs/{id}/result.")
    @APIResponse(responseCode = "202", description = "The job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "The job", value = RagExamples.JOB)))
    public Response runScenario(
            @Parameter(description = "Name of the scenario", example = "flowgraph-smoke")
            @PathParam(ApiPaths.Params.NAME) @Size(max = 100) String name,
            @Context SecurityContext security, @Context HttpHeaders headers, @Context UriInfo uri) {
        return accepted(start(JobType.RAG_SCENARIO, Map.of(ApiPaths.Params.NAME, name), security, headers), security, uri);
    }

    @POST
    @Path(ApiPaths.Rag.INDEXING)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "Index files", description = "Files of GET /files (txt, md, html or pdf) become a new use case "
            + "of PegasusRAG: collection is its id. You get a job; when it is COMPLETED, ask the use case with POST "
            + "/rag/query. PegasusRAG keeps the files in its MinIO. It cannot add files to a use case later.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = RagIndexingDTO.class),
            examples = @ExampleObject(name = "manuals", summary = "Two files", value = RagExamples.INDEXING)))
    @APIResponse(responseCode = "202", description = "The job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "The job", value = RagExamples.JOB)))
    @APIResponse(responseCode = "400", description = "An id is no file, or PegasusRAG does not read such a file",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    @APIResponse(responseCode = "409", description = "There is a use case with this id",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public Response index(@Valid @NotNull RagIndexingDTO body, @Context SecurityContext security,
            @Context HttpHeaders headers, @Context UriInfo uri) {
        return accepted(start(JobType.RAG_INDEXING, PegasusRagMapper.toPayload(body), security, headers), security, uri);
    }

    @POST
    @Path(ApiPaths.Rag.RUN_EXPORT)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ANALYST)
    @Operation(summary = "Save an answer for a pipeline", description = "Makes a dataset or a file from the answer of a "
            + "finished job, so a pipeline can LOAD it with the ref you get. A file takes every "
            + "answer: JSON is all of it, CSV its sources. A dataset has only numbers: JSON if the answer itself is a table "
            + "of numbers, CSV for the scores of the sources.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = RagExportDTO.class),
            examples = {
                @ExampleObject(name = "file", summary = "As a file; works for every answer",
                        value = RagExamples.EXPORT_FILE),
                @ExampleObject(name = "dataset", summary = "The scores of its sources as a dataset",
                        value = RagExamples.EXPORT)}))
    @APIResponse(responseCode = "201", description = "What was created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RagExportDTO.class),
                    examples = @ExampleObject(name = "created", summary = "A dataset", value = RagExamples.EXPORTED)))
    @APIResponse(responseCode = "409", description = "The job is no question, has not finished or has no answer",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    @APIResponse(responseCode = "422", description = "The answer has no numbers for a dataset",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public Response export(
            @Parameter(description = "Id of the job of the question") @PathParam(ApiPaths.Params.JOB_ID) String jobId,
            @Valid @NotNull RagExportDTO body, @Context SecurityContext security, @Context UriInfo uri) {
        service.requireInstalled();
        boolean dataset = "DATASET".equals(body.target());
        String ref = service.export(security.getUserPrincipal().getName(), security.isUserInRole(Roles.ADMIN),
                JobMapper.toId(jobId), body.format(), dataset, body.name());
        URI address = uri.getBaseUriBuilder().path(dataset ? ApiPaths.Datasets.RESOURCE : ApiPaths.Files.RESOURCE)
                .path(ref.substring(ref.indexOf(':') + 1)).build();
        return Response.created(address).entity(body.created(ref)).build();
    }

    private StartedJob start(JobType type, Map<String, Object> payload, SecurityContext security, HttpHeaders headers) {
        return orchestrator.startJob(type, payload, headers.getHeaderString(CorrelationIds.HEADER),
                security.getUserPrincipal().getName());
    }

    private Job job(StartedJob started, SecurityContext security) {
        return jobs.get(security.getUserPrincipal().getName(), security.isUserInRole(Roles.ADMIN), started.id());
    }

    private Response accepted(StartedJob started, SecurityContext security, UriInfo uri) {
        return Response.accepted(JobMapper.toDTO(job(started, security))).location(location(started, uri)).build();
    }

    private static URI location(StartedJob started, UriInfo uri) {
        return uri.getBaseUriBuilder().path(ApiPaths.Jobs.RESOURCE).path(started.id().toString()).build();
    }
}
