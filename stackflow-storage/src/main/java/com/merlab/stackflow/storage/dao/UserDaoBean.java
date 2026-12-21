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
package com.merlab.stackflow.storage.dao;

import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** {@link UserDao} with JPA (rule R4). {@code @Transactional}: the CDI translation of the v1 {@code @Stateless}. */
@ApplicationScoped
@Transactional
public class UserDaoBean implements UserDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public Users findById(Long id) {
        return em.find(Users.class, id);
    }

    @Override
    public List<Users> findAll() {
        return em.createNamedQuery("Users.findAll", Users.class).getResultList();
    }

    @Override
    public void save(Users user) {
        em.persist(user);
        // createdAt comes from the database (DEFAULT CURRENT_TIMESTAMP): read it back (C2.3)
        em.flush();
        em.refresh(user);
    }

    @Override
    public void update(Users user) {
        em.merge(user);
    }

    @Override
    public void delete(Users user) {
        em.remove(em.contains(user) ? user : em.merge(user));
    }

    @Override
    public Map<String, Long> sessionsFrom() {
        return em.createQuery("SELECT u.username, u.sessionsFrom FROM Users u WHERE u.sessionsFrom > 0", Object[].class)
                .getResultStream().collect(Collectors.toMap(row -> (String) row[0], row -> (Long) row[1]));
    }

    @Override
    public Users findByUsername(String username) {
        return em.createNamedQuery("Users.findByUsername", Users.class)
                .setParameter("username", username)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    @Override
    public Users findByEmail(String email) {
        return em.createNamedQuery("Users.findByEmail", Users.class)
                .setParameter("email", email)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }
}
