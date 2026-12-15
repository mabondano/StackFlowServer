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
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.contract.pipeline.CurrentVersionDTO;
import com.merlab.stackflow.contract.pipeline.PipelineDTO;
import com.merlab.stackflow.contract.pipeline.PipelineExamples;
import com.merlab.stackflow.contract.project.ProjectExamples;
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
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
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

    @Inject
    public PipelineResource(PipelineService pipelines) {
        this.pipelines = pipelines;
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
            + "expression, such as 3 movavg), ALGORITHM (an id of GET /ml/algorithms) or SAVE (signal:name). A word that "
            + "is no operation, such as cutoff in cutoff lpf, is a name of the configuration, which comes when it runs.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = PipelineDTO.class),
            examples = {
                @ExampleObject(name = "voice", summary = "Spectrum of a voice", value = PipelineExamples.SAVE_VOICE),
                @ExampleObject(name = "prices", summary = "Smooth prices and store them",
                        value = PipelineExamples.SAVE_PRICES),
                @ExampleObject(name = "clusters", summary = "Group the rows of a dataset",
                        value = PipelineExamples.SAVE_CLUSTERS),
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

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
