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

import com.merlab.stackflow.storage.entity.UseCases;
import java.util.List;

/** Data access to the use cases with their references (GSM8.1). Lists are ordered by id. */
public interface UseCaseDao {

    /** @return {@code null} if there is none */
    UseCases findById(long id);

    /** One change after the other. It must be the first statement of the transaction. */
    void lock(long id);

    List<UseCases> findAll();

    List<UseCases> findByUser(long userId);

    /** Inserts it with its references; its id and the dates of the database are set afterwards. */
    void save(UseCases useCase);

    void update(UseCases useCase);

    /** Its references go too; the objects stay. */
    void delete(UseCases useCase);
}
