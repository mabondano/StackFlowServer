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
package com.merlab.stackflow.adapter.jakarta.workspace;

import com.merlab.stackflow.contract.workspace.WorkspaceDTO;
import com.merlab.stackflow.scenario.SavedWorkspace;

/** {@code /workspaces} (GSM4.3): {@link SavedWorkspace} → {@link WorkspaceDTO}. Pure Java (R8). */
public final class WorkspaceMapper {

    private WorkspaceMapper() {
    }

    public static WorkspaceDTO toDTO(SavedWorkspace workspace) {
        return new WorkspaceDTO(workspace.id(), workspace.name(), workspace.objectType(), workspace.objectId(),
                workspace.uiState(), workspace.objectAvailable(), workspace.createdAt().toString(),
                workspace.updatedAt().toString());
    }
}
