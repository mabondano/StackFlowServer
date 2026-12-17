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
package com.merlab.stackflow.plugin;

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;

/** What the server offers to a plugin. */
public interface PluginContext {

    /** The name in the manifest. */
    String pluginName();

    /** Writes a line into the log of the server. */
    void log(String message);

    /**
     * Calculates with an RPN operation of the server, such as {@code fft} of MerLabCore.
     *
     * @param token  from {@code GET /operations}
     * @param inputs what the operation takes, in the order of its example
     * @return what it leaves, bottom first
     */
    List<StackElement> apply(String token, StackElement... inputs);
}
