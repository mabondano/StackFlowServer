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

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.scenario.SavedArchive.Type;
import com.merlab.stackflow.storage.dao.ArchiveDao;
import com.merlab.stackflow.storage.dao.ArchiveDao.Owner;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.Archives;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;

/**
 * {@link ArchivingService}. It has no transaction of its own: a change must lock its object before anything is read, and
 * {@link ScenarioManager} and {@link UseCaseService} do that.
 */
@ApplicationScoped
public class ArchivingServiceBean implements ArchivingService {

    private final ArchiveDao archives;
    private final ScenarioManager scenarios;
    private final UseCaseService useCases;

    @Inject
    public ArchivingServiceBean(ArchiveDao archives, ScenarioManager scenarios, UseCaseService useCases) {
        this.archives = archives;
        this.scenarios = scenarios;
        this.useCases = useCases;
    }

    @Override
    public List<SavedArchive> list(String username, boolean admin, Type type, long entityId, int offset, int limit) {
        return archives.find(visible(username, admin, type, entityId), offset, limit).stream()
                .map(ArchivingServiceBean::saved).toList();
    }

    @Override
    public long count(String username, boolean admin, Type type, long entityId) {
        return archives.count(visible(username, admin, type, entityId));
    }

    private Owner visible(String username, boolean admin, Type type, long id) {
        if (!isVisible(username, admin, type, id)) {
            throw new NotFoundException((type == Type.SCENARIO ? "Scenario" : "Use case") + " not found: " + id);
        }
        return owner(type, id);
    }

    private boolean isVisible(String username, boolean admin, Type type, long id) {
        return type == Type.SCENARIO ? scenarios.isVisible(username, admin, id) : useCases.isVisible(username, admin, id);
    }

    private static Owner owner(Type type, long id) {
        return type == Type.SCENARIO ? Owner.scenario(id) : Owner.useCase(id);
    }

    @Override
    public SavedArchive get(String username, boolean admin, long id) {
        return saved(find(username, admin, id));
    }

    private Archives find(String username, boolean admin, long id) {
        Archives archive = archives.findById(id);
        if (archive == null || !isVisible(username, admin, type(archive), entityId(archive))) {
            throw new NotFoundException("Archive not found: " + id);
        }
        return archive;
    }

    @Override
    public Restored rollback(String username, boolean admin, long id, String reason) {
        Archives archive = find(username, admin, id);
        long entityId = entityId(archive);
        String why = "before the rollback to version " + archive.getVersion()
                + (reason == null || reason.isBlank() ? "" : ": " + reason.strip());
        Owner owner = owner(type(archive), entityId);
        int last = archives.lastVersion(owner);
        if (type(archive) == Type.SCENARIO) {
            scenarios.update(username, admin, entityId, ArchiveContent.scenario(archive.getContent()), why);
        } else {
            useCases.update(username, admin, entityId, ArchiveContent.useCase(archive.getContent()), why);
        }
        Archives newest = archives.find(owner, 0, 1).stream().findFirst().orElse(null);
        return new Restored(saved(archive), newest == null || newest.getVersion() == last ? null : newest.getId());
    }

    private static Type type(Archives archive) {
        return archive.getScenarioId() != null ? Type.SCENARIO : Type.USE_CASE;
    }

    private static long entityId(Archives archive) {
        return archive.getScenarioId() != null ? archive.getScenarioId() : archive.getUseCaseId();
    }

    private static SavedArchive saved(Archives archive) {
        return new SavedArchive(archive.getId(), type(archive), entityId(archive), archive.getVersion(),
                archive.getDescription(),
                archive.getContent() == null ? null : DataManagerServiceBean.object(archive.getContent()),
                archive.getSizeBytes(), archive.getUserId(), archive.getCreatedAt());
    }
}
