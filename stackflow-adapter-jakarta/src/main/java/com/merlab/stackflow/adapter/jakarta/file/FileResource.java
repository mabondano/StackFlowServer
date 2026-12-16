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
package com.merlab.stackflow.adapter.jakarta.file;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.file.FileExamples;
import com.merlab.stackflow.contract.file.StoredFileDTO;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.storage.file.FileStorageService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.StreamingOutput;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
 * Upload and download any file (F1.3, DISENO_REVISION_3 §6). A user sees and deletes only the own files; an ADMIN
 * sees and deletes all. The form is read by {@link MultipartReader}, in pure Java.
 */
@Path(ApiPaths.Files.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Files", description = "Upload and download files such as WAV, PNG or CSV. You see only your files; an "
        + "ADMIN sees all.")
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
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls /files",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class FileResource {

    /** The name of the part with the file in the form of {@code POST /files}. */
    public static final String PART = "file";

    private static final String ID = "Id of the file, from GET /files or the answer of POST /files";

    private final FileStorageService files;

    @Inject
    public FileResource(FileStorageService files) {
        this.files = files;
    }

    /** The form of {@code POST /files}, for Swagger: one part with the bytes. */
    @Schema(name = "FileUpload")
    public static class Upload {
        @Schema(type = SchemaType.STRING, format = "binary", description = "The file", required = true)
        public String file;
    }

    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Operation(summary = "Upload a file",
            description = "A form with one part named file. Name and type come from the part; folders in front of "
                    + "the name are dropped. Largest file: stackflow.storage.maxBytes (100 MiB).")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA,
            schema = @Schema(implementation = Upload.class)))
    @APIResponse(responseCode = "201", description = "Stored",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StoredFileDTO.class),
                    examples = @ExampleObject(name = "file", summary = "A WAV file", value = FileExamples.FILE)))
    @APIResponse(responseCode = "400", description = "No part named file, a wrong name or type, or too large",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "noFile", summary = "No file", value = FileExamples.ERROR_NO_FILE),
                        @ExampleObject(name = "tooLarge", summary = "Too large",
                                value = FileExamples.ERROR_TOO_LARGE)}))
    public Response upload(@Parameter(hidden = true) InputStream body,
            @Parameter(hidden = true) @HeaderParam(HttpHeaders.CONTENT_TYPE) String contentType,
            @Context SecurityContext security) {
        try (body) {
            MultipartReader.Part part = MultipartReader.find(body, contentType, PART);
            if (part == null) {
                throw new ValidationFailedException("The form needs a part named " + PART);
            }
            StoredFile stored = files.store(part.content(), part.fileName() == null ? PART : part.fileName(),
                    part.mediaType(), name(security));
            return Response.status(Response.Status.CREATED).entity(toDTO(stored)).build();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @GET
    @Operation(summary = "List my files", description = "Your files, ordered by id; an ADMIN gets all.")
    @APIResponse(responseCode = "200", description = "The files, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = StoredFileDTO.class),
                    examples = @ExampleObject(name = "files", summary = "A WAV and a PNG", value = FileExamples.LIST)))
    public List<StoredFileDTO> list(@Context SecurityContext security) {
        return files.list(admin(security) ? null : name(security)).stream().map(FileResource::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.Files.BY_ID)
    @Operation(summary = "Get the metadata of a file")
    @APIResponse(responseCode = "200", description = "The file",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StoredFileDTO.class),
                    examples = @ExampleObject(name = "file", summary = "A WAV file", value = FileExamples.FILE)))
    @APIResponse(responseCode = "404", description = "No such file, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = FileExamples.ERROR_NOT_FOUND)))
    public StoredFileDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return toDTO(visible(id, security));
    }

    @GET
    @Path(ApiPaths.Files.CONTENT)
    @Produces({MediaType.APPLICATION_OCTET_STREAM, MediaType.APPLICATION_JSON})
    @Operation(summary = "Download a file", description = "The bytes, with the type and the name of the upload.")
    @APIResponse(responseCode = "200", description = "The bytes",
            content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM,
                    schema = @Schema(type = SchemaType.STRING, format = "binary")))
    @APIResponse(responseCode = "404", description = "No such file, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = FileExamples.ERROR_NOT_FOUND)))
    public Response content(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return download(files, visible(id, security));
    }

    /** The bytes with the type and the name of the upload. */
    public static Response download(FileStorageService files, StoredFile file) {
        StreamingOutput bytes = out -> {
            try (InputStream in = files.open(Long.parseLong(file.id()))) {
                in.transferTo(out);
            }
        };
        return Response.ok(bytes, file.mediaType()).header(HttpHeaders.CONTENT_LENGTH, file.sizeBytes())
                .header("Content-Disposition", "attachment; filename*=UTF-8''"
                        + URLEncoder.encode(file.fileName(), StandardCharsets.UTF_8).replace("+", "%20"))
                .build();
    }

    @DELETE
    @Path(ApiPaths.Files.BY_ID)
    @Operation(summary = "Delete a file", description = "Its bytes go when no other file has the same ones.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such file, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = FileExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        visible(id, security);
        files.delete(id);
        return Response.noContent().build();
    }

    /** The file, if the caller may see it; else the same 404 as for an unknown id. */
    private StoredFile visible(long id, SecurityContext security) {
        StoredFile file = files.find(id);
        if (!admin(security) && !name(security).equals(file.owner())) {
            throw new NotFoundException("File not found: " + id);
        }
        return file;
    }

    static StoredFileDTO toDTO(StoredFile file) {
        return new StoredFileDTO(file.id(), file.fileName(), file.mediaType(), file.sizeBytes(), file.sha256(),
                file.createdAt() == null ? null : file.createdAt().toString(), file.origin());
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
