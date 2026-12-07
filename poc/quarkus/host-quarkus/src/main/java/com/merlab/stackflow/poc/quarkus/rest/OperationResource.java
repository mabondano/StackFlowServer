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
package com.merlab.stackflow.poc.quarkus.rest;

import com.merlab.stackflow.contract.operation.OperationExecuteDTO;
import com.merlab.stackflow.contract.operation.OperationResultDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import com.merlab.stackflow.poc.quarkus.port.SignalTransformPort;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * {@code POST /operations/{token}/execute} for the one operation of the PoC, {@code fft}, on an inline
 * {@code VECTOR} (contract {@link OperationExecuteDTO} and {@link OperationResultDTO}).
 */
@Path("/operations")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class OperationResource {

    /** Operations this PoC can execute. */
    static final Set<String> TOKENS = Set.of("fft");

    @Inject
    SignalTransformPort transforms;

    @POST
    @Path("/{token}/execute")
    public OperationResultDTO execute(@PathParam("token") String token, @NotNull @Valid OperationExecuteDTO request) {
        if (!TOKENS.contains(token)) {
            throw new NotFoundException("Unknown operation: " + token);
        }
        if (request.inputs().size() != 1) {
            throw new IllegalArgumentException("fft takes 1 input, got " + request.inputs().size());
        }
        StackElementDTO input = request.inputs().get(0);
        if (!"VECTOR".equals(input.type()) || !(input.value() instanceof List<?> values)) {
            throw new IllegalArgumentException("fft needs an inline VECTOR in this PoC");
        }
        List<Double> samples = new ArrayList<>(values.size());
        for (Object v : values) {
            if (!(v instanceof Number n)) {
                throw new IllegalArgumentException("VECTOR values must be numbers");
            }
            samples.add(n.doubleValue());
        }
        List<double[]> bins = transforms.fft(samples);
        return new OperationResultDTO(List.of(StackElementDTO.ofValue("COMPLEX_VECTOR", bins)));
    }
}
