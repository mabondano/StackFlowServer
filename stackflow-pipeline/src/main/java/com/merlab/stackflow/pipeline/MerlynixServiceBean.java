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

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.domain.merlynix.ProgramFunction;
import com.merlab.stackflow.domain.merlynix.ProgramParam;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.MerlynixProgram;
import com.merlab.stackflow.storage.dao.MerlynixProgramDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.MerlynixPrograms;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** {@link MerlynixService}. Without a transaction: each call of the DAO has its own, and a run calculates for long. */
@ApplicationScoped
public class MerlynixServiceBean implements MerlynixService {

    /** For longer ones there are the jobs. */
    static final int MAX_SECONDS = 60;

    private static final String CODE = MerlynixSteps.CODE;

    private final MerlynixProgramDao programs;
    private final MerlynixSteps merlynix;
    private final PipelineExecutor executor;
    private final DataManagerService data;
    private final UserDao users;
    private final MerLabCorePort merLabCore;
    private final Event<EntityChangedEvent> changes;

    @Inject
    public MerlynixServiceBean(MerlynixProgramDao programs, MerlynixSteps merlynix, PipelineExecutor executor,
            DataManagerService data, UserDao users, MerLabCorePort merLabCore, Event<EntityChangedEvent> changes) {
        this.merLabCore = merLabCore;
        this.changes = changes;
        this.programs = programs;
        this.merlynix = merlynix;
        this.executor = executor;
        this.data = data;
        this.users = users;
    }

    @Override
    public List<SavedMerlynix> list(int offset, int limit) {
        return programs.find(offset, limit).stream().map(MerlynixServiceBean::saved).toList();
    }

    @Override
    public long count() {
        return programs.count();
    }

    @Override
    public SavedMerlynix get(long id) {
        return saved(find(id));
    }

    private MerlynixPrograms find(long id) {
        MerlynixPrograms program = programs.findById(id);
        if (program == null) {
            throw new NotFoundException("Merlynix program not found: " + id);
        }
        return program;
    }

    @Override
    public SavedMerlynix create(String username, String name, String description, String code) {
        Instant now = now();
        MerlynixPrograms program = new MerlynixPrograms(user(username).getId(), now);
        fill(program, name, description, code, now);
        programs.save(program);
        changed(username, program, EntityChangedEvent.CREATE, "created");
        return saved(program);
    }

    @Override
    public SavedMerlynix update(String username, boolean admin, long id, String name, String description, String code) {
        MerlynixPrograms program = own(username, admin, id);
        fill(program, name, description, code, now());
        programs.update(program);
        changed(username, program, EntityChangedEvent.UPDATE, "changed");
        return saved(program);
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        MerlynixPrograms program = own(username, admin, id);
        programs.delete(program);
        changed(username, program, EntityChangedEvent.DELETE, "deleted");
    }

    private void changed(String by, MerlynixPrograms program, String action, String what) {
        changes.fire(new EntityChangedEvent(by, EntityChangedEvent.MERLYNIX, program.getId(), action,
                "Merlynix program " + program.getName() + " " + what));
    }

    private MerlynixPrograms own(String username, boolean admin, long id) {
        MerlynixPrograms program = find(id);
        if (!admin && !user(username).getId().equals(program.getCreatorId())) {
            throw new ForbiddenException("Only who has created the Merlynix program " + id + " or an ADMIN may change it");
        }
        return program;
    }

    private void fill(MerlynixPrograms program, String name, String description, String code, Instant now) {
        MerlynixProgram parsed = merlynix.parse(code, CODE);
        MerlynixPrograms other = programs.findByName(name);
        if (other != null && !other.getId().equals(program.getId())) {
            throw new ConflictException("There is already a Merlynix program " + other.getName()
                    + "; choose another name, or change it with PUT /merlynix/programs/" + other.getId());
        }
        Set<String> tokens = parsed.functions().stream().map(function -> name + "." + function.name())
                .collect(Collectors.toSet());
        merLabCore.listRpnOperations().stream().filter(operation -> operation.source() != OperationSource.MERLYNIX
                && tokens.contains(operation.token())).findFirst().ifPresent(operation -> {
                    throw new ConflictException("There is already an operation " + operation.token()
                            + "; choose another name");
                });
        program.fill(name, description, code, DataManagerServiceBean.write(signature(parsed)), now);
    }

    private static Map<String, Object> signature(MerlynixProgram program) {
        Map<String, Object> signature = new LinkedHashMap<>();
        signature.put("inputs", program.inputs());
        signature.put("params", program.params().stream().map(param -> Map.of("name", param.name(), "required",
                param.required())).toList());
        signature.put("outputs", program.outputs());
        signature.put("functions", program.functions().stream().map(function -> Map.of("name", function.name(),
                "parameters", function.parameters())).toList());
        return signature;
    }

    @SuppressWarnings("unchecked") // written by signature()
    static SavedMerlynix saved(MerlynixPrograms program) {
        Map<String, Object> signature = DataManagerServiceBean.object(program.getSignatureJson());
        return new SavedMerlynix(program.getId(), program.getName(), program.getDescription(), program.getCode(),
                (List<String>) signature.get("inputs"),
                ((List<Map<String, Object>>) signature.get("params")).stream()
                        .map(param -> new ProgramParam((String) param.get("name"), (Boolean) param.get("required")))
                        .toList(), ((Number) signature.get("outputs")).intValue(),
                ((List<Map<String, Object>>) signature.get("functions")).stream().map(function -> new ProgramFunction(
                        (String) function.get("name"), (List<String>) function.get("parameters"))).toList(),
                program.getCreatorId(), program.getCreatedAt(), program.getUpdatedAt());
    }

    @Override
    public PipelineOutcome run(String username, boolean admin, Long id, String code, List<StackElement> inputs,
            Map<String, Object> config) {
        if ((id == null) == (code == null)) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail(CODE, "write either code or programId")));
        }
        String text = id == null ? code : find(id).getCode();
        MerlynixProgram program = merlynix.parse(text, CODE);
        if (program.name() == null) {
            throw new ConflictException("The program has only functions; a run needs a pipeline ... end");
        }
        List<StackElement> values = inputs.stream()
                .map(input -> input.isReference() ? data.load(username, admin, input.ref()) : input).toList();
        Deadline deadline = new Deadline(System.nanoTime() + Duration.ofSeconds(MAX_SECONDS).toNanos());
        PipelineOutcome outcome;
        try {
            outcome = executor.runSteps(username, new PipelineDefinition(List.of(new PipelineStep(StepKind.MERLYNIX,
                    program.name(), Map.of(CODE, text)))), values, config, deadline);
        } catch (StepFailedException e) { // there is only one step, so its number says nothing
            throw e.getCause() instanceof StackflowException cause ? cause : e;
        }
        if (deadline.isStopped()) {
            throw new ConflictException(program.name() + " needs more than " + MAX_SECONDS
                    + " seconds; put it into the pipeline of a project, which runs as a job");
        }
        return outcome;
    }

    private Users user(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        if (user == null) {
            throw new UnauthorizedException("Missing, invalid or expired token"); // deleted after the login
        }
        return user;
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }

    private record Deadline(long nanos) implements StepListener {

        @Override
        public void started(int index, PipelineStep step) {
            // the answer says enough
        }

        @Override
        public void completed(int index, PipelineStep step, List<StackElement> stack, List<String> saved) {
            // the answer says enough
        }

        @Override
        public void failed(int index, PipelineStep step, String message) {
            // the answer says enough
        }

        @Override
        public boolean isStopped() {
            return System.nanoTime() - nanos > 0;
        }
    }
}
