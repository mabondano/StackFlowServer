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
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import org.mindrot.jbcrypt.BCrypt;

/**
 * {@link UserService} (C2.2), translated from v1 {@code UserServiceBean}: {@code @Stateless} becomes
 * {@code @ApplicationScoped} + {@code @Transactional}; the errors become the error codes of the API (B2):
 * a taken name or e-mail gives {@code 409 CONFLICT}, an unknown user {@code 404 NOT_FOUND}.
 */
@ApplicationScoped
@Transactional
public class UserServiceBean implements UserService {

    private final UserDao userDao;

    @Inject
    public UserServiceBean(UserDao userDao) {
        this.userDao = userDao;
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
        Users existing = userDao.findById(user.getId());
        if (existing == null) {
            throw new NotFoundException("User not found: " + user.getId());
        }
        Users sameEmail = userDao.findByEmail(user.getEmail());
        if (sameEmail != null && !sameEmail.getId().equals(existing.getId())) {
            throw new ConflictException("E-mail already in use: " + user.getEmail());
        }
        user.setUsername(existing.getUsername());
        if (user.getPasswordHash() != null && !user.getPasswordHash().isEmpty()) {
            user.setPasswordHash(BCrypt.hashpw(user.getPasswordHash(), BCrypt.gensalt()));
        } else {
            user.setPasswordHash(existing.getPasswordHash());
        }
        userDao.update(user);
        return user;
    }

    @Override
    public void deleteUser(Long id) {
        Users existing = userDao.findById(id);
        if (existing != null) {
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
}
