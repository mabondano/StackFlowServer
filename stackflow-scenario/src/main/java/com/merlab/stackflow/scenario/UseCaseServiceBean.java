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
package com.merlab.stackflow.scenario;

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.scenario.UseCaseContent.Operation;
import com.merlab.stackflow.scenario.UseCaseContent.Reference;
import com.merlab.stackflow.storage.dao.UseCaseDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.UseCases;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** {@link UseCaseService}. */
@ApplicationScoped
@Transactional
public class UseCaseServiceBean implements UseCaseService {

    private static final String NAME = "name";
    private static final String PARAMS = "params";

    private final UseCaseDao useCases;
    private final UserDao users;
    private final ProjectService projects;
    private final ScenarioManager scenarios;

    @Inject
    public UseCaseServiceBean(UseCaseDao useCases, UserDao users, ProjectService projects, ScenarioManager scenarios) {
        this.useCases = useCases;
        this.users = users;
        this.projects = projects;
        this.scenarios = scenarios;
    }

    @Override
    public List<SavedUseCase> list(String username, boolean admin) {
        List<UseCases> found = admin ? useCases.findAll() : useCases.findByUser(user(username).getId());
        return found.stream().map(useCase -> saved(username, admin, useCase)).toList();
    }

    @Override
    public SavedUseCase get(String username, boolean admin, long id) {
        return saved(username, admin, find(username, admin, id));
    }

    @Override
    public boolean isVisible(String username, boolean admin, long id) {
        return maySee(user(username), admin, useCases.findById(id));
    }

    @Override
    public SavedUseCase create(String username, boolean admin, UseCaseContent content) {
        UseCases useCase = new UseCases(user(username));
        fill(useCase, username, admin, content);
        useCases.save(useCase);
        return saved(username, admin, useCase);
    }

    @Override
    public SavedUseCase update(String username, boolean admin, long id, UseCaseContent content) {
        useCases.lock(id); // before anything is read
        UseCases useCase = find(username, admin, id);
        fill(useCase, username, admin, content);
        useCase.setUpdatedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        useCases.update(useCase);
        return saved(username, admin, useCase);
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        useCases.lock(id); // before anything is read
        useCases.delete(find(username, admin, id));
    }

    private void fill(UseCases useCase, String username, boolean admin, UseCaseContent content) {
        Set<String> old = references(useCase).stream().map(UseCaseServiceBean::key).collect(Collectors.toSet());
        for (int i = 0; i < content.references().size(); i++) {
            Reference reference = content.references().get(i);
            if (!old.contains(key(reference)) && !isAvailable(username, admin, reference)) {
                throw new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("references[" + i
                        + "].id", "there is no " + reference.type() + " " + reference.id() + " that you can use")));
            }
        }
        useCase.change(content.name(), content.description(), json(content.operations()));
        useCase.getReferences().clear();
        content.references().forEach(one -> useCase.addReference(one.type(), one.id(), one.role()));
    }

    private static String key(Reference reference) {
        return reference.type() + ":" + reference.id();
    }

    private boolean isAvailable(String username, boolean admin, Reference reference) {
        return switch (reference.type()) {
            case "PROJECT" -> projects.isVisible(username, admin, reference.id());
            case "SCENARIO" -> scenarios.isVisible(username, admin, reference.id());
            default -> false;
        };
    }

    private UseCases find(String username, boolean admin, long id) {
        UseCases useCase = useCases.findById(id);
        if (!maySee(user(username), admin, useCase)) {
            throw new NotFoundException("Use case not found: " + id);
        }
        return useCase;
    }

    private static boolean maySee(Users user, boolean admin, UseCases useCase) {
        return useCase != null && (admin || user.getId().equals(useCase.getUser().getId()));
    }

    private Users user(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        if (user == null) {
            throw new UnauthorizedException("Missing, invalid or expired token"); // deleted after the login
        }
        return user;
    }

    private SavedUseCase saved(String username, boolean admin, UseCases useCase) {
        List<Reference> references = references(useCase);
        return new SavedUseCase(useCase.getId(), new UseCaseContent(useCase.getName(), useCase.getDescription(),
                references, operations(useCase.getOperationsJson())),
                references.stream().map(one -> isAvailable(username, admin, one)).toList(), useCase.getUser().getId(),
                useCase.getCreatedAt(), useCase.getUpdatedAt());
    }

    private static List<Reference> references(UseCases useCase) {
        return useCase.getReferences().stream()
                .map(one -> new Reference(one.getObjectType(), one.getObjectId(), one.getRole())).toList();
    }

    private static String json(List<Operation> operations) {
        return operations.isEmpty() ? null : DataManagerServiceBean.write(operations.stream().map(operation -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put(NAME, operation.name());
            if (operation.params() != null) {
                map.put(PARAMS, operation.params());
            }
            return map;
        }).toList());
    }

    @SuppressWarnings("unchecked") // written by json()
    private static List<Operation> operations(String json) {
        return DataManagerServiceBean.list(json).stream()
                .map(one -> new Operation((String) one.get(NAME), (Map<String, Object>) one.get(PARAMS))).toList();
    }
}
