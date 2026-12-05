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
package com.merlab.stackflow.contract.auth;

/**
 * The roles of StackFlowServer (DISENO_REST_UNIFICADO Annex A.5).
 *
 * <ul>
 *   <li>{@link #VIEWER}: reads catalogs, signals, results, alerts and own settings;</li>
 *   <li>{@link #ANALYST}: VIEWER plus creating and running (ML, RAG, pipelines, scenarios, streams, models);</li>
 *   <li>{@link #AUDITOR}: VIEWER plus history, run logs, RAG conversations and audit;</li>
 *   <li>{@link #ADMIN}: everything, including administration.</li>
 * </ul>
 *
 * <p>DTOs carry roles as text and validate them with {@link #PATTERN}.</p>
 */
public final class Roles {

    public static final String VIEWER = "VIEWER";
    public static final String ANALYST = "ANALYST";
    public static final String AUDITOR = "AUDITOR";
    public static final String ADMIN = "ADMIN";

    /** Regular expression that accepts exactly one role name. */
    public static final String PATTERN = "VIEWER|ANALYST|AUDITOR|ADMIN";

    private Roles() {
    }
}
