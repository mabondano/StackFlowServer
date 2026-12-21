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
package com.merlab.stackflow.adapter.jakarta.stack;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.stack.RpnEvaluateDTO;
import com.merlab.stackflow.contract.stack.RpnResultDTO;
import com.merlab.stackflow.contract.stack.StackApplyDTO;
import com.merlab.stackflow.contract.stack.StackExamples;
import com.merlab.stackflow.contract.stack.StackPushDTO;
import com.merlab.stackflow.contract.stack.StackSessionDTO;
import com.merlab.stackflow.contract.stack.StackSnapshotDTO;
import com.merlab.stackflow.rpn.RPNStackService;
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
import java.time.Instant;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code /stack} (E2.5, DISENO_REST_UNIFICADO Annex A.3): RPN calculations with MerLabCore. Thin: {@link RPNStackService}
 * does the work, {@link StackMapper} converts.
 */
@Path(ApiPaths.Stack.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Stack", description = "Calculations with MerLabCore in RPN: first the values, then the operation. "
        + "a b + adds two "
        + "signals, a 3 movavg smooths one. Either a whole expression at once, or step by step on a stack that stays in the "
        + "memory of the server. The answers are numbers; the client draws them.")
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
public class StackResource {

    private static final String ID = "Id of the session, from the answer of POST /stack/sessions";

    private final RPNStackService stacks;

    @Inject
    public StackResource(RPNStackService stacks) {
        this.stacks = stacks;
    }

    @POST
    @Path(ApiPaths.Stack.EVALUATE)
    @Operation(summary = "Calculate an RPN expression", description = "inputs lie on the stack at the "
            + "beginning; variables are "
            + "called by name. Between them: operations of MerLabCore, numbers, true, false, texts in quotes, "
            + "and pad, which "
            + "makes the next + fill up the shorter signal with zeros. plot does not draw: plots gives title and values. "
            + "save stores a signal in the database; saved gives its reference. If the expression fails, nothing is stored.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = RpnEvaluateDTO.class),
            examples = {
                @ExampleObject(name = "variables", summary = "Add two signals, then the mean: 27.5",
                        value = StackExamples.EVALUATE_VARIABLES),
                @ExampleObject(name = "prices", summary = "Moving average of prices over 3 days",
                        value = StackExamples.EVALUATE_PRICES),
                @ExampleObject(name = "sine", summary = "Generate a sine wave of 8 values",
                        value = StackExamples.EVALUATE_SINE),
                @ExampleObject(name = "dup", summary = "Two averages of the same prices: dup copies, swap changes the order",
                        value = StackExamples.EVALUATE_DUP),
                @ExampleObject(name = "rsi", summary = "An indicator: the RSI of the last prices, from 0 to 100",
                        value = StackExamples.EVALUATE_RSI),
                @ExampleObject(name = "plot", summary = "The numbers of two charts", value = StackExamples.EVALUATE_PLOT),
                @ExampleObject(name = "fft", summary = "Spectrum of an impulse", value = StackExamples.EVALUATE_FFT),
                @ExampleObject(name = "save", summary = "Store the smoothed prices in the database",
                        value = StackExamples.EVALUATE_SAVE)}))
    @APIResponse(responseCode = "200", description = "What lies on the stack at the end, bottom first",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RpnResultDTO.class),
                    examples = {@ExampleObject(name = "variables", summary = "The mean",
                            value = StackExamples.RESULT_VARIABLES),
                        @ExampleObject(name = "fft", summary = "Complex numbers as [re, im]",
                            value = StackExamples.RESULT_FFT)}))
    @APIResponse(responseCode = "400", description = "An unknown token, or an operation cannot work with its arguments",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "expression", summary = "There is no operation plus",
                            value = StackExamples.ERROR_EXPRESSION)))
    @APIResponse(responseCode = "404", description = "A reference such as signal:12 to data that does not exist, or "
            + "is not yours and you are no ADMIN",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "reference", summary = "Unknown signal",
                            value = StackExamples.ERROR_REFERENCE)))
    public RpnResultDTO evaluate(@Valid @NotNull RpnEvaluateDTO body, @Context SecurityContext security) {
        return StackMapper.toDTO(stacks.evaluate(name(security), body.expression(),
                StackMapper.toElements("inputs", body.inputs()), StackMapper.toVariables(body.variables())));
    }

    @POST
    @Path(ApiPaths.Stack.SESSIONS)
    @Consumes(MediaType.WILDCARD)
    @Operation(summary = "Create a stack session", description = "An empty stack of your own. It ends at "
            + "expiresAt, which every "
            + "call moves forward, or when the server restarts. Delete it when you have finished.")
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StackSessionDTO.class),
                    examples = @ExampleObject(name = "session", summary = "An empty stack",
                            value = StackExamples.SESSION_EMPTY)))
    @APIResponse(responseCode = "409", description = "You have too many sessions",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "tooMany", summary = "The limit is reached",
                            value = StackExamples.ERROR_TOO_MANY_SESSIONS)))
    public Response createSession(@Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(StackMapper.toDTO(stacks.createSession(name(security)))).build();
    }

    @GET
    @Path(ApiPaths.Stack.SESSION)
    @Operation(summary = "Get a stack session", description = "Only the element on top; snapshot gives the whole stack.")
    @APIResponse(responseCode = "200", description = "The session",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StackSessionDTO.class),
                    examples = @ExampleObject(name = "session", summary = "Two elements",
                            value = StackExamples.SESSION_PUSHED)))
    @APIResponse(responseCode = "404", description = "No such session: never created, expired, deleted, or it "
            + "belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown session",
                            value = StackExamples.ERROR_NOT_FOUND)))
    public StackSessionDTO getSession(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) String id,
            @Context SecurityContext security) {
        return StackMapper.toDTO(stacks.get(name(security), id));
    }

    @POST
    @Path(ApiPaths.Stack.SESSION_PUSH)
    @Operation(summary = "Push elements", description = "The last one ends on top. All or none.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = StackPushDTO.class),
            examples = @ExampleObject(name = "prices", summary = "Prices, and the window for movavg",
                    value = StackExamples.PUSH)))
    @APIResponse(responseCode = "200", description = "The session after it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StackSessionDTO.class),
                    examples = @ExampleObject(name = "session", summary = "Two elements",
                            value = StackExamples.SESSION_PUSHED)))
    @APIResponse(responseCode = "400", description = "A value does not fit its type",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "value", summary = "A signal is a list of numbers",
                            value = StackExamples.ERROR_VALUE)))
    @APIResponse(responseCode = "404", description = "No such session: never created, expired, deleted, or it "
            + "belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {@ExampleObject(name = "notFound", summary = "Unknown session",
                            value = StackExamples.ERROR_NOT_FOUND),
                        @ExampleObject(name = "reference", summary = "Unknown signal",
                            value = StackExamples.ERROR_REFERENCE)}))
    @APIResponse(responseCode = "409", description = "The stack would become too large",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "full", summary = "Too many elements",
                            value = StackExamples.ERROR_FULL)))
    public StackSessionDTO push(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) String id,
            @Valid @NotNull StackPushDTO body, @Context SecurityContext security) {
        return StackMapper.toDTO(stacks.push(name(security), id, StackMapper.toElements("elements", body.elements())));
    }

    @POST
    @Path(ApiPaths.Stack.SESSION_POP)
    @Consumes(MediaType.WILDCARD)
    @Operation(summary = "Take the top element away", description = "Get the session first if you need it.")
    @APIResponse(responseCode = "200", description = "The session after it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StackSessionDTO.class),
                    examples = @ExampleObject(name = "session", summary = "One element left",
                            value = StackExamples.SESSION_APPLIED)))
    @APIResponse(responseCode = "404", description = "No such session: never created, expired, deleted, or it "
            + "belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown session",
                            value = StackExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The stack is empty",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "empty", summary = "Nothing to take",
                            value = StackExamples.ERROR_EMPTY)))
    public StackSessionDTO pop(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) String id,
            @Context SecurityContext security) {
        return StackMapper.toDTO(stacks.pop(name(security), id));
    }

    @POST
    @Path(ApiPaths.Stack.SESSION_APPLY)
    @Operation(summary = "Run an operation on the stack", description = "It takes its arguments from the top "
            + "and puts its result "
            + "there. If it fails, the stack stays as it was.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = StackApplyDTO.class),
            examples = @ExampleObject(name = "movavg", summary = "Moving average: needs a signal and, on top, the window",
                    value = StackExamples.APPLY)))
    @APIResponse(responseCode = "200", description = "The session after it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StackSessionDTO.class),
                    examples = @ExampleObject(name = "session", summary = "The smoothed prices",
                            value = StackExamples.SESSION_APPLIED)))
    @APIResponse(responseCode = "400", description = "There is no such operation",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "token", summary = "Unknown operation",
                            value = StackExamples.ERROR_TOKEN)))
    @APIResponse(responseCode = "404", description = "No such session: never created, expired, deleted, or it "
            + "belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown session",
                            value = StackExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The operation cannot work with what lies on the stack, "
            + "or the server cannot do this yet",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "tooFew", summary = "Push the window first",
                            value = StackExamples.ERROR_TOO_FEW)))
    public StackSessionDTO apply(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) String id,
            @Valid @NotNull StackApplyDTO body, @Context SecurityContext security) {
        return StackMapper.toDTO(stacks.apply(name(security), id, body.token(), StackMapper.toOptions(body.params())));
    }

    @GET
    @Path(ApiPaths.Stack.SESSION_SNAPSHOT)
    @Operation(summary = "Get the whole stack", description = "Bottom first.")
    @APIResponse(responseCode = "200", description = "The stack at this moment",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StackSnapshotDTO.class),
                    examples = @ExampleObject(name = "snapshot", summary = "Two elements",
                            value = StackExamples.SNAPSHOT)))
    @APIResponse(responseCode = "404", description = "No such session: never created, expired, deleted, or it "
            + "belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown session",
                            value = StackExamples.ERROR_NOT_FOUND)))
    public StackSnapshotDTO snapshot(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) String id,
            @Context SecurityContext security) {
        return StackMapper.toSnapshotDTO(stacks.get(name(security), id), Instant.now());
    }

    @DELETE
    @Path(ApiPaths.Stack.SESSION)
    @Operation(summary = "Delete a stack session")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such session: never created, expired, deleted, or it "
            + "belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown session",
                            value = StackExamples.ERROR_NOT_FOUND)))
    public Response deleteSession(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) String id,
            @Context SecurityContext security) {
        stacks.deleteSession(name(security), id);
        return Response.noContent().build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }
}
