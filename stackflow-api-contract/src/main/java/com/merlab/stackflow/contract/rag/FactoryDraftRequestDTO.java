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
package com.merlab.stackflow.contract.rag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of {@code POST /rag/factory/drafts} (ADMIN, J7.2): {@code fileIds}, or {@code files} to keep the folders.
 *
 * @param fileIds files of {@code POST /files}: txt, md, html or pdf, at most 20 MB each and 100 MB together
 * @param files   the same files, each with its path
 */
public record FactoryDraftRequestDTO(
        @Size(max = RagIndexingDTO.MAX_FILES) List<@NotBlank @Size(max = 64) String> fileIds,
        @Size(max = RagIndexingDTO.MAX_FILES) List<@NotNull @Valid FileDTO> files) {

    /**
     * One file.
     *
     * @param fileId id of {@code POST /files}
     * @param path   its folders and its name, such as {@code pumps/a.md}; without it, the name of the file
     */
    public record FileDTO(
            @NotBlank @Size(max = 64) String fileId,
            @Size(max = 1024) @Pattern(regexp = "(?!(.*/)?\\.{0,2}(/|$))[^\\\\:\\p{Cntrl}]*",
                    message = "must be a relative path such as pumps/a.md") String path) {
    }
}
