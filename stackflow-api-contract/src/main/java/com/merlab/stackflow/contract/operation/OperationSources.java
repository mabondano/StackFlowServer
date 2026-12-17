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
package com.merlab.stackflow.contract.operation;

/** Values of {@code source} in {@link OperationDTO}, for annotations. */
public final class OperationSources {

    public static final String MERLABCORE_RPN = "MERLABCORE_RPN";
    public static final String STACK = "STACK";
    public static final String MERLABCORE_ALGORITHM = "MERLABCORE_ALGORITHM";
    public static final String PLUGIN = "PLUGIN";
    public static final String MERLYNIX = "MERLYNIX";

    private OperationSources() {
    }
}
