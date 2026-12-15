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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.pipeline.PipelineRun.UsedData;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.SignalStore;
import com.merlab.stackflow.rpn.StackLimitsBean;
import com.merlab.stackflow.rpn.StackSession;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * {@link PipelineExecutor}. It has no transaction: a calculation may take long, and each part of the database work has its
 * own.
 */
@ApplicationScoped
public class PipelineExecutorBean implements PipelineExecutor {

    private static final String ADMIN = "ADMIN";
    private static final String ANALYST = "ANALYST";

    private final PipelineService pipelines;
    private final UserDao users;
    private final DataManagerService data;
    private final SignalStore signals;
    private final StackLimitsBean limits;
    private final ProgramCheck program;
    private final PipelineRunner runner;

    @Inject
    public PipelineExecutorBean(PipelineService pipelines, UserDao users, DataManagerService data, SignalStore signals,
            StackLimitsBean limits, MerLabCorePort merLabCore, MLCoreService mlCore) {
        this.pipelines = pipelines;
        this.users = users;
        this.data = data;
        this.signals = signals;
        this.limits = limits;
        this.program = new ProgramCheck(merLabCore.listRpnOperations());
        this.runner = new PipelineRunner(merLabCore, mlCore);
    }

    @Override
    public void validate(PipelineRunRequest request) {
        program.checkConfig(request.config());
    }

    @Override
    public PipelineRunRequest check(String username, boolean admin, PipelineRunRequest request) {
        return request.withVersion(ready(username, admin, request).pipeline().version());
    }

    private ProgramToRun ready(String username, boolean admin, PipelineRunRequest request) {
        ProgramToRun toRun = pipelines.toRun(username, admin, request.projectId(), request.version());
        validate(request);
        List<ErrorDetail> missing = new ArrayList<>();
        for (String name : program.missing(toRun.pipeline().program(), request.config().keySet(),
                request.stackSnapshot().size() + request.data().size())) {
            missing.add(new ErrorDetail(name, switch (name) {
                case ProgramCheck.STEPS -> "the pipeline has no steps; save it first";
                case ProgramCheck.DATA -> "the first operation needs more on the stack";
                default -> "the program uses this name";
            }));
        }
        Set<String> refs = new LinkedHashSet<>(request.data());
        refs.addAll(PipelineServiceBean.loads(toRun.pipeline().program()));
        for (String ref : refs) {
            if (reader(ref, username, admin, toRun) == null) {
                missing.add(new ErrorDetail(ref, "does not exist, or it is not lent in this project"));
            }
        }
        if (!missing.isEmpty()) {
            throw new ConflictException("The pipeline of project " + request.projectId() + " cannot run; missing: "
                    + missing.stream().map(ErrorDetail::field).collect(Collectors.joining(", ")), missing);
        }
        return toRun;
    }

    /** With whose name the data is read: the user, or the owner of the project who lends it; {@code null} if nobody may. */
    private String reader(String ref, String username, boolean admin, ProgramToRun toRun) {
        String owner;
        try {
            owner = data.owner(ref);
        } catch (NotFoundException e) {
            return null;
        }
        if (admin || username.equals(owner)) {
            return username;
        }
        return toRun.lent().contains(ref) && toRun.owner().equals(owner) ? owner : null;
    }

    @Override
    public PipelineRun run(String username, PipelineRunRequest request, StepListener listener) {
        Users user = username == null ? null : users.findByUsername(username);
        Set<String> roles = user == null ? Set.of()
                : user.getRolesList().stream().map(Roles::getName).collect(Collectors.toSet());
        boolean admin = roles.contains(ADMIN);
        if (!admin && !roles.contains(ANALYST)) {
            throw new ForbiddenException("Only an ANALYST or an ADMIN may run a pipeline");
        }
        ProgramToRun toRun = ready(username, admin, request);
        List<UsedData> used = new ArrayList<>();
        StepStorage storage = new Storage(username, admin, toRun, used);
        StackSession stack = new StackSession(UUID.randomUUID().toString(), limits.maxDepth(), MerLabCorePort.MAX_VALUES);
        stack.push(request.stackSnapshot());
        for (String ref : request.data()) {
            stack.push(List.of(storage.load(ref)));
        }
        PipelineOutcome outcome = runner.run(toRun.pipeline().program(), stack, request.config(), storage, listener);
        return new PipelineRun(request.projectId(), toRun.pipeline().version(), toRun.pipeline().program(),
                request.config(), used, outcome);
    }

    /** The data of one run. */
    private final class Storage implements StepStorage {

        private final String username;
        private final boolean admin;
        private final ProgramToRun toRun;
        private final List<UsedData> used;

        private Storage(String username, boolean admin, ProgramToRun toRun, List<UsedData> used) {
            this.username = username;
            this.admin = admin;
            this.toRun = toRun;
            this.used = used;
        }

        @Override
        public StackElement load(String ref) {
            String reader = reader(ref, username, admin, toRun);
            if (reader == null) {
                throw new NotFoundException(ref + " does not exist, or it is not lent in this project");
            }
            StackElement element = data.load(reader, admin, ref);
            UsedData now = new UsedData(ref, DataFingerprint.of(element));
            if (!used.contains(now)) {
                used.add(now);
            }
            return element;
        }

        @Override
        public String save(StackElement element, String target) {
            return target == null ? signals.save(username, element) : data.save(username, element, target);
        }

        @Override
        public <T> T together(Supplier<T> work) {
            return signals.together(work);
        }
    }
}
