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

import com.merlab.stackflow.storage.entity.MerlynixPrograms;
import java.util.List;

/** Saved Merlynix programs (N2.3). */
public interface MerlynixProgramDao {

    MerlynixPrograms findById(long id);

    /** @return {@code null} if there is none; large and small letters are the same */
    MerlynixPrograms findByName(String name);

    /** Ordered by id. */
    List<MerlynixPrograms> find(int offset, int limit);

    long count();

    void save(MerlynixPrograms program);

    void update(MerlynixPrograms program);

    void delete(MerlynixPrograms program);
}
