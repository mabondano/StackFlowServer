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
package com.merlab.stackflow.security;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.ApiKeyDao;
import com.merlab.stackflow.storage.dao.DatasetDao;
import com.merlab.stackflow.storage.dao.DbConnectionDao;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.ModelDao;
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.RoleDao;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.SignalDao;
import com.merlab.stackflow.storage.dao.SignalGroupDao;
import com.merlab.stackflow.storage.dao.StoredFileDao;
import com.merlab.stackflow.storage.dao.StreamDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.dao.UserSettingDao;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.mindrot.jbcrypt.BCrypt;

/**
 * {@link UserService} (C2.2), translated from v1 {@code UserServiceBean}: {@code @Stateless} becomes
 * {@code @ApplicationScoped} + {@code @Transactional}; the errors become the error codes of the API (B2):
 * a taken name or e-mail gives {@code 409 CONFLICT}, an unknown user {@code 404 NOT_FOUND}.
 *
 * <p>C2.3: {@link #updateUser} changes the stored user instead of merging the one it receives, so a field left
 * out and the roles stay as they are (contract {@code UserUpdateDTO}).</p>
 */
@ApplicationScoped
@Transactional
public class UserServiceBean implements UserService {

    /** The hash of a password that nobody has. */
    private static final String NOBODY = BCrypt.hashpw(UUID.randomUUID().toString(), BCrypt.gensalt());

    private final UserDao userDao;
    private final RoleDao roleDao;
    private final ApiKeyDao apiKeyDao;
    private final UserSettingDao settingDao;
    private final ProjectDao projectDao;
    private final SignalDao signalDao;
    private final StoredFileDao fileDao;
    private final SignalGroupDao groupDao;
    private final DatasetDao datasetDao;
    private final ModelDao modelDao;
    private final DbConnectionDao connectionDao;
    private final JobQueueDao jobDao;
    private final ScenarioDao scenarioDao;
    private final StreamDao streamDao;
    private final Event<EntityChangedEvent> changes;
    private final Event<SessionsEnded> sessions;

    @Inject
    public UserServiceBean(UserDao userDao, RoleDao roleDao, ApiKeyDao apiKeyDao,
            UserSettingDao settingDao, ProjectDao projectDao, SignalDao signalDao, StoredFileDao fileDao,
            SignalGroupDao groupDao, DatasetDao datasetDao, ModelDao modelDao, DbConnectionDao connectionDao,
            JobQueueDao jobDao,
            ScenarioDao scenarioDao, StreamDao streamDao, Event<EntityChangedEvent> changes, Event<SessionsEnded> sessions) {
        this.userDao = userDao;
        this.roleDao = roleDao;
        this.apiKeyDao = apiKeyDao;
        this.settingDao = settingDao;
        this.projectDao = projectDao;
        this.signalDao = signalDao;
        this.fileDao = fileDao;
        this.groupDao = groupDao;
        this.datasetDao = datasetDao;
        this.modelDao = modelDao;
        this.connectionDao = connectionDao;
        this.jobDao = jobDao;
        this.scenarioDao = scenarioDao;
        this.streamDao = streamDao;
        this.changes = changes;
        this.sessions = sessions;
    }

    @Override
    public Users registerUser(Users user) {
        if (userDao.findByUsername(user.getUsername()) != null) {
            throw new ConflictException("Username already exists: " + user.getUsername());
        }
        if (userDao.findByEmail(user.getEmail()) != null) {
            throw new ConflictException("E-mail already in use: " + user.getEmail());
        }
        user.setPasswordHash(BCrypt.hashpw(user.getPasswordHash(), BCrypt.gensalt()));
        user.setSessionsFrom(System.currentTimeMillis()); // no token of an earlier user with this name
        userDao.save(user);
        sessions.fire(new SessionsEnded(user.getUsername(), user.getSessionsFrom()));
        return user;
    }

    @Override
    public Users registerUser(String by, Users user, Collection<String> roleNames) {
        user.setRolesList(roles(roleNames));
        registerUser(user);
        changed(by, user.getId(), EntityChangedEvent.CREATE,
                "user " + user.getUsername() + " created with roles " + names(user));
        return user;
    }

    @Override
    public Users getUserById(Long id) {
        Users user = userDao.findById(id);
        if (user == null) {
            throw new NotFoundException("User not found: " + id);
        }
        return user;
    }

    @Override
    public Users getUserByUsername(String username) {
        return userDao.findByUsername(username);
    }

    @Override
    public List<Users> listUsers() {
        return userDao.findAll();
    }

    @Override
    public Users updateUser(String by, Users user) {
        Users existing = getUserById(user.getId());
        List<String> fields = new ArrayList<>();
        if (user.getEmail() != null) {
            Users sameEmail = userDao.findByEmail(user.getEmail());
            if (sameEmail != null && !sameEmail.getId().equals(existing.getId())) {
                throw new ConflictException("E-mail already in use: " + user.getEmail());
            }
            existing.setEmail(user.getEmail());
            fields.add("e-mail");
        }
        if (user.getPasswordHash() != null && !user.getPasswordHash().isEmpty()) {
            existing.setPasswordHash(BCrypt.hashpw(user.getPasswordHash(), BCrypt.gensalt()));
            existing.setSessionsFrom(Math.max(System.currentTimeMillis(), existing.getSessionsFrom() + 1));
            sessions.fire(new SessionsEnded(existing.getUsername(), existing.getSessionsFrom()));
            fields.add("password");
        }
        userDao.update(existing);
        if (!fields.isEmpty()) {
            changed(by, existing.getId(), EntityChangedEvent.UPDATE,
                    String.join(" and ", fields) + " of user " + existing.getUsername() + " changed");
        }
        return existing;
    }

    @Override
    public Users assignRoles(String by, Long id, Collection<String> roleNames) {
        Users existing = getUserById(id);
        existing.getRolesList().clear();
        existing.getRolesList().addAll(roles(roleNames));
        userDao.update(existing);
        changed(by, id, EntityChangedEvent.UPDATE,
                "roles of user " + existing.getUsername() + " are now " + names(existing));
        return existing;
    }

    @Override
    public void deleteUser(String by, Long id) {
        streamDao.lockOfCreator(id); // I1.3: the streams go with the user, also while they run
        jobDao.keepWithoutOwner(id); // before reading anything: a job may be ending now, and MariaDB would refuse the rest
        Users existing = userDao.findById(id);
        if (existing != null) {
            long owned = projectDao.countByOwner(id);
            if (owned > 0) { // C4.2: a project needs an owner
                throw new ConflictException("User " + id + " still owns " + owned + " project(s)");
            }
            projectDao.removeMember(id);
            apiKeyDao.deleteByUser(id); // C3.5: the keys of the user go with the user
            settingDao.deleteByUser(id); // C4.1: and so do the settings
            signalDao.keepWithoutOwner(id); // E5.15: stored signals stay, like the jobs
            fileDao.keepWithoutOwner(id); // F1.1: and so do the stored files
            datasetDao.keepWithoutOwner(id); // F2.2: and the datasets
            modelDao.keepWithoutOwner(id); // H1.1: and the models
            groupDao.deleteByUser(id); // F2.2: a group needs its owner; its signals stay
            connectionDao.deleteByUser(id); // F4.2: the connections hold the passwords of the user
            scenarioDao.deleteWithoutProject(id); // GSM5.2: those in a project stay, without a creator
            userDao.delete(existing);
            changed(by, id, EntityChangedEvent.DELETE, "user " + existing.getUsername() + " deleted");
        }
    }

    @Override
    public Users authenticate(String username, String rawPassword) {
        Users user = userDao.findByUsername(username);
        if (rawPassword == null) {
            return null;
        }
        // M2.3: without this user it takes as long, so nobody learns which names exist
        boolean right = BCrypt.checkpw(rawPassword, user == null ? NOBODY : user.getPasswordHash());
        return user != null && right ? user : null;
    }

    private void changed(String by, Long id, String action, String description) {
        changes.fire(new EntityChangedEvent(by, EntityChangedEvent.USER, id, action, description));
    }

    private static String names(Users user) {
        return user.getRolesList().stream().map(Roles::getName).collect(Collectors.joining(", "));
    }

    /** The stored roles with these names, without duplicates, in the given order. */
    private List<Roles> roles(Collection<String> roleNames) {
        List<Roles> roles = new ArrayList<>();
        for (String name : roleNames) {
            Roles role = roleDao.findByName(name);
            if (role == null) {
                throw new ValidationFailedException("Unknown role: " + name);
            }
            if (!roles.contains(role)) {
                roles.add(role);
            }
        }
        return roles;
    }
}
