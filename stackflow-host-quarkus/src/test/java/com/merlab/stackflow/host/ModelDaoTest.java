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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.dao.ModelDao;
import com.merlab.stackflow.storage.dao.StoredFileDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.ModelFiles;
import com.merlab.stackflow.storage.entity.Models;
import com.merlab.stackflow.storage.entity.StoredFiles;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;

/** H1.1: models and the links to their files. */
@QuarkusTest
class ModelDaoTest {

    @Inject
    ModelDao models;

    @Inject
    StoredFileDao files;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    private Users user() {
        Users user = new Users(null, "model-owner", "model-owner@merlab.local", "x".repeat(60));
        users.save(user);
        return user;
    }

    private StoredFiles file(Users owner, String name) {
        StoredFiles file = new StoredFiles(name, "application/json", 12, "0".repeat(64), "UPLOAD", owner);
        files.save(file);
        return file;
    }

    private void clear() {
        em.flush();
        em.clear();
    }

    @Test
    @TestTransaction
    void aModelKeepsWhatItsTrainingFound() {
        Users owner = user();
        Models model = new Models(owner, "regimes", "MERLABCORE", "com.merlab.signals.ml.KMeansProcessor2");
        models.save(model);
        assertNotNull(model.getCreatedAt());
        assertEquals("CREATED", model.getStatus());
        assertNull(model.getVersion());

        model.setName("regimes 2");
        model.setDescription("of EURUSD");
        model.setStatus("READY");
        model.setVersion(1);
        model.setMetricsJson("{\"inertia\":12.4}");
        models.update(model);
        clear();
        Models stored = models.findById(model.getId());
        assertEquals("regimes 2 of EURUSD READY 1 {\"inertia\":12.4}", stored.getName() + " " + stored.getDescription() + " "
                + stored.getStatus() + " " + stored.getVersion() + " " + stored.getMetricsJson());
        assertEquals(List.of(stored), models.findByUser(owner.getId()));
        assertTrue(models.findAll().contains(stored));

        models.keepWithoutOwner(owner.getId());
        clear();
        assertNull(models.findById(model.getId()).getUser());
        assertEquals(List.of(), models.findByUser(owner.getId()));
    }

    @Test
    @TestTransaction
    void theLinkGoesWithTheFileAndWithTheModel() {
        Users owner = user();
        Models model = new Models(owner, "voices", "MODELFORGE", "lora");
        models.save(model);
        StoredFiles first = file(owner, "first.json");
        StoredFiles second = file(owner, "second.json");
        ModelFiles link = new ModelFiles(model.getId(), null, "json", first);
        models.saveFile(link);
        models.saveFile(new ModelFiles(model.getId(), 2, "json", second));
        assertNotNull(link.getCreatedAt());
        clear();
        assertEquals(List.of("first.json", "second.json"),
                models.files(model.getId()).stream().map(one -> one.getFile().getFileName()).toList());

        clear();
        files.delete(files.findById(first.getId()));
        clear();
        assertEquals(List.of(2), models.files(model.getId()).stream().map(ModelFiles::getVersion).toList());

        models.delete(models.findById(model.getId()));
        clear();
        assertNull(models.findById(model.getId()));
        assertEquals(List.of(), models.files(model.getId()));
        assertNotNull(files.findById(second.getId()), "the stored file stays");
    }
}
