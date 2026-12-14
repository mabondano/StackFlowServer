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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.dao.StoredFileDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.StoredFiles;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** F1.1: the metadata of the stored files in the table {@code stored_files}. */
@QuarkusTest
class StoredFileDaoTest {

    private static final String SHA = "a".repeat(64);

    @Inject
    StoredFileDao files;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    private Users user(String name) {
        Users user = new Users(null, name, name + "@merlab.local", "x".repeat(60));
        users.save(user);
        return user;
    }

    @Test
    @TestTransaction
    void aFileIsStoredFoundAndDeleted() {
        Users owner = user("file-owner");
        StoredFiles file = new StoredFiles("tone.wav", "audio/wav", 44, SHA, "UPLOAD", owner);
        files.save(file);
        assertTrue(Duration.between(file.getCreatedAt(), Instant.now()).abs().toMinutes() < 2, "createdAt in UTC");
        em.clear();

        StoredFiles stored = files.findById(file.getId());
        assertEquals("tone.wav", stored.getFileName());
        assertEquals("audio/wav", stored.getMediaType());
        assertEquals(44, stored.getSizeBytes());
        assertEquals(SHA, stored.getSha256());
        assertEquals("UPLOAD", stored.getOrigin());
        assertEquals(owner, stored.getOwner());
        assertTrue(files.findAll().contains(stored));
        assertEquals(List.of(stored), files.findByOwner(owner.getId()));

        files.save(new StoredFiles("copy.wav", "audio/wav", 44, SHA, "JOB", null)); // a job may have no user
        assertEquals(2, files.countBySha256(SHA));
        files.delete(stored);
        em.flush();
        assertNull(files.findById(file.getId()));
        assertEquals(1, files.countBySha256(SHA));
    }

    @Test
    @TestTransaction
    void theFilesStayWithoutOwner() {
        Users owner = user("file-gone");
        StoredFiles file = new StoredFiles("chart.png", "image/png", 10, SHA, "EXPORT", owner);
        files.save(file);
        files.keepWithoutOwner(owner.getId());
        em.clear();
        assertNull(files.findById(file.getId()).getOwner());
        assertEquals(List.of(), files.findByOwner(owner.getId()));
    }
}
