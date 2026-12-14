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
package com.merlab.stackflow.adapter.jakarta.data;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.application.data.DataService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.data.DataExamples;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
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
import com.merlab.stackflow.contract.data.DatasetDTO;
import com.merlab.stackflow.contract.data.DatasetRowsPageDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;

/**
 * Datasets (F2.4): metadata, and the rows page by page. They come from imports, external databases and jobs, so there
 * is no POST here. You see only your datasets; an ADMIN sees all.
 */
@Path(ApiPaths.Datasets.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Datasets", description = "Tables of named columns: on the stack as dataset:<id>. You see only your "
        + "datasets; an ADMIN sees all.")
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
public class DatasetResource {

    private static final String ID = "Id of the dataset, from GET /datasets";
    private static final int MAX_NAME = 150;

    private final DataService data;

    @Inject
    public DatasetResource(DataService data) {
        this.data = data;
    }

    @GET
    @Operation(summary = "List my datasets", description = "Without rows; an ADMIN gets all.")
    @APIResponse(responseCode = "200", description = "The datasets, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = DatasetDTO.class),
                    examples = @ExampleObject(name = "datasets", summary = "One dataset", value = DataExamples.DATASETS)))
    public List<DatasetDTO> list(@Context SecurityContext security) {
        return data.datasets(name(security), admin(security)).stream().map(DataMapper::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.Datasets.BY_ID)
    @Operation(summary = "Get a dataset", description = "Without rows: they come from GET /datasets/{id}/data.")
    @APIResponse(responseCode = "200", description = "The dataset",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = DatasetDTO.class),
                    examples = @ExampleObject(name = "dataset", summary = "Candles", value = DataExamples.DATASET)))
    @APIResponse(responseCode = "404", description = "No such dataset, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_DATASET_NOT_FOUND)))
    public DatasetDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return DataMapper.toDTO(data.dataset(name(security), admin(security), id));
    }

    @PUT
    @Path(ApiPaths.Datasets.BY_ID)
    @Operation(summary = "Rename a dataset", description = "Only name is read; columns and rows stay.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = DatasetDTO.class),
            examples = @ExampleObject(name = "rename", summary = "New name", value = DataExamples.DATASET_RENAME)))
    @APIResponse(responseCode = "200", description = "Renamed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = DatasetDTO.class),
                    examples = @ExampleObject(name = "dataset", summary = "Candles", value = DataExamples.DATASET)))
    @APIResponse(responseCode = "400", description = "No name, or a field too long",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = DataExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "404", description = "No such dataset, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_DATASET_NOT_FOUND)))
    public DatasetDTO rename(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @NotNull DatasetDTO body, @Context SecurityContext security) {
        if (body.name() == null || body.name().isBlank() || body.name().length() > MAX_NAME) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("name", "must not be blank and at most " + MAX_NAME + " characters")));
        }
        return DataMapper.toDTO(data.renameDataset(name(security), admin(security), id, body.name()));
    }

    @DELETE
    @Path(ApiPaths.Datasets.BY_ID)
    @Operation(summary = "Delete a dataset", description = "With its rows.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such dataset, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_DATASET_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        data.deleteDataset(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @GET
    @Path(ApiPaths.Datasets.DATA)
    @Operation(summary = "Read the rows of a dataset", description = "One page: offset is the first row, limit at "
            + "most " + DatasetRowsPageDTO.MAX_ROWS + " (default " + DatasetRowsPageDTO.DEFAULT_ROWS + ").")
    @APIResponse(responseCode = "200", description = "The page",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = DatasetRowsPageDTO.class),
                    examples = @ExampleObject(name = "page", summary = "Two rows", value = DataExamples.DATASET_PAGE)))
    @APIResponse(responseCode = "404", description = "No such dataset, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_DATASET_NOT_FOUND)))
    public DatasetRowsPageDTO data(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "Index of the first row") @QueryParam("offset") @DefaultValue("0") long offset,
            @Parameter(description = "Most rows") @QueryParam("limit")
            @DefaultValue("" + DatasetRowsPageDTO.DEFAULT_ROWS) int limit,
            @Context SecurityContext security) {
        Page.check(offset, limit, DatasetRowsPageDTO.MAX_ROWS);
        var dataset = data.dataset(name(security), admin(security), id);
        return new DatasetRowsPageDTO(id, offset, limit, dataset.getRowCount(), DataManagerServiceBean.columns(dataset),
                data.rows(name(security), admin(security), id, offset, limit));
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
