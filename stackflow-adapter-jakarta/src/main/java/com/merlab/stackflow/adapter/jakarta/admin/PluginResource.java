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
package com.merlab.stackflow.adapter.jakarta.admin;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.plugin.PluginDTO;
import com.merlab.stackflow.contract.plugin.PluginExamples;
import com.merlab.stackflow.contract.plugin.PluginRegisterDTO;
import com.merlab.stackflow.registry.plugin.PluginManagerService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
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

/** {@code /admin/plugins} (L1.5). Thin: {@link PluginManagerService} does the work. */
@Path(ApiPaths.Admin.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ADMIN)
@Tag(name = "Plugins", description = "More operations and import formats from a jar, "
        + "without a restart. The code of a plugin can do everything the server can do: register only jars you trust.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role ADMIN",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "The role is missing",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class PluginResource {

    private final PluginManagerService plugins;

    @Inject
    public PluginResource(PluginManagerService plugins) {
        this.plugins = plugins;
    }

    @GET
    @Path(ApiPaths.Admin.PLUGINS)
    @Operation(summary = "List the plugins", description = "Needs the role ADMIN. provides says what each one added when it "
            + "was last loaded.")
    @APIResponse(responseCode = "200", description = "All plugins, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(type = SchemaType.ARRAY,
                    implementation = PluginDTO.class),
                    examples = {
                        @ExampleObject(name = "plugins", summary = "One plugin", value = PluginExamples.LIST)}))
    public List<PluginDTO> list() {
        return plugins.list().stream().map(PluginMapper::toDTO).toList();
    }

    @POST
    @Path(ApiPaths.Admin.PLUGINS)
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Register a plugin", description = "Needs the role ADMIN. First upload the jar with POST /files, "
            + "then copy id and sha256 from its answer to fileId and sha256. Registering is your approval of exactly this "
            + "jar; the server keeps a copy, so the uploaded file may be deleted. With enable=true it is also loaded at "
            + "once; look at state. A newer version: DELETE the old one and register the new one.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = PluginRegisterDTO.class),
            examples = @ExampleObject(name = "register", summary = "Register and enable; use your fileId and sha256",
                    value = PluginExamples.REGISTER)))
    @APIResponse(responseCode = "201", description = "Registered",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = PluginDTO.class),
                    examples = {
                        @ExampleObject(name = "enabled", summary = "It works", value = PluginExamples.ENABLED),
                        @ExampleObject(name = "failed", summary = "It is registered, but cannot be loaded",
                                value = PluginExamples.FAILED)}))
    @APIResponse(responseCode = "400", description = "The file is no plugin",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noPlugin", summary = "A jar without the entries of a plugin",
                            value = PluginExamples.ERROR_FILE)))
    @APIResponse(responseCode = "409", description = "Another checksum, or there is already a plugin with this name",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "checksum", summary = "Another checksum",
                            value = PluginExamples.ERROR_CHECKSUM)))
    @APIResponse(responseCode = "404", description = "No such file")
    public Response register(@Valid @NotNull PluginRegisterDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED).entity(PluginMapper.toDTO(
                plugins.register(name(security), body.fileId(), body.sha256(), body.enableOrDefault()))).build();
    }

    @POST
    @Path(ApiPaths.Admin.PLUGIN_ENABLE)
    @Operation(summary = "Enable a plugin",
            description = "Needs the role ADMIN. Loads it now and at each start of the server. "
            + "Its operations are in GET /operations and work in the stack, in pipelines and in scenarios. If it cannot be "
            + "loaded, state is FAILED and message says why.")
    @APIResponse(responseCode = "200", description = "The plugin; look at state",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = PluginDTO.class),
                    examples = {
                        @ExampleObject(name = "enabled", summary = "It works", value = PluginExamples.ENABLED),
                        @ExampleObject(name = "failed", summary = "It cannot be loaded", value = PluginExamples.FAILED)}))
    @APIResponse(responseCode = "404", description = "No such plugin",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = PluginExamples.ERROR_NOT_FOUND)))
    public PluginDTO enable(@Parameter(description = "Id of the plugin, from GET /admin/plugins")
            @PathParam(ApiPaths.Params.ID) long id, @Context SecurityContext security) {
        return PluginMapper.toDTO(plugins.enable(name(security), id));
    }

    @POST
    @Path(ApiPaths.Admin.PLUGIN_DISABLE)
    @Operation(summary = "Disable a plugin",
            description = "Needs the role ADMIN. Its operations and formats are gone at once; a "
            + "pipeline that uses one fails until the plugin is enabled again.")
    @APIResponse(responseCode = "200", description = "The plugin",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = PluginDTO.class),
                    examples = {
                        @ExampleObject(name = "disabled", summary = "Disabled", value = PluginExamples.DISABLED)}))
    @APIResponse(responseCode = "404", description = "No such plugin",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = PluginExamples.ERROR_NOT_FOUND)))
    public PluginDTO disable(@Parameter(description = "Id of the plugin, from GET /admin/plugins")
            @PathParam(ApiPaths.Params.ID) long id, @Context SecurityContext security) {
        return PluginMapper.toDTO(plugins.disable(name(security), id));
    }

    @DELETE
    @Path(ApiPaths.Admin.PLUGIN)
    @Operation(summary = "Delete a plugin",
            description = "Needs the role ADMIN. Disables it and deletes the copy of its jar.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such plugin",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = PluginExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = "Id of the plugin, from GET /admin/plugins")
            @PathParam(ApiPaths.Params.ID) long id, @Context SecurityContext security) {
        plugins.delete(name(security), id);
        return Response.noContent().build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }
}
