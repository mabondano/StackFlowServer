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
import com.merlab.stackflow.storage.dao.ApiKeyDao;
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.RoleDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.dao.UserSettingDao;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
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

    private final UserDao userDao;
    private final RoleDao roleDao;
    private final ApiKeyDao apiKeyDao;
    private final UserSettingDao settingDao;
    private final ProjectDao projectDao;

    @Inject
    public UserServiceBean(UserDao userDao, RoleDao roleDao, ApiKeyDao apiKeyDao,
            UserSettingDao settingDao, ProjectDao projectDao) {
        this.userDao = userDao;
        this.roleDao = roleDao;
        this.apiKeyDao = apiKeyDao;
        this.settingDao = settingDao;
        this.projectDao = projectDao;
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
        userDao.save(user);
        return user;
    }

    @Override
    public Users registerUser(Users user, Collection<String> roleNames) {
        user.setRolesList(roles(roleNames));
        return registerUser(user);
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
    public Users updateUser(Users user) {
        Users existing = getUserById(user.getId());
        if (user.getEmail() != null) {
            Users sameEmail = userDao.findByEmail(user.getEmail());
            if (sameEmail != null && !sameEmail.getId().equals(existing.getId())) {
                throw new ConflictException("E-mail already in use: " + user.getEmail());
            }
            existing.setEmail(user.getEmail());
        }
        if (user.getPasswordHash() != null && !user.getPasswordHash().isEmpty()) {
            existing.setPasswordHash(BCrypt.hashpw(user.getPasswordHash(), BCrypt.gensalt()));
        }
        userDao.update(existing);
        return existing;
    }

    @Override
    public Users assignRoles(Long id, Collection<String> roleNames) {
        Users existing = getUserById(id);
        existing.getRolesList().clear();
        existing.getRolesList().addAll(roles(roleNames));
        userDao.update(existing);
        return existing;
    }

    @Override
    public void deleteUser(Long id) {
        Users existing = userDao.findById(id);
        if (existing != null) {
            long owned = projectDao.countByOwner(id);
            if (owned > 0) { // C4.2: a project needs an owner
                throw new ConflictException("User " + id + " still owns " + owned + " project(s)");
            }
            projectDao.removeMember(id);
            apiKeyDao.deleteByUser(id); // C3.5: the keys of the user go with the user
            settingDao.deleteByUser(id); // C4.1: and so do the settings
            userDao.delete(existing);
        }
    }

    @Override
    public Users authenticate(String username, String rawPassword) {
        Users user = userDao.findByUsername(username);
        if (user != null && rawPassword != null && BCrypt.checkpw(rawPassword, user.getPasswordHash())) {
            return user;
        }
        return null;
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
