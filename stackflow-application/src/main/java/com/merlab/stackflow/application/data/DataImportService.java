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
package com.merlab.stackflow.application.data;

import com.merlab.stackflow.domain.stack.ElementType;
import java.util.Map;

/**
 * Turns a stored file into a signal or a dataset (F3.6): {@code POST /signals/import}, {@code POST /datasets/import}
 * and the job {@code DATA_IMPORT}.
 */
public interface DataImportService {

    /**
     * Checks all that can be checked without reading the file: the format for the target, the file and its owner, the
     * options.
     *
     * @return whether the file is so large that a job should import it ({@code stackflow.data.importJobBytes})
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException for a wrong format or option
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is no such file, or it is not yours
     */
    boolean check(String username, boolean admin, ElementType target, String fileId, String format,
            Map<String, Object> options);

    /**
     * Imports the file.
     *
     * @return the reference of the new signal or dataset, such as {@code dataset:7}
     */
    String run(String username, boolean admin, ElementType target, String fileId, String format,
            Map<String, Object> options);
}
