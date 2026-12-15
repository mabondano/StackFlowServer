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

import com.merlab.stackflow.storage.entity.Archives;
import java.util.List;

/** Old versions of scenarios and use cases (G5.1). */
public interface ArchiveDao {

    /**
     * Whose versions.
     *
     * @param scenarioId or {@code useCaseId}; the other one is {@code null}
     */
    record Owner(Long scenarioId, Long useCaseId) {

        public Owner {
            if ((scenarioId == null) == (useCaseId == null)) {
                throw new IllegalArgumentException("exactly one of scenarioId and useCaseId must be set");
            }
        }

        public static Owner scenario(long id) {
            return new Owner(id, null);
        }

        public static Owner useCase(long id) {
            return new Owner(null, id);
        }
    }

    /** With its content; {@code null} if there is none. */
    Archives findById(long id);

    /** One page, the newest first, without the content. */
    List<Archives> find(Owner owner, int offset, int limit);

    long count(Owner owner);

    /** The number of the newest version; 0 without any. */
    int lastVersion(Owner owner);

    void save(Archives archive);

    /** Deletes this version and the older ones. */
    void prune(Owner owner, int version);
}
