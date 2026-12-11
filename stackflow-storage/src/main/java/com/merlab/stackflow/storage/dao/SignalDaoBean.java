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

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.storage.entity.SignalData;
import com.merlab.stackflow.storage.entity.Signals;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** {@link SignalDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class SignalDaoBean implements SignalDao {

    /** Values in one row of {@code signal_data}: half a megabyte, so a long signal needs no large packet. */
    static final int PART = 65_536;

    private static final int MAX_NAME = 150;

    @PersistenceContext
    EntityManager em;

    private final UserDao users;

    @Inject
    public SignalDaoBean(UserDao users) {
        this.users = users;
    }

    @Override
    public String save(String username, StackElement signal) {
        Users owner = users.findByUsername(username);
        if (owner == null) {
            throw new NotFoundException("User not found: " + username);
        }
        @SuppressWarnings("unchecked") // save only takes signals, and StackElement has checked the form
        List<Double> values = (List<Double>) signal.value();
        Signals stored = new Signals(owner, name(signal), signal.type().name(), values.size(),
                signal.meta().isEmpty() ? null : JobEntityMapper.write(signal.meta()));
        em.persist(stored);
        for (int from = 0; from < values.size(); from += PART) {
            List<Double> part = values.subList(from, Math.min(from + PART, values.size()));
            em.persist(new SignalData(stored, SignalBytes.FORMAT, SignalBytes.write(part)));
        }
        em.flush(); // a problem of the database must appear here, not after the answer
        return "signal:" + stored.getId();
    }

    private static String name(StackElement signal) {
        return Stream.of("name", "title").map(signal.meta()::get)
                .filter(text -> text instanceof String name && !name.isBlank()).findFirst()
                .map(name -> JobEntityMapper.cut(name.toString(), MAX_NAME)).orElse("signal");
    }

    @Override
    public <T> T together(Supplier<T> work) {
        return work.get();
    }

    @Override
    public void keepWithoutOwner(Long userId) {
        em.createQuery("UPDATE Signals s SET s.user = NULL WHERE s.user.id = :user").setParameter("user", userId)
                .executeUpdate();
    }
}
