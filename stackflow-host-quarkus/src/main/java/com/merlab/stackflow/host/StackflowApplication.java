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
package com.merlab.stackflow.host;

import com.merlab.stackflow.contract.common.ApiPaths;
import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/**
 * The one Jakarta REST application of StackFlowServer.
 *
 * <p>All resources live under {@code /stackflow/api/v1}: the root path {@code /stackflow} comes from
 * {@code quarkus.http.root-path}, the {@code /api/v1} part from {@link ApiPaths#API_BASE}. Quarkus finds
 * the resources by itself (from this module and the Jandex index of {@code stackflow-adapter-jakarta}),
 * so the class stays empty. There must be no second {@code Application} subclass.</p>
 */
@ApplicationPath(ApiPaths.API_BASE)
public class StackflowApplication extends Application {
}
