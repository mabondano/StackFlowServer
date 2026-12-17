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
package com.merlab.stackflow.adapter.jakarta.operation;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.adapter.jakarta.stack.StackMapper;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.contract.operation.OperationDTO;
import com.merlab.stackflow.contract.operation.OperationExamples;
import com.merlab.stackflow.contract.operation.OperationExecuteDTO;
import com.merlab.stackflow.contract.operation.OperationResultDTO;
import com.merlab.stackflow.contract.operation.OperationSources;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.registry.OperationRegistry;
import com.merlab.stackflow.rpn.RPNStackService;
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

/**
 * {@code /operations} (E3.2, DISENO_REVISION_3 §12): everything the server can do. Thin: {@link OperationRegistry} has the
 * list, {@link RPNStackService} runs one (E3.3), {@link OperationMapper} and {@link StackMapper} convert.
 */
@Path(ApiPaths.Operations.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.VIEWER)
@Tag(name = "Operations", description = "Everything the server can do, with a description of each: the RPN operations of "
        + "MerLabCore, such as fft, and the classes of its algorithm catalog.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
public class OperationResource {

    private final OperationRegistry registry;
    private final RPNStackService stacks;

    @Inject
    public OperationResource(OperationRegistry registry, RPNStackService stacks) {
        this.registry = registry;
        this.stacks = stacks;
    }

    @GET
    @Operation(summary = "Search the operations", description = "First the RPN operations, then the algorithms, then "
            + "those of the plugins and the functions of the saved Merlynix programs. "
            + "All conditions apply together; without any, you get everything.")
    @APIResponse(responseCode = "200", description = "One page of what was found, possibly nothing",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = OperationDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "filters", summary = "q=filter, source=MERLABCORE_RPN",
                            value = OperationExamples.PAGE)))
    @APIResponse(responseCode = "400", description = "source, offset or limit is wrong",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "source", summary = "Unknown source",
                            value = OperationExamples.ERROR_SOURCE)))
    public PageDTO<OperationDTO> search(
            @Parameter(description = "Words that must all appear in the token, name, category or description, such as "
                    + "filter or kmeans; empty for all")
            @QueryParam("q") String q,
            @Parameter(description = "Only this category, such as Filter, Statistics or ml; empty for all")
            @QueryParam("category") String category,
            @Parameter(description = "Only from there; empty for all", schema = @Schema(enumeration = {
                    OperationSources.MERLABCORE_RPN, OperationSources.STACK, OperationSources.MERLABCORE_ALGORITHM,
                    OperationSources.PLUGIN, OperationSources.MERLYNIX}))
            @QueryParam("source") String source,
            @Parameter(description = "Position of the first operation, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Operations per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit) {
        return OperationMapper.toPage(registry.search(OperationMapper.toQuery(q, category, source)), offset, limit);
    }

    @GET
    @Path(ApiPaths.Operations.BY_TOKEN)
    @Operation(summary = "Get an operation", description = "In a URL, / is written %2F; Swagger UI does it for you.")
    @APIResponse(responseCode = "200", description = "The operation",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = OperationDTO.class),
                    examples = @ExampleObject(name = "fft", summary = "The spectrum of a signal",
                            value = OperationExamples.FFT)))
    @APIResponse(responseCode = "404", description = "No such operation; upper and lower case count",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown token",
                            value = OperationExamples.ERROR_NOT_FOUND)))
    public OperationDTO get(@Parameter(description = "Token of the operation, from GET /operations", example = "fft")
            @PathParam(ApiPaths.Params.TOKEN) String token) {
        return OperationMapper.toDTO(registry.get(token));
    }

    @POST
    @Path(ApiPaths.Operations.EXECUTE)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ANALYST)
    @Operation(summary = "Run one operation", description = "Needs the role ANALYST. inputs are the values it takes, in the "
            + "order of its example; arity says how many. For several operations in a row use POST /stack/evaluate. "
            + "params is only for + - * /: alignment PAD_WITH_ZEROS fills up the shorter signal with zeros; variant chooses "
            + "another class of MerLabCore, such as AddOpSimpleAlternative for +.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = OperationExecuteDTO.class))) // examples: SwaggerExamplesFilter
    @APIResponse(responseCode = "200", description = "What the operation leaves, bottom first",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = OperationResultDTO.class),
                    examples = {
                        @ExampleObject(name = "fft", summary = "Complex numbers as [re, im]",
                                value = OperationExamples.RESULT_FFT),
                        @ExampleObject(name = "plus", summary = "The sum", value = OperationExamples.RESULT_PLUS)}))
    @APIResponse(responseCode = "400", description = "Too few or too many inputs, or the operation cannot work with them",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "inputs", summary = "+ with one signal",
                            value = OperationExamples.ERROR_INPUTS)))
    @APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "forbidden", summary = "A viewer calls it",
                            value = AuthExamples.ERROR_FORBIDDEN)))
    @APIResponse(responseCode = "404", description = "No such operation; upper and lower case count",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown token",
                            value = OperationExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The server cannot do this: an algorithm, or stored data",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "algorithm", summary = "An algorithm",
                            value = OperationExamples.ERROR_ALGORITHM)))
    public OperationResultDTO execute(@Parameter(description = "Token of an RPN operation, from GET /operations",
            example = "fft") @PathParam(ApiPaths.Params.TOKEN) String token, @Valid @NotNull OperationExecuteDTO body,
            @Context SecurityContext security) {
        OperationDescriptor operation = registry.get(token);
        return new OperationResultDTO(StackMapper.toDTOs(stacks.execute(security.getUserPrincipal().getName(), operation,
                StackMapper.toElements("inputs", body.inputs()), StackMapper.toOptions(body.params()))));
    }
}
