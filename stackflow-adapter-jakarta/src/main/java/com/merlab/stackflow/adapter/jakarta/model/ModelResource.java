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
package com.merlab.stackflow.adapter.jakarta.model;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.adapter.jakarta.file.FileResource;
import com.merlab.stackflow.application.ml.ModelService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.model.ModelDTO;
import com.merlab.stackflow.contract.model.ModelExamples;
import com.merlab.stackflow.contract.model.ModelFileDTO;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.storage.file.FileStorageService;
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

/** {@code /models} (H1.2): the models of MerLabCore and of ModelForge, and their files. */
@Path(ApiPaths.Models.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Models", description = "A model has a name and an algorithm: one of MerLabCore for this server, or a type of "
        + "ModelForge for the Mac mini. Only you and an ADMIN see it.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls it",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class ModelResource {

    private static final String ID = "Id of the model, from GET /models";
    private static final String NOT_FOUND = "No such model, or not yours";

    private final ModelService models;
    private final FileStorageService files;

    @Inject
    public ModelResource(ModelService models, FileStorageService files) {
        this.models = models;
        this.files = files;
    }

    @GET
    @Operation(summary = "List my models", description = "Ordered by id; an ADMIN gets all.")
    @APIResponse(responseCode = "200", description = "The models, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ModelDTO.class),
                    examples = @ExampleObject(name = "models", summary = "One model", value = ModelExamples.LIST)))
    public List<ModelDTO> list(@Context SecurityContext security) {
        return models.list(name(security), admin(security)).stream().map(ModelMapper::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.Models.BY_ID)
    @Operation(summary = "Get a model", description = "version and metrics are those of its last successful training; "
            + "without one they are missing.")
    @APIResponse(responseCode = "200", description = "The model",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ModelDTO.class),
                    examples = @ExampleObject(name = "model", summary = "Not trained yet", value = ModelExamples.CREATED)))
    @APIResponse(responseCode = "404", description = NOT_FOUND,
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ModelExamples.ERROR_NOT_FOUND)))
    public ModelDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return ModelMapper.toDTO(models.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a model", description = "It only gets its name and its algorithm; it is not trained yet. "
            + "For origin MERLABCORE the algorithm is an id of GET /ml/algorithms. For MODELFORGE it is a model type of "
            + "ModelForge, which this server does not check.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ModelDTO.class), examples = {
                @ExampleObject(name = "merlabcore", summary = "An algorithm of MerLabCore", value = ModelExamples.CREATE),
                @ExampleObject(name = "modelforge", summary = "To train on the Mac mini",
                        value = ModelExamples.CREATE_MODELFORGE)}))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ModelDTO.class),
                    examples = @ExampleObject(name = "model", summary = "Not trained yet", value = ModelExamples.CREATED)))
    @APIResponse(responseCode = "400", description = "A field is missing or wrong",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "algorithm", summary = "Unknown algorithm",
                            value = ModelExamples.ERROR_ALGORITHM)))
    public Response create(@Valid @NotNull ModelDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(ModelMapper.toDTO(models.create(name(security), ModelMapper.content(body)))).build();
    }

    @PUT
    @Path(ApiPaths.Models.BY_ID)
    @Operation(summary = "Change a model", description = "Name, description and algorithm; the origin never changes.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ModelDTO.class),
            examples = @ExampleObject(name = "rename", summary = "Another name", value = ModelExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ModelDTO.class),
                    examples = @ExampleObject(name = "model", summary = "The model", value = ModelExamples.CREATED)))
    @APIResponse(responseCode = "400", description = "A field is missing or wrong",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "algorithm", summary = "Unknown algorithm",
                            value = ModelExamples.ERROR_ALGORITHM)))
    @APIResponse(responseCode = "404", description = NOT_FOUND,
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ModelExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "Another origin",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "origin", summary = "Another origin",
                            value = ModelExamples.ERROR_ORIGIN)))
    public ModelDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ModelDTO body, @Context SecurityContext security) {
        return ModelMapper.toDTO(models.update(name(security), admin(security), id, ModelMapper.content(body)));
    }

    @DELETE
    @Path(ApiPaths.Models.BY_ID)
    @Operation(summary = "Delete a model", description = "Its files stay in GET /files.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = NOT_FOUND,
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ModelExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        models.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @GET
    @Path(ApiPaths.Models.FILES)
    @Operation(summary = "List the files of a model", description = "The oldest first. A file that was deleted with "
            + "DELETE /files/{id} is no longer here.")
    @APIResponse(responseCode = "200", description = "The files, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ModelFileDTO.class),
                    examples = @ExampleObject(name = "files", summary = "One file", value = ModelExamples.FILES)))
    @APIResponse(responseCode = "404", description = NOT_FOUND,
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ModelExamples.ERROR_NOT_FOUND)))
    public List<ModelFileDTO> files(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return models.files(name(security), admin(security), id).stream().map(ModelMapper::toDTO).toList();
    }

    @POST
    @Path(ApiPaths.Models.FILES)
    @Operation(summary = "Attach a file to a model", description = "First upload it with POST /files and take its id. "
            + "Without version it belongs to the last one.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ModelFileDTO.class),
            examples = @ExampleObject(name = "json", summary = "Use the id of your file", value = ModelExamples.ATTACH)))
    @APIResponse(responseCode = "201", description = "Attached",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ModelFileDTO.class),
                    examples = @ExampleObject(name = "file", summary = "The file", value = ModelExamples.FILE)))
    @APIResponse(responseCode = "400", description = "You have no such file, or the model no such version",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "file", summary = "Unknown file", value = ModelExamples.ERROR_FILE)))
    @APIResponse(responseCode = "404", description = NOT_FOUND,
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ModelExamples.ERROR_NOT_FOUND)))
    public Response attach(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ModelFileDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED).entity(ModelMapper.toDTO(models.attach(name(security),
                admin(security), id, body.fileId(), body.format(), body.version()))).build();
    }

    @GET
    @Path(ApiPaths.Models.FILE)
    @Produces({MediaType.APPLICATION_OCTET_STREAM, MediaType.APPLICATION_JSON})
    @Operation(summary = "Download a file of a model", description = "The same bytes as GET /files/{fileId}/content.")
    @APIResponse(responseCode = "200", description = "The bytes",
            content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM,
                    schema = @Schema(type = SchemaType.STRING, format = "binary")))
    @APIResponse(responseCode = "404", description = "No such model, or it has no such file",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noFile", summary = "Unknown file",
                            value = ModelExamples.ERROR_NO_SUCH_FILE)))
    public Response download(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "fileId of GET /models/{id}/files") @PathParam("fileId") long fileId,
            @Context SecurityContext security) {
        if (models.files(name(security), admin(security), id).stream().noneMatch(one -> one.getFile().getId() == fileId)) {
            throw new NotFoundException("Model " + id + " has no file " + fileId);
        }
        return FileResource.download(files, files.find(fileId));
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
