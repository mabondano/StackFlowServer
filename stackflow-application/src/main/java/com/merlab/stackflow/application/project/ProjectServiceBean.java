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
package com.merlab.stackflow.application.project;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.StreamDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;

/** {@link ProjectService} (C4.2). The access rules are in {@link ProjectAccessPolicy} (C4.4). */
@ApplicationScoped
@Transactional
public class ProjectServiceBean implements ProjectService {

    /** Size of the column {@code description} (TEXT) in bytes. */
    static final int MAX_DESCRIPTION_BYTES = 65_535;

    private static final String MANAGE_MEMBERS = "manage the members of";

    private final ProjectDao projects;
    private final UserDao users;
    private final ScenarioDao scenarios;
    private final StreamDao streams;
    private final Event<EntityChangedEvent> changes;

    @Inject
    public ProjectServiceBean(ProjectDao projects, UserDao users, ScenarioDao scenarios, StreamDao streams,
            Event<EntityChangedEvent> changes) {
        this.projects = projects;
        this.users = users;
        this.scenarios = scenarios;
        this.streams = streams;
        this.changes = changes;
    }

    @Override
    public List<Projects> list(String username, boolean admin) {
        return admin ? projects.findAll() : projects.findByOwnerOrMember(user(username).getId());
    }

    @Override
    public Projects get(String username, boolean admin, long id) {
        return visible(user(username), admin, id);
    }

    @Override
    public boolean isVisible(String username, boolean admin, long id) {
        return maySee(user(username), admin, projects.findById(id));
    }

    @Override
    public Projects create(String username, String name, String description) {
        Users owner = user(username);
        checkSize(description);
        Projects project = new Projects(name, description, owner);
        projects.save(project);
        changed(username, project, EntityChangedEvent.CREATE, "project " + name + " created");
        return project;
    }

    @Override
    public Projects update(String username, boolean admin, long id, String name, String description) {
        Projects project = owned(user(username), admin, id, "change");
        checkSize(description);
        project.setName(name);
        project.setDescription(description);
        projects.update(project);
        changed(username, project, EntityChangedEvent.UPDATE, "project " + name + " changed");
        return project;
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        streams.lockOfProject(id); // I1.3: before anything is read; they go with the project, also while they run
        Projects project = owned(user(username), admin, id, "delete");
        if (projects.hasSignals(id)) {
            throw new ConflictException("Project " + id + " still has signals");
        }
        scenarios.leaveProject(id); // GSM5.2: they stay, as drafts
        projects.delete(project);
        changed(username, project, EntityChangedEvent.DELETE, "project " + project.getName() + " deleted");
    }

    @Override
    public List<Users> members(String username, boolean admin, long id) {
        return owned(user(username), admin, id, MANAGE_MEMBERS).getUsersList().stream()
                .sorted(Comparator.comparing(Users::getId))
                .toList();
    }

    @Override
    public Users addMember(String username, boolean admin, long id, long userId) {
        Projects project = owned(user(username), admin, id, MANAGE_MEMBERS);
        Users member = users.findById(userId);
        if (member == null) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("userId", "there is no user " + userId)));
        }
        if (member.equals(project.getOwner())) {
            throw new ConflictException("User " + userId + " is the owner of project " + id);
        }
        if (project.getUsersList().contains(member)) {
            throw new ConflictException("User " + userId + " is already a member of project " + id);
        }
        project.getUsersList().add(member);
        projects.update(project);
        changed(username, project, EntityChangedEvent.UPDATE, "member " + member.getUsername() + " added");
        return member;
    }

    @Override
    public void removeMember(String username, boolean admin, long id, long userId) {
        Projects project = owned(user(username), admin, id, MANAGE_MEMBERS);
        Users member = project.getUsersList().stream().filter(user -> user.getId() == userId).findFirst()
                .orElseThrow(() -> new NotFoundException("User " + userId + " is not a member of project " + id));
        project.getUsersList().remove(member);
        projects.update(project);
        changed(username, project, EntityChangedEvent.UPDATE, "member " + member.getUsername() + " removed");
    }

    private void changed(String by, Projects project, String action, String description) {
        changes.fire(new EntityChangedEvent(by, EntityChangedEvent.PROJECT, project.getId(), action, description));
    }

    private Projects visible(Users user, boolean admin, long id) {
        Projects project = projects.findById(id);
        if (!maySee(user, admin, project)) {
            throw new NotFoundException("Project not found: " + id);
        }
        return project;
    }

    private static boolean maySee(Users user, boolean admin, Projects project) {
        return project != null && ProjectAccessPolicy.maySee(admin, user.getId(), project.getOwner().getId(),
                userId -> project.getUsersList().stream().anyMatch(member -> member.getId() == userId));
    }

    /** The project, if the user may do with it what only the owner and an ADMIN may. */
    private Projects owned(Users user, boolean admin, long id, String action) {
        Projects project = visible(user, admin, id);
        if (!ProjectAccessPolicy.mayManage(admin, user.getId(), project.getOwner().getId())) {
            throw new ForbiddenException("Only the owner or an ADMIN may " + action + " project " + id);
        }
        return project;
    }

    private Users user(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        if (user == null) {
            throw new UnauthorizedException("Missing, invalid or expired token");
        }
        return user;
    }

    private static void checkSize(String description) {
        if (description != null && description.getBytes(StandardCharsets.UTF_8).length > MAX_DESCRIPTION_BYTES) {
            throw new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("description",
                    "is longer than " + MAX_DESCRIPTION_BYTES + " bytes")));
        }
    }
}
