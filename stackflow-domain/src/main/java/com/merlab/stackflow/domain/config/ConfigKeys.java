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
package com.merlab.stackflow.domain.config;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Names and default values of the settings read with {@link ConfigProvider} (C5.1, rule R6). A new setting is added here
 * first, so there is one list of everything that can be configured.
 *
 * <p>Not here: the values the server needs before this class can work (database) and the secrets
 * ({@code stackflow.jwt.secret}, {@code stackflow.admin.password}). They are read once at start, only from
 * {@code config/stackflow.local.properties} or the environment, and never from the database.</p>
 */
public final class ConfigKeys {

    /** Browser origins that may call the API (CORS), separated by commas. Default: FlowScope in development. */
    public static final String CORS_ORIGINS = "stackflow.cors.origins";

    /** {@code true} allows jobs of the type {@code TEST_ECHO} (D3.7), from the next start on. Default: {@code false}. */
    public static final String JOBS_TEST_ECHO = "stackflow.jobs.testEcho";

    /** How long a stack session without use stays in the memory (E2.4), as an ISO-8601 duration. Default: 30 minutes. */
    public static final String STACK_SESSION_TTL = "stackflow.stack.sessionTtl";

    /** Most stack sessions of one user at the same time (E2.4), 1 to 100. Default: 10. */
    public static final String STACK_SESSIONS_PER_USER = "stackflow.stack.sessionsPerUser";

    /** Most elements on the stack of a new session (E2.4), 1 to 10000. Default: 256. */
    public static final String STACK_MAX_DEPTH = "stackflow.stack.maxDepth";

    /**
     * The only folder whose files the algorithms of MerLabCore may read and write over REST (DA-012). Default:
     * {@code data/ml-files}, below the folder where the server runs.
     */
    public static final String ML_FILES_DIR = "stackflow.ml.filesDir";

    /**
     * The folder where the server keeps the bytes of the stored files (F1.2); the database keeps only their metadata.
     * Default: {@code data/files}, below the folder where the server runs.
     */
    public static final String STORAGE_DIR = "stackflow.storage.dir";

    /**
     * The folder with the jars of the registered plugins (L1.3), each named by its SHA-256. Default: {@code data/plugins},
     * below the folder where the server runs.
     */
    public static final String PLUGINS_DIR = "stackflow.plugins.dir";

    /** The largest file that may be stored (F1.2), in bytes. Default: 104857600 (100 MiB). */
    public static final String STORAGE_MAX_BYTES = "stackflow.storage.maxBytes";

    /**
     * Most bytes of stored data the server holds in memory to load it whole, for example a signal for the stack
     * (F2.3, ResourceManagerBean): for one load and for all loads at the same time. Default: 268435456 (256 MiB).
     */
    public static final String DATA_MAX_LOAD_BYTES = "stackflow.data.maxLoadBytes";

    /** From this size in bytes a file is imported by a DATA_IMPORT job (F3.6). */
    public static final String DATA_IMPORT_JOB_BYTES = "stackflow.data.importJobBytes";

    /**
     * The only servers from which the algorithms of MerLabCore may read a table over HTTP (E7.6), separated by commas:
     * {@code data.example.org} for any port, {@code localhost:8090} for one. Default: this server, for its samples.
     */
    public static final String ML_HTTP_HOSTS = "stackflow.ml.httpHosts";

    /**
     * Whether {@code LlamaCppLoader} may run a language model inside this server (E16.8, DA-013). Default: {@code false},
     * because this computer does not run language models; they run on a Mac mini or a Linux computer.
     */
    public static final String ML_NATIVE_MODELS = "stackflow.ml.nativeModels";

    /**
     * Another database for the tables of the algorithms (E7.8, DA-013), such as {@code jdbc:mariadb://localhost:3307/ml}.
     * Without it they use the one of the server, but only its tables {@code ml_…}. The password belongs to
     * {@link #ML_DB_PASSWORD}, only in {@code config/stackflow.local.properties} or the environment.
     */
    public static final String ML_DB_URL = "stackflow.ml.db.url";

    /** User of {@link #ML_DB_URL}. */
    public static final String ML_DB_USER = "stackflow.ml.db.user";

    /** Password of {@link #ML_DB_URL}. */
    public static final String ML_DB_PASSWORD = "stackflow.ml.db.password";

    /** How many old versions of each scenario and use case are kept (G5.2). */
    public static final String ARCHIVE_MAX_VERSIONS = "stackflow.archive.maxVersions";

    /** How many streams calculate at the same time (I1.3), 1 to 64, from the next start on. Default: 4. */
    public static final String STREAM_PARALLELISM = "stackflow.stream.parallelism";

    /** Most points of one stream that wait for the calculation (I1.3), 1 to 1000000. Default: 50000. */
    public static final String STREAM_BUFFER_POINTS = "stackflow.stream.bufferPoints";

    /** Where the prices of Kraken come from (I4.3); public, without an account. Default: wss://ws.kraken.com/v2. */
    public static final String STREAM_KRAKEN_URL = "stackflow.stream.krakenUrl";

    /** Where the prices of Binance come from (I4.3); the symbol follows. Default: wss://data-stream.binance.vision/ws. */
    public static final String STREAM_BINANCE_URL = "stackflow.stream.binanceUrl";

    /** Most memory for the trained models of MerLabCore (H2.2, DA-022), in bytes; 0 keeps none. Default: 256 MiB. */
    public static final String ML_MODEL_CACHE_BYTES = "stackflow.ml.modelCacheBytes";

    /**
     * Address of ModelForge on the Mac mini (H3.3, DA-023), such as {@code http://mac-mini.local:8095}. Only used by a
     * build with the profile {@code modelforge}. Without it, ModelForge counts as not installed.
     */
    public static final String MODELFORGE_URL = "stackflow.modelforge.url";

    /** Key of {@link #MODELFORGE_URL}, only in {@code config/stackflow.local.properties} or the environment. */
    public static final String MODELFORGE_API_KEY = "stackflow.modelforge.apiKey";

    /**
     * Name or IP address of the computer with the models and the databases of PegasusRAG (J2.3), such as
     * {@code mac-mini.local}. Only used by a build with the profile {@code pegasus}. Without it, PegasusRAG counts as not
     * installed. A change works after {@code POST /admin/pegasus/reload}.
     */
    public static final String PEGASUS_HOST = "stackflow.pegasus.host";

    /**
     * The folder with the configuration of PegasusRAG (J2.3). Its passwords are in
     * {@code config/local-secrets.properties} of this folder. Default: {@code data/pegasus}, below the folder where the
     * server runs.
     */
    public static final String PEGASUS_DIR = "stackflow.pegasus.dir";

    private static final String JOB_TIMEOUT = "stackflow.jobs.timeout.";
    private static final String JOB_RETRIES = "stackflow.jobs.retries.";

    private static final Pattern SECRET = Pattern.compile("(^|[._-])"
            + "(password|passwd|pwd|secret|token|credentials?|(api|private)[._-]?key)([._-]|$)", Pattern.CASE_INSENSITIVE);

    private static final Map<String, String> DEFAULTS = Map.ofEntries(
            Map.entry(CORS_ORIGINS, "http://localhost:5173"),
            Map.entry(JOBS_TEST_ECHO, "false"),
            Map.entry(STACK_SESSION_TTL, "PT30M"),
            Map.entry(STACK_SESSIONS_PER_USER, "10"),
            Map.entry(STACK_MAX_DEPTH, "256"),
            Map.entry(ARCHIVE_MAX_VERSIONS, "50"),
            Map.entry(STREAM_PARALLELISM, "4"),
            Map.entry(STREAM_BUFFER_POINTS, "50000"),
            Map.entry(STREAM_KRAKEN_URL, "wss://ws.kraken.com/v2"),
            Map.entry(STREAM_BINANCE_URL, "wss://data-stream.binance.vision/ws"),
            Map.entry(ML_MODEL_CACHE_BYTES, "268435456"),
            Map.entry(ML_FILES_DIR, "data/ml-files"),
            Map.entry(PEGASUS_DIR, "data/pegasus"),
            Map.entry(PLUGINS_DIR, "data/plugins"),
            Map.entry(STORAGE_DIR, "data/files"),
            Map.entry(STORAGE_MAX_BYTES, "104857600"),
            Map.entry(ML_HTTP_HOSTS, "localhost:8090"),
            Map.entry(ML_NATIVE_MODELS, "false"),
            Map.entry(DATA_MAX_LOAD_BYTES, "268435456"),
            Map.entry(DATA_IMPORT_JOB_BYTES, "16777216"));

    private ConfigKeys() {
    }

    /**
     * How long a job of this type may take (D3.5), as an ISO-8601 duration such as {@code PT10M}. Default: no limit.
     *
     * @param type name of the type, for example {@code ML_ALGORITHM}
     */
    public static String jobTimeout(String type) {
        return JOB_TIMEOUT + type;
    }

    /**
     * How often a job of this type is tried again if an engine cannot be reached (D3.5), 0 to 10. Default: 0.
     *
     * @param type name of the type, for example {@code RAG_QUERY}
     */
    public static String jobRetries(String type) {
        return JOB_RETRIES + type;
    }

    /** The default value of a key, if it has one. */
    public static Optional<String> defaultValue(String key) {
        return Optional.ofNullable(DEFAULTS.get(key));
    }

    /**
     * {@code true} if the name says that the value is a secret, such as {@code db.password} or {@code mail.api-key}.
     * Secrets are not stored in the table {@code config}, and an old one is never shown.
     */
    public static boolean isSecret(String key) {
        return SECRET.matcher(key).find();
    }
}
