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
package com.merlab.stackflow.contract.rag;

/** JSON examples of {@code /rag} for the OpenAPI document (J1.3). The use cases are those of PegasusRAG. */
public final class RagExamples {

    public static final String USE_CASE_ID = "doc-summary";

    /** A question that needs no database. */
    public static final String QUERY = """
            {"useCaseId":"doc-summary","sessionId":"first-steps",
             "userInput":"The pump runs at 1500 rpm. The filter must be changed every 30 days. Wear gloves."}""";

    /** A question to the language model. */
    public static final String QUERY_LIVE = """
            {"useCaseId":"simple-qa-live","sessionId":"first-steps","userInput":"What is RAG?"}""";

    /** A question about the Bible; its files must be on the computer of the server. */
    public static final String QUERY_BIBLE = """
            {"useCaseId":"bible-qa","sessionId":"first-steps","userInput":"What does Romans 9 say about election?"}""";

    /** The answer. */
    public static final String RESPONSE = """
            {"success":true,"valid":true,"useCaseId":"doc-summary","outputFormat":"TEXT",
             "finalOutput":"The pump runs at 1500 rpm; change the filter every 30 days and wear gloves.",
             "artifacts":[],"errors":[],
             "trace":{"traceId":"3f0c6a52","flowName":"doc-summary","events":[]},
             "auditResponse":{"validation":"PASSED","quality":{}}}""";

    /** 422: the engine does not accept its own answer. */
    public static final String RESPONSE_INVALID = """
            {"success":true,"valid":false,"useCaseId":"bible-qa","outputFormat":"TEXT",
             "finalOutput":"I cannot answer this with the passages I found.","artifacts":[],
             "errors":[{"code":"VALIDATION","message":"The answer is not valid","severity":"ERROR"}]}""";

    /** 202: the job that goes on. */
    public static final String JOB = """
            {"jobId":"3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34","type":"RAG_QUERY","status":"RUNNING",
             "createdAt":"2026-12-16T18:05:00Z","startedAt":"2026-12-16T18:05:00Z",
             "correlationId":"7c1d9e52-84b0-4f36-a5c7-2e90d6b1f483"}""";

    /** Two use cases. */
    public static final String USE_CASES = """
            {"useCases":[{"id":"doc-summary","title":"Document summary","type":"DOCUMENT","tags":[],
               "exampleQuestion":"What is this document about?"},
              {"id":"bible-qa","title":"Bible QA","type":"EXEGESIS","tags":[]}]}""";

    /** The flows. */
    public static final String FLOWS = """
            {"flows":["simple-qa","simple-qa-live","technical-validation-fail"]}""";

    /** PegasusRAG after a new start. */
    public static final String RELOADED = """
            {"name":"pegasus","status":"UP"}""";

    /** Files to index. */
    public static final String INDEXING = """
            {"collection":"pump-manuals","fileIds":["7","8"],"options":{"title":"Pump manuals"}}""";

    /** Files for a draft. */
    public static final String DRAFT = """
            {"fileIds":["7","8"]}""";

    /** The same with their folders. */
    public static final String DRAFT_FOLDERS = """
            {"files":[{"fileId":"7","path":"pump-a/manual.md"},{"fileId":"8","path":"pump-b/manual.md"}]}""";

    /** What PegasusRAG read in them. */
    public static final String DRAFTED = """
            {"draftId":"b47110c9-5a0e-4f0c-9f0e-2d1c6a7b8e90","publishable":true,
             "index":"# Document index\\n\\n- pump-a.md: Pump A","documents":[
              {"path":"pump-a.md","sections":4,"warnings":[],"references":[
               {"href":"pump-b.md","target":"pump-b.md","status":"RESOLVED"}]},
              {"path":"pump-b.md","sections":0,"warnings":["No extractable text"],"references":[]}]}""";

    /** A short catalog. */
    public static final String CATALOG = """
            {"publishing":true,"templates":[
              {"id":"document.corpus-qa:v1","family":"Document","installed":true,"documents":true}],
             "maxSteps":20,"operations":[
              {"id":"document.qa:v1","inputType":"question-request","outputType":"cited-answer","requiredParameters":[],
               "optionalParameters":[]},
              {"id":"document.filter-evidence:v1","inputType":"cited-answer","outputType":"evidence-selection",
               "requiredParameters":[],"optionalParameters":["paths","locators"]}],
             "languages":[{"id":"python","label":"Python","suffix":".py"}],"scriptTypes":["timeline"]}""";

    /** A draft to publish. */
    public static final String PUBLISH = """
            {"draftId":"b47110c9-5a0e-4f0c-9f0e-2d1c6a7b8e90","useCaseId":"pump-manuals","title":"Pump manuals",
             "target":"QDRANT","exampleQuestion":"How often is the filter changed?"}""";

    /** The same with a recipe: the steps of the Research Report, to change them. */
    public static final String PUBLISH_RECIPE = """
            {"draftId":"b47110c9-5a0e-4f0c-9f0e-2d1c6a7b8e90","useCaseId":"pump-report","title":"Pump report",
             "recipe":[{"operationId":"document.qa:v1","parameters":{}},
              {"operationId":"document.summarize-evidence:v1","parameters":{}},
              {"operationId":"output.export-markdown:v1","parameters":{}}]}""";

    /** A research report with a script. */
    public static final String PUBLISH_SCRIPT = """
            {"draftId":"b47110c9-5a0e-4f0c-9f0e-2d1c6a7b8e90","useCaseId":"pump-research",
             "title":"Pump research","scripts":[{"language":"python","name":"groups.py",
              "source":"def execute(report):\\n    return {'evidenceGroups': []}"}]}""";

    /** A recipe to check. */
    public static final String RECIPE = """
            {"recipe":[{"operationId":"document.qa:v1","parameters":{}},
              {"operationId":"document.summarize-evidence:v1","parameters":{}},
              {"operationId":"output.export-markdown:v1","parameters":{}}]}""";

    /** It works. */
    public static final String RECIPE_CHECKED = """
            {"valid":true}""";

    /** It does not work. */
    public static final String RECIPE_REFUSED = """
            {"valid":false,"message":"Recipe step types do not connect"}""";

    /** The published use cases. */
    public static final String PUBLICATIONS = """
            {"publications":[{"id":"pump-manuals","title":"Pump manuals","family":"Document",
             "status":"Available","mode":"Fixed Template","target":"QDRANT"}]}""";

    /** What a deletion would do. */
    public static final String DELETION = """
            {"useCaseId":"pump-manuals","title":"Pump manuals","revision":"5d1f0c",
             "removes":["Qdrant collection"],"keeps":["Run logs"]}""";

    /** Yes, this one. */
    public static final String DEACTIVATION = """
            {"confirm":"pump-manuals","revision":"5d1f0c"}""";

    /** All is removed. */
    public static final String CLEANUP = """
            {"status":"Deleted","steps":{"Qdrant":"Removed"}}""";

    /** The script of a report. */
    public static final String SCRIPT_STATE = """
            {"useCaseId":"pump-research","title":"Pump research","revision":"9a3e71","language":"python",
             "name":"groups.py","previousRevision":"","enableApi":false}""";

    /** Another script for it. */
    public static final String SCRIPT_CHANGE = """
            {"revision":"9a3e71","script":{"language":"python","name":"groups.py",
             "source":"def execute(report):\\n    return {'evidenceGroups': []}"}}""";

    /** Back to the script before. */
    public static final String SCRIPT_ROLLBACK = """
            {"revision":"9a3e71"}""";

    /** Two of the tools. */
    public static final String TOOLS = """
            {"tools":[{"id":"generate-midi-file","parameters":["fileName","content"]},
              {"id":"list-output-files","parameters":["extension","limit"]}]}""";

    /** Chords that become a MIDI file. */
    public static final String TOOL_RUN = """
            {"parameters":{"fileName":"chords.mid","content":"C | Am | F | G"}}""";

    /** The new file. */
    public static final String TOOL_RESULT = """
            {"message":"MIDI file generated","metadata":{},"ref":"file:12"}""";

    /** A question about an image of /files. */
    public static final String QUERY_IMAGE = """
            {"useCaseId":"m58a-ext-image-note-recognition","sessionId":"first-steps","userInput":"file:12"}""";

    /** An answer as a file; that works for every answer. */
    public static final String EXPORT_FILE = """
            {"format":"JSON","target":"FILE","name":"pump answer"}""";

    /** The scores of the sources of an answer as a dataset. */
    public static final String EXPORT = """
            {"format":"CSV","target":"DATASET","name":"pump answers"}""";

    /** The new dataset. */
    public static final String EXPORTED = """
            {"format":"CSV","target":"DATASET","name":"pump answers","ref":"dataset:14"}""";

    /** The conversations. */
    public static final String CONVERSATIONS = """
            {"memoryConfigured":true,"total":1,"items":[{"sessionId":"first-steps","exists":true,
             "memoryConfigured":true,"messageCount":2,"lastActivityEpochMs":1797444000000,"state":"FOUND"}]}""";

    /** One conversation. */
    public static final String CONVERSATION = """
            {"sessionId":"first-steps","exists":true,"memoryConfigured":true,"messageCount":2,
             "lastActivityEpochMs":1797444000000,"state":"FOUND"}""";

    /** PegasusRAG remembers no questions. */
    public static final String CONVERSATION_NO_MEMORY = """
            {"sessionId":"first-steps","exists":false,"memoryConfigured":false,"messageCount":0,
             "state":"MEMORY_NOT_CONFIGURED"}""";

    /** Its messages. */
    public static final String MESSAGES = """
            {"sessionId":"first-steps","total":2,"messages":[
              {"index":0,"role":"user","content":"How fast is the pump?","createdAtEpochMs":1797443990000},
              {"index":1,"role":"assistant","content":"1500 rpm","createdAtEpochMs":1797444000000}]}""";

    /** The newest logs. */
    public static final String RUN_LOGS = """
            {"items":[{"id":"2026-12-16_180500_doc-summary.md","useCaseId":"doc-summary","status":"OK",
             "startedAt":"2026-12-16T18:05:00Z","durationMs":3100}]}""";

    /** One log. */
    public static final String RUN_LOG = """
            {"id":"2026-12-16_180500_doc-summary.md","useCaseId":"doc-summary","status":"OK",
             "startedAt":"2026-12-16T18:05:00Z","durationMs":3100,
             "entries":[{"seq":1,"level":"INFO","message":"Generation completed"}]}""";

    /** What a log says. */
    public static final String RUN_LOG_ANALYSIS = """
            {"id":"2026-12-16_180500_doc-summary.md","timestamp":"2026-12-16T18:05:00Z","useCaseId":"doc-summary",
             "sessionId":"first-steps","status":"OK","valid":true,"durationMs":3100,"model":"llama3.2:3b",
             "sources":[],"errors":[]}""";

    /** 503: this server has no PegasusRAG. */
    public static final String ERROR_NOT_INSTALLED = """
            {"code":"ENGINE_NOT_INSTALLED","status":503,"message":"Engine 'pegasus' is not installed",
             "correlationId":"2b7e4c18-95d0-4f6a-8c3e-d1a7f0b52964",
             "details":[{"field":"engine","message":"pegasus"}]}""";

    /** 503: the Mac mini is off. */
    public static final String ERROR_UNAVAILABLE = """
            {"code":"ENGINE_UNAVAILABLE","status":503,"message":"PegasusRAG cannot reach Ollama",
             "correlationId":"a94d1f36-0e7b-4c52-b8f1-63c9e5d2074a",
             "details":[{"field":"engine","message":"pegasus"}]}""";

    /** 504: the model takes too long. */
    public static final String ERROR_TIMEOUT = """
            {"code":"UPSTREAM_TIMEOUT","status":504,"message":"PegasusRAG did not answer in time",
             "correlationId":"f16b8a03-d2c4-47e9-9a75-0b3e8d61c7f2","details":[]}""";

    /** 404: no such use case. */
    public static final String ERROR_USE_CASE = """
            {"code":"NOT_FOUND","status":404,"message":"Use case of PegasusRAG not found: coffee",
             "correlationId":"71c0e5d9-3a8f-4b26-a4d7-8e92f6b1053c","details":[]}""";

    /** 404: no such log. */
    public static final String ERROR_RUN_LOG = """
            {"code":"NOT_FOUND","status":404,"message":"Run log not found: coffee.md",
             "correlationId":"c85f2a70-6d1e-49b3-8f04-27ae9c3b6d18","details":[]}""";

    /** 409: PegasusRAG has no memory. */
    public static final String ERROR_NO_MEMORY = """
            {"code":"CAPABILITY_NOT_SUPPORTED","status":409,"message":"PegasusRAG keeps no conversations",
             "correlationId":"0d93b7e4-58c2-4a1f-b6e0-f47c1d8a2935","details":[]}""";

    private RagExamples() {
    }
}
