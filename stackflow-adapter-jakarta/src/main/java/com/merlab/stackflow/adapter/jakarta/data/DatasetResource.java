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
import com.merlab.stackflow.contract.data.ImportDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.domain.stack.ElementType;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.UriInfo;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.core.StreamingOutput;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;

/**
 * Datasets (F2.4, F3.6): metadata, the rows page by page, import from a file and export. They come from imports,
 * external databases and jobs. You see only your datasets; an ADMIN sees all.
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

    private static final int EXPORT_PAGE = 10_000;
    private static final ObjectMapper JSON = new ObjectMapper();

    private final DataService data;
    private final DataImports imports;

    @Inject
    public DatasetResource(DataService data, DataImports imports) {
        this.data = data;
        this.imports = imports;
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

    @POST
    @Path(ApiPaths.Datasets.IMPORT)
    @Operation(summary = "Import a file as a dataset", description = "Upload the file first with POST /files, then give "
            + "its fileId. Formats: CSV, OHLCV_CSV, JSON and HDF5, and those of the plugins. "
            + "A file of stackflow.data.importJobBytes (16 MiB) or more is imported by a "
            + "DATA_IMPORT job: the answer is 202 with the job, whose result has the id.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ImportDTO.class), examples = {
                @ExampleObject(name = "csv", summary = "Columns of a CSV file", value = DataExamples.IMPORT_CSV),
                @ExampleObject(name = "ohlcv", summary = "Trading candles", value = DataExamples.IMPORT_OHLCV),
                @ExampleObject(name = "hdf5", summary = "HDF5 with MerLabCore", value = DataExamples.IMPORT_HDF5)}))
    @APIResponse(responseCode = "201", description = "Imported",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = DatasetDTO.class),
                    examples = @ExampleObject(name = "dataset", summary = "The new dataset", value = DataExamples.DATASET)))
    @APIResponse(responseCode = "202", description = "A large file: a DATA_IMPORT job imports it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "The job", value = DataExamples.IMPORT_JOB)))
    @APIResponse(responseCode = "400", description = "A format or option this import does not take",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "format", summary = "Wrong format",
                            value = DataExamples.ERROR_FORMAT)))
    @APIResponse(responseCode = "404", description = "No such file, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown file",
                            value = DataExamples.ERROR_FILE_NOT_FOUND)))
    @APIResponse(responseCode = "422", description = "The engine could not read the file, such as HDF5 tables that "
            + "are not doubles")
    public Response importFile(@Valid @NotNull ImportDTO body, @Context SecurityContext security,
            @Context HttpHeaders headers, @Context UriInfo uri) {
        return imports.start(body, ElementType.DATASET, security, headers, uri, ApiPaths.Datasets.RESOURCE,
                id -> DataMapper.toDTO(data.dataset(name(security), admin(security), id)));
    }

    @GET
    @Path(ApiPaths.Datasets.EXPORT)
    @Produces({"text/csv", MediaType.APPLICATION_JSON})
    @Operation(summary = "Download a dataset", description = "All rows as a file: CSV with a header line, or JSON "
            + "{columns, rows}. Both can be imported again with POST /datasets/import.")
    @APIResponse(responseCode = "200", description = "The file",
            content = {@Content(mediaType = "text/csv", examples = @ExampleObject(name = "csv", summary = "Two rows",
                    value = "time,open,high,low,close,volume\n1797242400000.0,1.0841,1.085,1.0838,1.0846,1500.0\n")),
                @Content(mediaType = MediaType.APPLICATION_JSON, examples = @ExampleObject(name = "json",
                    summary = "Two rows", value = "{\"columns\":[\"x0\",\"y0\"],\"rows\":[[1.0,0.0],[2.0,1.0]]}"))})
    @APIResponse(responseCode = "400", description = "A format other than CSV or JSON")
    @APIResponse(responseCode = "404", description = "No such dataset, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_DATASET_NOT_FOUND)))
    public Response export(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "CSV or JSON", schema = @Schema(enumeration = {"CSV", "JSON"}))
            @QueryParam("format") @DefaultValue("CSV") String format,
            @Context SecurityContext security) {
        String user = name(security);
        boolean admin = admin(security);
        var dataset = data.dataset(user, admin, id);
        boolean csv = "CSV".equalsIgnoreCase(format);
        if (!csv && !"JSON".equalsIgnoreCase(format)) {
            throw new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("format",
                    "must be CSV or JSON")));
        }
        List<String> columns = DataManagerServiceBean.columns(dataset);
        long total = dataset.getRowCount();
        StreamingOutput body = out -> {
            if (csv) {
                writeCsv(out, columns, total, offset -> data.rows(user, admin, id, offset, EXPORT_PAGE));
            } else {
                writeJson(out, columns, total, offset -> data.rows(user, admin, id, offset, EXPORT_PAGE));
            }
        };
        String file = dataset.getName() + (csv ? ".csv" : ".json");
        return Response.ok(body, csv ? "text/csv; charset=UTF-8" : MediaType.APPLICATION_JSON)
                .header("Content-Disposition", "attachment; filename*=UTF-8''"
                        + URLEncoder.encode(file, StandardCharsets.UTF_8).replace("+", "%20"))
                .build();
    }

    private static void writeCsv(OutputStream out, List<String> columns, long total, Rows rows) throws IOException {
        Writer text = new OutputStreamWriter(out, StandardCharsets.UTF_8);
        text.write(String.join(",", columns.stream().map(DatasetResource::cell).toList()));
        text.write('\n');
        for (long offset = 0; offset < total; offset += EXPORT_PAGE) {
            for (List<Double> row : rows.page(offset)) {
                text.write(String.join(",", row.stream().map(String::valueOf).toList()));
                text.write('\n');
            }
        }
        text.flush();
    }

    /** A name in double quotes if it holds a comma, a quote or a line break. */
    private static String cell(String name) {
        boolean quote = name.indexOf(',') >= 0 || name.indexOf('"') >= 0 || name.indexOf('\n') >= 0
                || name.indexOf('\r') >= 0;
        return quote ? "\"" + name.replace("\"", "\"\"") + "\"" : name;
    }

    private static void writeJson(OutputStream out, List<String> columns, long total, Rows rows) throws IOException {
        try (JsonGenerator json = JSON.getFactory().createGenerator(out)) {
            json.writeStartObject();
            json.writeArrayFieldStart("columns");
            for (String column : columns) {
                json.writeString(column);
            }
            json.writeEndArray();
            json.writeArrayFieldStart("rows");
            for (long offset = 0; offset < total; offset += EXPORT_PAGE) {
                for (List<Double> row : rows.page(offset)) {
                    json.writeStartArray();
                    for (Double value : row) {
                        if (value == null || value.isNaN() || value.isInfinite()) {
                            json.writeNull();
                        } else {
                            json.writeNumber(value);
                        }
                    }
                    json.writeEndArray();
                }
            }
            json.writeEndArray();
            json.writeEndObject();
        }
    }

    /** One page of rows from this offset. */
    @FunctionalInterface
    private interface Rows {
        List<List<Double>> page(long offset);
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
