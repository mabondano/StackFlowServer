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

import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.adapter.jakarta.job.JobMapper;
import com.merlab.stackflow.application.data.DataImportJobHandler;
import com.merlab.stackflow.application.data.DataImportService;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.data.ImportDTO;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongFunction;

/**
 * The shared part of {@code POST /signals/import} and {@code POST /datasets/import} (F3.6): a small file is imported
 * at once (201), a large one by a {@code DATA_IMPORT} job (202).
 */
@ApplicationScoped
public class DataImports {

    private final DataImportService imports;
    private final OrchestratorService orchestrator;
    private final JobQueueService jobs;

    @Inject
    public DataImports(DataImportService imports, OrchestratorService orchestrator, JobQueueService jobs) {
        this.imports = imports;
        this.orchestrator = orchestrator;
        this.jobs = jobs;
    }

    Response start(ImportDTO body, ElementType target, SecurityContext security, HttpHeaders headers, UriInfo uri,
            String resource, LongFunction<Object> created) {
        String user = security.getUserPrincipal().getName();
        boolean admin = security.isUserInRole(Roles.ADMIN);
        Map<String, Object> options = body.options() == null ? Map.of() : body.options();
        if (imports.check(user, admin, target, body.fileId(), body.format(), options)) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(DataImportJobHandler.TARGET, target.name());
            payload.put(DataImportJobHandler.FILE_ID, body.fileId());
            payload.put(DataImportJobHandler.FORMAT, body.format());
            payload.put(DataImportJobHandler.OPTIONS, options);
            JobId id = orchestrator.scheduleJob(JobType.DATA_IMPORT, payload,
                    headers.getHeaderString(CorrelationIds.HEADER), user);
            return Response.accepted(JobMapper.toDTO(jobs.get(user, admin, id)))
                    .location(uri.getBaseUriBuilder().path(ApiPaths.Jobs.RESOURCE).path(id.toString()).build())
                    .build();
        }
        String ref = imports.run(user, admin, target, body.fileId(), body.format(), options);
        long id = Long.parseLong(ref.substring(ref.indexOf(':') + 1));
        return Response.status(Response.Status.CREATED).entity(created.apply(id))
                .location(uri.getBaseUriBuilder().path(resource).path(Long.toString(id)).build()).build();
    }
}
