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
package com.merlab.stackflow.contract.common;

/**
 * Every route of the StackFlow REST API, in one place (DISENO_REST_UNIFICADO §5 and Annex A.3,
 * DISENO_REVISION_2 §12, DISENO_CLASES_REST §3.9).
 *
 * <p>Each nested class is one area. {@code RESOURCE} is the path of the resource class and the other
 * constants are sub-paths of its methods, so a resource reads:</p>
 * <pre>
 * &#64;Path(ApiPaths.Jobs.RESOURCE)
 * class JobResource {
 *     &#64;GET &#64;Path(ApiPaths.Jobs.EVENTS) ...
 * }
 * </pre>
 * <p>All paths are relative to {@link #API_BASE}; WebSocket paths ({@link WebSockets}) are relative to the
 * context root. Path parameters use the names in {@link Params}.</p>
 */
public final class ApiPaths {

    /** Context root of the web application. */
    public static final String CONTEXT_ROOT = "/stackflow";

    /** Base path of the REST API inside the context root ({@code @ApplicationPath}). */
    public static final String API_BASE = "/api/v1";

    private ApiPaths() {
    }

    /** Names of the path parameters. */
    public static final class Params {
        public static final String ID = "id";
        public static final String USE_CASE_ID = "useCaseId";
        public static final String JOB_ID = "jobId";
        public static final String KEY = "key";
        public static final String ENTITY_ID = "entityId";
        public static final String TOKEN = "token";
        public static final String NAME = "name";
        public static final String SESSION_ID = "sessionId";
        public static final String SIGNAL_ID = "signalId";
        public static final String FILE_ID = "fileId";
        public static final String USER_ID = "userId";
        public static final String RUN_ID = "runId";
        public static final String RUN_A = "a";
        public static final String RUN_B = "b";

        private Params() {
        }
    }

    /** Health and installation info. */
    public static final class Health {
        public static final String RESOURCE = "/health";
        public static final String LIVE = "/live";
        public static final String READY = "/ready";

        private Health() {
        }
    }

    /** {@code GET /info}. */
    public static final class Info {
        public static final String RESOURCE = "/info";

        private Info() {
        }
    }

    /** Login and current user. */
    public static final class Auth {
        public static final String RESOURCE = "/auth";
        public static final String LOGIN = "/login";
        public static final String ME = "/me";
        public static final String REFRESH = "/refresh";

        private Auth() {
        }
    }

    /** API keys of the current user. */
    public static final class ApiKeys {
        public static final String RESOURCE = "/api-keys";
        public static final String BY_ID = "/{id}";

        private ApiKeys() {
        }
    }

    /** Users, roles and personal settings. */
    public static final class Users {
        public static final String RESOURCE = "/users";
        public static final String BY_ID = "/{id}";
        public static final String ROLES = "/{id}/roles";
        public static final String MY_SETTINGS = "/me/settings";
        public static final String MY_PASSWORD = "/me/password";

        private Users() {
        }
    }

    /** Projects, their members and their pipeline. */
    public static final class Projects {
        public static final String RESOURCE = "/projects";
        public static final String BY_ID = "/{id}";
        public static final String MEMBERS = "/{id}/members";
        public static final String MEMBER = "/{id}/members/{userId}";
        /** The program of the project: one pipeline, with versions (DA-015). */
        public static final String PIPELINE = "/{id}/pipeline";
        public static final String PIPELINE_VERSIONS = "/{id}/pipeline/versions";
        public static final String PIPELINE_CURRENT_VERSION = "/{id}/pipeline/current-version";
        public static final String PIPELINE_RUNS = "/{id}/pipeline/runs";
        public static final String PIPELINE_TRACE = "/{id}/pipeline/trace";

        private Projects() {
        }
    }

    /** Administration (ADMIN role). */
    public static final class Admin {
        public static final String RESOURCE = "/admin";
        public static final String CONFIG = "/config";
        public static final String CONFIG_ENTRY = "/config/{key}";
        public static final String COMPONENTS = "/components";
        public static final String METRICS = "/metrics";
        public static final String PEGASUS_RELOAD = "/pegasus/reload";
        public static final String PLUGINS = "/plugins";
        public static final String PLUGIN = "/plugins/{id}";
        public static final String PLUGIN_ENABLE = "/plugins/{id}/enable";
        public static final String PLUGIN_DISABLE = "/plugins/{id}/disable";

        private Admin() {
        }
    }

    /** Audit history (AUDITOR role). */
    public static final class History {
        public static final String RESOURCE = "/history";

        private History() {
        }
    }

    /** Jobs (Orchestrator and Worker). */
    public static final class Jobs {
        public static final String RESOURCE = "/jobs";
        public static final String BY_ID = "/{jobId}";
        public static final String EVENTS = "/{jobId}/events";
        public static final String RESULT = "/{jobId}/result";
        public static final String POST_PROCESS_TASKS = "/{jobId}/post-process-tasks";

        private Jobs() {
        }
    }

    /** Cron schedules. */
    public static final class Schedules {
        public static final String RESOURCE = "/schedules";
        public static final String BY_ID = "/{id}";
        public static final String PAUSE = "/{id}/pause";
        public static final String RESUME = "/{id}/resume";

        private Schedules() {
        }
    }

    /** Operation registry (stackflow-registry). */
    public static final class Operations {
        public static final String RESOURCE = "/operations";
        public static final String BY_TOKEN = "/{token}";
        public static final String EXECUTE = "/{token}/execute";

        private Operations() {
        }
    }

    /** RPN stack: expressions and stateful sessions. */
    public static final class Stack {
        public static final String RESOURCE = "/stack";
        public static final String EVALUATE = "/evaluate";
        public static final String SESSIONS = "/sessions";
        public static final String SESSION = "/sessions/{id}";
        public static final String SESSION_PUSH = "/sessions/{id}/push";
        public static final String SESSION_POP = "/sessions/{id}/pop";
        public static final String SESSION_APPLY = "/sessions/{id}/apply";
        public static final String SESSION_SNAPSHOT = "/sessions/{id}/snapshot";

        private Stack() {
        }
    }

    /** MerLabCore algorithms and examples. */
    public static final class Ml {
        public static final String RESOURCE = "/ml";
        public static final String ALGORITHMS = "/algorithms";
        public static final String ALGORITHM = "/algorithms/{id}";
        public static final String ALGORITHM_RUNS = "/algorithms/{id}/runs";
        public static final String COMPONENTS = "/components";
        public static final String CATALOG = "/catalog";
        public static final String EXAMPLES = "/examples";
        public static final String EXAMPLE_RUNS = "/examples/{key}/runs";

        private Ml() {
        }
    }

    /** Uploaded files (WAV, images, CSV, ...). */
    public static final class Files {
        public static final String RESOURCE = "/files";
        public static final String BY_ID = "/{id}";
        public static final String CONTENT = "/{id}/content";

        private Files() {
        }
    }

    /** Signals and their data. */
    public static final class Signals {
        public static final String RESOURCE = "/signals";
        public static final String BY_ID = "/{id}";
        public static final String DATA = "/{id}/data";
        public static final String IMPORT = "/import";

        private Signals() {
        }
    }

    /** Groups of signals. */
    public static final class SignalGroups {
        public static final String RESOURCE = "/signal-groups";
        public static final String BY_ID = "/{id}";
        public static final String SIGNALS = "/{id}/signals";
        public static final String SIGNAL = "/{id}/signals/{signalId}";

        private SignalGroups() {
        }
    }

    /** Datasets. */
    public static final class Datasets {
        public static final String RESOURCE = "/datasets";
        public static final String BY_ID = "/{id}";
        public static final String IMPORT = "/import";
        public static final String EXPORT = "/{id}/export";
        public static final String DATA = "/{id}/data";

        private Datasets() {
        }
    }

    /** External databases (DBAdapter). */
    public static final class DbConnections {
        public static final String RESOURCE = "/db-connections";
        public static final String BY_ID = "/{id}";
        public static final String TEST = "/{id}/test";
        public static final String IMPORT = "/{id}/import";

        private DbConnections() {
        }
    }

    /** Workspaces: which object is open and how the screen looks (DA-015). */
    public static final class Workspaces {
        public static final String RESOURCE = "/workspaces";
        public static final String BY_ID = "/{id}";

        private Workspaces() {
        }
    }

    /** Use cases of MerLabCore (DA-015); those of PegasusRAG are in {@link Rag}. */
    public static final class UseCases {
        public static final String RESOURCE = "/usecases";
        public static final String BY_ID = "/{id}";
        public static final String RUNS = "/{id}/runs";
        public static final String RUN = "/{id}/runs/{runId}";

        private UseCases() {
        }
    }

    /** Scenarios (ScenarioManager): data, configuration, runs, comparison and golden scenarios. */
    public static final class Scenarios {
        public static final String RESOURCE = "/scenarios";
        public static final String BY_ID = "/{id}";
        public static final String ENTITIES = "/{id}/entities";
        public static final String ENTITY = "/{id}/entities/{entityId}";
        public static final String RUNS = "/{id}/runs";
        /** Many scenarios with one request. */
        public static final String BATCH_RUNS = "/runs";
        public static final String COMPARE = "/{id}/runs/{a}/compare/{b}";
        public static final String GOLDEN = "/{id}/golden";
        public static final String GOLDEN_RUNS = "/golden/runs";

        private Scenarios() {
        }
    }

    /** Archived versions and rollback (Archiving). */
    public static final class Archives {
        public static final String RESOURCE = "/archives";
        public static final String BY_ID = "/{id}";
        public static final String ROLLBACK = "/{id}/rollback";

        private Archives() {
        }
    }

    /** Models: files, local prediction and remote training. */
    public static final class Models {
        public static final String RESOURCE = "/models";
        public static final String BY_ID = "/{id}";
        public static final String FILES = "/{id}/files";
        public static final String FILE = "/{id}/files/{fileId}";
        public static final String TRAIN = "/{id}/train";
        public static final String PREDICT = "/{id}/predict";

        private Models() {
        }
    }

    /** Remote ModelForge (Mac mini). */
    public static final class ModelForge {
        public static final String RESOURCE = "/modelforge";
        public static final String STATUS = "/status";
        public static final String MODELS = "/models";

        private ModelForge() {
        }
    }

    /** Streams (StreamProcessor). */
    public static final class Streams {
        public static final String RESOURCE = "/streams";
        public static final String BY_ID = "/{id}";
        public static final String START = "/{id}/start";
        public static final String STOP = "/{id}/stop";
        public static final String EVENTS = "/{id}/events";
        public static final String RESULTS = "/{id}/results";

        private Streams() {
        }
    }

    /** Alert rules. */
    public static final class AlertRules {
        public static final String RESOURCE = "/alert-rules";
        public static final String BY_ID = "/{id}";

        private AlertRules() {
        }
    }

    /** The language Merlynix (N2.3). */
    public static final class Merlynix {
        public static final String RESOURCE = "/merlynix";
        public static final String PROGRAMS = "/programs";
        public static final String PROGRAM = "/programs/{id}";
        public static final String RUN = "/run";

        private Merlynix() {
        }
    }

    /** Raised alerts. */
    public static final class Alerts {
        public static final String RESOURCE = "/alerts";
        public static final String ACK = "/{id}/ack";

        private Alerts() {
        }
    }

    /** PegasusRAG (optional engine). */
    public static final class Rag {
        public static final String RESOURCE = "/rag";
        public static final String QUERY = "/query";
        public static final String USE_CASES = "/usecases";
        public static final String FLOWS = "/flows";
        public static final String CONVERSATIONS = "/conversations";
        public static final String CONVERSATION = "/conversations/{sessionId}";
        public static final String CONVERSATION_MESSAGES = "/conversations/{sessionId}/messages";
        public static final String SCENARIO_RUNS = "/scenarios/{name}/runs";
        public static final String RUN_LOGS = "/run-logs";
        public static final String RUN_LOG = "/run-logs/{id}";
        public static final String RUN_LOG_RAW = "/run-logs/{id}/raw";
        public static final String RUN_LOG_ANALYSIS = "/run-logs/{id}/analysis";
        public static final String INDEXING = "/indexing";
        public static final String FACTORY_CATALOG = "/factory/catalog";
        public static final String FACTORY_DRAFTS = "/factory/drafts";
        public static final String FACTORY_RECIPE_CHECK = "/factory/recipes/check";
        public static final String FACTORY_PUBLICATIONS = "/factory/publications";
        public static final String FACTORY_DELETION = "/factory/publications/{useCaseId}/deletion";
        public static final String FACTORY_DEACTIVATION = "/factory/publications/{useCaseId}/deactivation";
        public static final String FACTORY_CLEANUP = "/factory/publications/{useCaseId}/cleanup";
        public static final String FACTORY_SCRIPT = "/factory/publications/{useCaseId}/script";
        public static final String FACTORY_SCRIPT_ROLLBACK = "/factory/publications/{useCaseId}/script/rollback";
        public static final String TOOLS = "/tools";
        public static final String TOOL_RUNS = "/tools/{id}/runs";
        public static final String RUN_EXPORT = "/runs/{jobId}/export";

        private Rag() {
        }
    }

    /** WebSocket endpoints, relative to {@link #CONTEXT_ROOT} (not to {@link #API_BASE}). */
    public static final class WebSockets {
        public static final String JOB_EVENTS = "/ws/jobs/{jobId}";
        public static final String STREAM_INGEST = "/ws/streams/{id}/ingest";
        public static final String STREAM_RESULTS = "/ws/streams/{id}/results";
        public static final String ALERTS = "/ws/alerts";

        private WebSockets() {
        }
    }
}
