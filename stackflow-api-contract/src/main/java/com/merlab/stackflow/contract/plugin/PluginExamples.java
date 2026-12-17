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
package com.merlab.stackflow.contract.plugin;

/** Examples for Swagger UI of {@code /admin/plugins} (L1.5). */
public final class PluginExamples {

    /** Body of {@code POST /admin/plugins}: fileId and sha256 come from the answer of {@code POST /files}. */
    public static final String REGISTER = """
            {"fileId":"1","sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08","enable":true}""";

    /** The plugin of stackflow-plugin-example, enabled. */
    public static final String ENABLED = """
            {"id":1,"name":"example","version":"1.0.0","kinds":["IMPORTER","OPERATION"],
             "provides":["ex.above","ex.peak","LINES"],"fileName":"stackflow-plugin-example-2.0.0-SNAPSHOT.jar",
             "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08","state":"ENABLED",
             "registeredAt":"2026-12-17T12:00:00Z"}""";

    /** After {@code disable}. */
    public static final String DISABLED = """
            {"id":1,"name":"example","version":"1.0.0","kinds":["IMPORTER","OPERATION"],
             "provides":["ex.above","ex.peak","LINES"],"fileName":"stackflow-plugin-example-2.0.0-SNAPSHOT.jar",
             "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08","state":"DISABLED",
             "registeredAt":"2026-12-17T12:00:00Z"}""";

    /** It could not be loaded. */
    public static final String FAILED = """
            {"id":1,"name":"example","version":"1.0.0","kinds":["IMPORTER","OPERATION"],"provides":[],
             "fileName":"stackflow-plugin-example-2.0.0-SNAPSHOT.jar",
             "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08","state":"FAILED",
             "message":"There is already an operation fft","registeredAt":"2026-12-17T12:00:00Z"}""";

    public static final String LIST = "[" + ENABLED + "]";

    public static final String ERROR_FILE = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"c4a9e7d2-5f1b-4038-9e6a-7b2d0c8f1e54",
             "details":[{"field":"fileId","message":"the file has no Stackflow-Plugin-Name in its manifest"}]}""";

    public static final String ERROR_CHECKSUM = """
            {"code":"CONFLICT","status":409,"message":"File 1 has another checksum; nothing was registered",
             "correlationId":"c4a9e7d2-5f1b-4038-9e6a-7b2d0c8f1e54","details":[]}""";

    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Plugin not found: 7",
             "correlationId":"c4a9e7d2-5f1b-4038-9e6a-7b2d0c8f1e54","details":[]}""";

    private PluginExamples() {
    }
}
