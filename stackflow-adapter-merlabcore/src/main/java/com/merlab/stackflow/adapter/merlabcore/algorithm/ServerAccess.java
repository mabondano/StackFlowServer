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
package com.merlab.stackflow.adapter.merlabcore.algorithm;

import java.nio.file.Path;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * What the algorithms may reach outside their own numbers (DA-012, DA-013). Each value is asked every time, so a change of
 * the configuration counts at once.
 *
 * @param files     the only folder that they may read and write
 * @param httpHosts the only servers that they may read from, separated by commas
 * @param database  where they find and store their tables
 * @param nativeModels whether {@code LlamaCppLoader} may run a language model here (E16.8)
 */
public record ServerAccess(Supplier<Path> files, Supplier<String> httpHosts,
        Supplier<AlgorithmDatabase> database, BooleanSupplier nativeModels) {

    /** Without language models in this server. */
    public ServerAccess(Supplier<Path> files, Supplier<String> httpHosts, Supplier<AlgorithmDatabase> database) {
        this(files, httpHosts, database, () -> false);
    }
}
