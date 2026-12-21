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

import com.merlab.stackflow.application.ml.LocalModelService;
import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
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
import java.util.Map;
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
    private final LentData lent;
    private final SignalStore signals;
    private final StackLimitsBean limits;
    private final ProgramCheck program;
    private final PipelineRunner runner;
    private final BatchProcessorService batch;
    private final LocalModelService models;

    @Inject
    public PipelineExecutorBean(PipelineService pipelines, UserDao users, DataManagerService data, LentData lent,
            SignalStore signals, StackLimitsBean limits, MerLabCorePort merLabCore, MLCoreService mlCore,
            BatchProcessorService batch, MerlynixSteps merlynix, LocalModelService models) {
        this.models = models;
        this.pipelines = pipelines;
        this.users = users;
        this.data = data;
        this.lent = lent;
        this.signals = signals;
        this.limits = limits;
        this.program = new ProgramCheck(merLabCore::listRpnOperations, merlynix);
        this.runner = new PipelineRunner(merLabCore, mlCore, merlynix);
        this.batch = batch;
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
        if (request.batch() != null) {
            batch.check(toRun.pipeline().program());
        }
        nothingMissing("The pipeline of project " + request.projectId(), missing(username, admin, toRun, request));
        return toRun;
    }

    private static void nothingMissing(String what, List<ErrorDetail> missing) {
        if (!missing.isEmpty()) {
            throw new ConflictException(what + " cannot run; missing: "
                    + missing.stream().map(ErrorDetail::field).collect(Collectors.joining(", ")), missing);
        }
    }

    @Override
    public List<ErrorDetail> missing(String username, boolean admin, ProgramToRun toRun, PipelineRunRequest request) {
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
            if (!lent.mayUse(ref, username, admin, toRun)) {
                missing.add(new ErrorDetail(ref, "does not exist, or it is not lent in this project"));
            }
        }
        return missing;
    }

    @Override
    public PipelineRun run(String username, PipelineRunRequest request, StepListener listener) {
        boolean admin = isAdmin(username);
        ProgramToRun toRun = ready(username, admin, request);
        List<UsedData> used = new ArrayList<>();
        PipelineOutcome outcome = calculate(username, admin, toRun, request, used, listener);
        return new PipelineRun(request.projectId(), toRun.pipeline().version(), toRun.pipeline().program(),
                request.config(), used, outcome);
    }

    @Override
    public PipelineOutcome runSteps(String username, PipelineDefinition steps, List<StackElement> stack,
            Map<String, Object> config, StepListener listener) {
        boolean admin = isAdmin(username);
        PipelineRunRequest request = new PipelineRunRequest(0, null, List.of(), config, stack);
        validate(request);
        ProgramToRun toRun = new ProgramToRun(new SavedPipeline(0, null, false, steps, null, null), username, Set.of());
        nothingMissing("The step", missing(username, admin, toRun, request));
        return calculate(username, admin, toRun, request, new ArrayList<>(), listener);
    }

    @Override
    public PipelineTrace trace(String username, boolean admin, PipelineDefinition steps, PipelineRunRequest request) {
        ProgramToRun toRun = pipelines.toTry(username, admin, request.projectId(), steps);
        validate(request);
        nothingMissing("These steps", missing(username, admin, toRun, request));
        StepStorage storage = new Storage(username, admin, toRun, new ArrayList<>()) {
            @Override
            public String save(StackElement element, String target) {
                return "not-saved";
            }

            @Override
            public <T> T together(Supplier<T> work) {
                return work.get();
            }
        };
        StackSession stack = stack(request, storage);
        List<StackElement> start = stack.snapshot();
        TraceListener listener = new TraceListener(MerLabCorePort.MAX_VALUES, TraceListener.LONGEST);
        try {
            runner.run(toRun.pipeline().program(), stack, request.config(), storage, listener);
        } catch (StepFailedException e) {
            // the last step of the answer says it
        }
        return new PipelineTrace(start, listener.steps(toRun.pipeline().program().steps().size()));
    }

    /** With the roles of today. */
    private boolean isAdmin(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        Set<String> roles = user == null ? Set.of()
                : user.getRolesList().stream().map(Roles::getName).collect(Collectors.toSet());
        boolean admin = roles.contains(ADMIN);
        if (!admin && !roles.contains(ANALYST)) {
            throw new ForbiddenException("Only an ANALYST or an ADMIN may run a pipeline");
        }
        return admin;
    }

    private PipelineOutcome calculate(String username, boolean admin, ProgramToRun toRun, PipelineRunRequest request,
            List<UsedData> used, StepListener listener) {
        StepStorage storage = new Storage(username, admin, toRun, used);
        if (request.batch() != null) {
            List<StackElement> all = new ArrayList<>(request.stackSnapshot());
            request.data().forEach(ref -> all.add(storage.load(ref)));
            return batch.run(toRun.pipeline().program(), all, request.config(), request.batch(), storage, listener);
        }
        return runner.run(toRun.pipeline().program(), stack(request, storage), request.config(), storage, listener);
    }

    private StackSession stack(PipelineRunRequest request, StepStorage storage) {
        StackSession stack = new StackSession(UUID.randomUUID().toString(), limits.maxDepth(), MerLabCorePort.MAX_VALUES);
        stack.push(request.stackSnapshot());
        for (String ref : request.data()) {
            stack.push(List.of(storage.load(ref)));
        }
        return stack;
    }

    /** The data of one run. */
    private class Storage implements StepStorage {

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
            if (!lent.mayUse(ref, username, admin, toRun)) {
                throw new NotFoundException(ref + " does not exist, or it is not lent in this project");
            }
            StackElement element = data.load(username, true, ref); // allowed above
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
        public StackElement predict(long model, StackElement input) {
            return models.predict(username, admin, model, null, List.of(input)).outputs().get(0);
        }

        @Override
        public <T> T together(Supplier<T> work) {
            return signals.together(work);
        }
    }
}
