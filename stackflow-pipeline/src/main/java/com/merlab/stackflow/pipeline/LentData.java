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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.data.DataOwner;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Who may calculate with which stored data (DISENO_GSM §8, GSM5.2): everybody with their own, and in a project with what
 * its owner keeps there. The one place with this rule; it never allows to read the data itself.
 */
@ApplicationScoped
public class LentData {

    private final DataManagerService data;

    @Inject
    public LentData(DataManagerService data) {
        this.data = data;
    }

    /**
     * @param username who uses it; {@code null} for a scenario whose creator was deleted
     * @param admin    whether that user has the role ADMIN
     * @param toRun    the program of the project; {@code null} outside a project
     * @return {@code false} also if there is no such data
     */
    public boolean mayUse(String ref, String username, boolean admin, ProgramToRun toRun) {
        DataOwner owner = data.findOwner(ref);
        if (owner == null) {
            return false;
        }
        return admin || username != null && username.equals(owner.username())
                || toRun != null && isLent(ref, owner.username(), toRun);
    }

    private static boolean isLent(String ref, String owner, ProgramToRun toRun) {
        return toRun.lent().contains(ref) && toRun.owner().equals(owner);
    }
}
