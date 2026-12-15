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

/**
 * One kind of object that a workspace can open (GSM4.2). Each kind is a bean of its own: projects today, scenarios with
 * GSM5 and use cases with GSM8. {@code AGENT} and {@code MCP_SERVER} are names for the future.
 */
public interface OpenableObject {

    /** Name of the kind, such as {@code PROJECT}. */
    String type();

    /** Whether the object exists and the user may see it. It never throws because of that. */
    boolean isAvailable(String username, boolean admin, long id);
}
