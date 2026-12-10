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
import com.merlab.stackflow.contract.job.PostProcessTaskDTO;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.PostProcessService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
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
 * {@code /jobs/{jobId}/post-process-tasks} (D6.1, DISENO_REST_UNIFICADO Annex A.5): follow-up jobs. Thin:
 * {@link PostProcessService} does the work, {@link JobMapper} converts.
 */
@Path(ApiPaths.Jobs.RESOURCE + ApiPaths.Jobs.POST_PROCESS_TASKS)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(ref = "Jobs")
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
public class PostProcessTaskResource {

    private static final String ID = "Id of the job to wait for (jobId), from the answer of POST /jobs or from GET /jobs";

    private final PostProcessService followUps;

    @Inject
    public PostProcessTaskResource(PostProcessService followUps) {
        this.followUps = followUps;
    }

    @POST
    @Operation(summary = "Attach a follow-up job", description = "When the job ends in onStatus (COMPLETED if you leave it "
            + "out), a new job of jobType starts with this payload; it belongs to the owner of the first one. If the job has "
            + "already ended, that is decided at once. Only jobType, payload and onStatus are read.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = PostProcessTaskDTO.class),
            examples = {
                @ExampleObject(name = "completed", summary = "Start this if the job works",
                        value = JobExamples.FOLLOW_UP),
                @ExampleObject(name = "cancelled", summary = "Start this if the job is cancelled",
                        value = JobExamples.FOLLOW_UP_CANCELLED)}))
    @APIResponse(responseCode = "201", description = "Attached. status: WAITING, STARTED (startedJobId is the new job) or "
            + "SKIPPED (the job ended in another state)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = PostProcessTaskDTO.class),
                    examples = @ExampleObject(name = "waiting", summary = "The job is still running",
                            value = JobExamples.FOLLOW_UP_WAITING)))
    @APIResponse(responseCode = "400", description = "Unknown type or state, or the payload does not fit the type",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "payload", summary = "Too many seconds",
                            value = JobExamples.ERROR_PAYLOAD)))
    @APIResponse(responseCode = "404", description = "No such job, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = JobExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "This server cannot do this kind of work",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "type", summary = "No pipelines here",
                            value = JobExamples.ERROR_TYPE)))
    public Response add(@Parameter(description = ID) @PathParam(ApiPaths.Params.JOB_ID) String jobId,
            @Valid @NotNull PostProcessTaskDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(JobMapper.toDTO(followUps.add(name(security), admin(security), JobMapper.toId(jobId),
                        JobType.valueOf(body.jobType()), body.payload(), JobStatus.valueOf(body.triggerStatus()))))
                .build();
    }

    @GET
    @Operation(summary = "List the follow-up jobs of a job", description = "In the order in which they were attached.")
    @APIResponse(responseCode = "200", description = "The follow-ups, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = PostProcessTaskDTO.class),
                    examples = @ExampleObject(name = "decided", summary = "The job has worked",
                            value = JobExamples.FOLLOW_UPS)))
    @APIResponse(responseCode = "404", description = "No such job, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = JobExamples.ERROR_NOT_FOUND)))
    public List<PostProcessTaskDTO> list(@Parameter(description = ID) @PathParam(ApiPaths.Params.JOB_ID) String jobId,
            @Context SecurityContext security) {
        return followUps.list(name(security), admin(security), JobMapper.toId(jobId)).stream().map(JobMapper::toDTO)
                .toList();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
