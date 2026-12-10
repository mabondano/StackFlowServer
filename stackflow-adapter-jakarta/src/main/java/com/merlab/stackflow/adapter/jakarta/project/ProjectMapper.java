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
package com.merlab.stackflow.adapter.jakarta.project;

import com.merlab.stackflow.contract.project.ProjectDTO;
import com.merlab.stackflow.contract.project.ProjectMemberDTO;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;

/** The entity {@link Projects} → {@link ProjectDTO} (C4.2), its members → {@link ProjectMemberDTO} (C4.3). Pure Java (R8). */
public final class ProjectMapper {

    private ProjectMapper() {
    }

    public static ProjectDTO toDTO(Projects project) {
        return new ProjectDTO(project.getId(), project.getName(), project.getDescription(), project.getOwner().getId(),
                project.getCreatedAt() == null ? null : project.getCreatedAt().toString());
    }

    public static List<ProjectDTO> toDTOs(List<Projects> projects) {
        return projects.stream().map(ProjectMapper::toDTO).toList();
    }

    public static ProjectMemberDTO toMemberDTO(Users member) {
        return new ProjectMemberDTO(member.getId(), member.getUsername());
    }

    public static List<ProjectMemberDTO> toMemberDTOs(List<Users> members) {
        return members.stream().map(ProjectMapper::toMemberDTO).toList();
    }
}
