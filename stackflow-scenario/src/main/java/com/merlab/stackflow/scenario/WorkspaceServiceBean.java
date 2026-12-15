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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.dao.WorkspaceDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.Users;
import com.merlab.stackflow.storage.entity.Workspaces;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** {@link WorkspaceService}. Each {@link OpenableObject} decides who may open its objects. */
@ApplicationScoped
@Transactional
public class WorkspaceServiceBean implements WorkspaceService {

    private final WorkspaceDao workspaces;
    private final UserDao users;
    private final Map<String, OpenableObject> objects = new HashMap<>();

    @Inject
    public WorkspaceServiceBean(WorkspaceDao workspaces, UserDao users, @Any Instance<OpenableObject> objects) {
        this(workspaces, users, (Iterable<OpenableObject>) objects);
    }

    WorkspaceServiceBean(WorkspaceDao workspaces, UserDao users, Iterable<OpenableObject> objects) {
        this.workspaces = workspaces;
        this.users = users;
        objects.forEach(object -> this.objects.put(object.type(), object));
    }

    @Override
    public List<SavedWorkspace> list(String username, boolean admin) {
        List<Workspaces> found = admin ? workspaces.findAll() : workspaces.findByUser(user(username).getId());
        return found.stream().map(workspace -> saved(username, admin, workspace)).toList();
    }

    @Override
    public SavedWorkspace get(String username, boolean admin, long id) {
        return saved(username, admin, find(username, admin, id));
    }

    @Override
    public SavedWorkspace create(String username, boolean admin, String name, String objectType, long objectId,
            Map<String, Object> uiState) {
        Users user = user(username);
        checkObject(username, admin, objectType, objectId);
        Workspaces workspace = new Workspaces(user, name, objectType, objectId, json(uiState));
        workspaces.save(workspace);
        return saved(username, admin, workspace);
    }

    @Override
    public SavedWorkspace update(String username, boolean admin, long id, String name, String objectType, long objectId,
            Map<String, Object> uiState) {
        Workspaces workspace = find(username, admin, id);
        if (!objectType.equals(workspace.getObjectType()) || objectId != workspace.getObjectId()) {
            checkObject(username, admin, objectType, objectId);
        }
        workspace.change(name, objectType, objectId, json(uiState), Instant.now().truncatedTo(ChronoUnit.SECONDS));
        workspaces.update(workspace);
        return saved(username, admin, workspace);
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        workspaces.delete(find(username, admin, id));
    }

    private Workspaces find(String username, boolean admin, long id) {
        Users user = user(username);
        Workspaces workspace = workspaces.findById(id);
        if (workspace == null || !admin && !user.getId().equals(workspace.getUser().getId())) {
            throw new NotFoundException("Workspace not found: " + id);
        }
        return workspace;
    }

    private Users user(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        if (user == null) {
            throw new UnauthorizedException("Missing, invalid or expired token"); // deleted after the login
        }
        return user;
    }

    private void checkObject(String username, boolean admin, String type, long id) {
        if (!isAvailable(username, admin, type, id)) {
            throw invalid("objectId", "there is no " + type + " " + id + " that you can open");
        }
    }

    private boolean isAvailable(String username, boolean admin, String type, long id) {
        OpenableObject object = objects.get(type);
        return object != null && object.isAvailable(username, admin, id);
    }

    private static String json(Map<String, Object> uiState) {
        if (uiState == null) {
            return null;
        }
        String json = DataManagerServiceBean.write(uiState);
        if (json.getBytes(StandardCharsets.UTF_8).length > MAX_UI_STATE_BYTES) {
            throw invalid("uiState", "is longer than " + MAX_UI_STATE_BYTES + " bytes");
        }
        return json;
    }

    private SavedWorkspace saved(String username, boolean admin, Workspaces workspace) {
        return new SavedWorkspace(workspace.getId(), workspace.getName(), workspace.getObjectType(),
                workspace.getObjectId(),
                workspace.getUiStateJson() == null ? null : DataManagerServiceBean.object(workspace.getUiStateJson()),
                isAvailable(username, admin, workspace.getObjectType(), workspace.getObjectId()),
                workspace.getCreatedAt(), workspace.getUpdatedAt());
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
