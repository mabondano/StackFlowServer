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
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** {@link ProjectService} (C4.2). The access rules move to {@code ProjectAccessPolicy} in C4.4. */
@ApplicationScoped
@Transactional
public class ProjectServiceBean implements ProjectService {

    /** Size of the column {@code description} (TEXT) in bytes. */
    static final int MAX_DESCRIPTION_BYTES = 65_535;

    private final ProjectDao projects;
    private final UserDao users;

    @Inject
    public ProjectServiceBean(ProjectDao projects, UserDao users) {
        this.projects = projects;
        this.users = users;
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
    public Projects create(String username, String name, String description) {
        Users owner = user(username);
        checkSize(description);
        Projects project = new Projects(name, description, owner);
        projects.save(project);
        return project;
    }

    @Override
    public Projects update(String username, boolean admin, long id, String name, String description) {
        Projects project = changeable(user(username), admin, id);
        checkSize(description);
        project.setName(name);
        project.setDescription(description);
        projects.update(project);
        return project;
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        Projects project = changeable(user(username), admin, id);
        if (projects.hasSignals(id)) {
            throw new ConflictException("Project " + id + " still has signals");
        }
        projects.delete(project);
    }

    private Projects visible(Users user, boolean admin, long id) {
        Projects project = projects.findById(id);
        if (project == null || !admin && !owns(user, project) && !project.getUsersList().contains(user)) {
            throw new NotFoundException("Project not found: " + id);
        }
        return project;
    }

    private Projects changeable(Users user, boolean admin, long id) {
        Projects project = visible(user, admin, id);
        if (!admin && !owns(user, project)) {
            throw new ForbiddenException("Only the owner or an ADMIN may change project " + id);
        }
        return project;
    }

    private static boolean owns(Users user, Projects project) {
        return project.getOwner().getId().equals(user.getId());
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
