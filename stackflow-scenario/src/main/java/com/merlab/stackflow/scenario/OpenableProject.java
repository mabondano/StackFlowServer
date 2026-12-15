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

import com.merlab.stackflow.application.project.ProjectService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** {@code PROJECT}: the owner, the members and an ADMIN can open it. */
@ApplicationScoped
public class OpenableProject implements OpenableObject {

    private final ProjectService projects;

    @Inject
    public OpenableProject(ProjectService projects) {
        this.projects = projects;
    }

    @Override
    public String type() {
        return "PROJECT";
    }

    @Override
    public boolean isAvailable(String username, boolean admin, long id) {
        return projects.isVisible(username, admin, id);
    }
}
