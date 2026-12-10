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
package com.merlab.stackflow.application.project;

import java.util.function.LongPredicate;

/**
 * Who may do what with a project (C4.4; decided with the user, 10.12.2026: projects are private). The one place with
 * these rules: {@link ProjectServiceBean} uses it, and so will everything that belongs to a project (signals, pipelines,
 * scenarios, models). Pure Java (R8): only ids, no entities and no database.
 */
public final class ProjectAccessPolicy {

    private ProjectAccessPolicy() {
    }

    /**
     * May the user see the project? The owner, the members and an ADMIN.
     *
     * @param admin    whether the user has the role ADMIN
     * @param userId   the logged-in user
     * @param ownerId  the owner of the project
     * @param isMember whether a user id is a member; asked only if the other rules do not decide, so the members are
     *                 loaded only when needed
     */
    public static boolean maySee(boolean admin, long userId, long ownerId, LongPredicate isMember) {
        return mayManage(admin, userId, ownerId) || isMember.test(userId);
    }

    /** May the user change or delete the project and manage its members? The owner and an ADMIN. */
    public static boolean mayManage(boolean admin, long userId, long ownerId) {
        return admin || userId == ownerId;
    }
}
