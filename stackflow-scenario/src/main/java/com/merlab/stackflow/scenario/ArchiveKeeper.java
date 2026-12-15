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

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.storage.dao.ArchiveDao;
import com.merlab.stackflow.storage.dao.ArchiveDao.Owner;
import com.merlab.stackflow.storage.entity.Archives;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.logging.Logger;

/**
 * Keeps how something was before a change (G5.2, DA-018), and only the last versions of each object:
 * {@code stackflow.archive.maxVersions}. The caller has locked the object, so no number is given twice.
 */
@ApplicationScoped
@Transactional
public class ArchiveKeeper {

    private static final Logger LOG = Logger.getLogger(ArchiveKeeper.class.getName());

    /** Width of the column. */
    private static final int MAX_DESCRIPTION = 500;
    private static final int MOST = 10_000;

    private final ArchiveDao archives;
    private final ConfigProvider config;

    @Inject
    public ArchiveKeeper(ArchiveDao archives, ConfigProvider config) {
        this.archives = archives;
        this.config = config;
    }

    /**
     * Nothing happens if nothing has changed.
     *
     * @param before the old content in JSON, see {@link ArchiveContent}
     * @param after  the new one
     * @param why    such as {@code before a change}; a long text is cut
     */
    public void keep(Owner owner, String before, String after, String why, Users user) {
        if (before.equals(after)) {
            return;
        }
        int version = archives.lastVersion(owner) + 1;
        archives.save(new Archives(owner.scenarioId(), owner.useCaseId(), version,
                why.length() > MAX_DESCRIPTION ? why.substring(0, MAX_DESCRIPTION) : why, before,
                before.getBytes(StandardCharsets.UTF_8).length, user.getId(), 
                Instant.now().truncatedTo(ChronoUnit.SECONDS)));
        int old = version - maxVersions();
        if (old > 0) {
            archives.prune(owner, old);
        }
    }

    private int maxVersions() {
        String standard = ConfigKeys.defaultValue(ConfigKeys.ARCHIVE_MAX_VERSIONS).orElseThrow();
        String text = config.find(ConfigKeys.ARCHIVE_MAX_VERSIONS).orElse(standard);
        try {
            int number = Integer.parseInt(text.trim());
            if (number >= 1 && number <= MOST) {
                return number;
            }
        } catch (NumberFormatException e) {
            // the same warning as for a number out of range
        }
        LOG.warning(ConfigKeys.ARCHIVE_MAX_VERSIONS + "=" + text + " is not a number from 1 to " + MOST + "; " + standard
                + " counts");
        return Integer.parseInt(standard);
    }
}
