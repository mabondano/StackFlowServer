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
package com.merlab.stackflow.adapter.pegasus;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.rag.RagAudit;
import com.merlab.stackflow.domain.rag.RagIssue;
import com.merlab.stackflow.domain.rag.RagOutcome;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagSource;
import com.merlab.stackflow.domain.rag.RagTrace;
import com.merlab.stackflow.domain.rag.RunLog;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads what the MiniServer of PegasusRAG answers (J3.1). An answer is a text with the parts {@code OUTPUT} and
 * {@code AUDIT TRACE}, and the facts of the run as JSON. Nothing is judged or repaired here.
 */
final class PegasusAnswers {

    static final String OK = "OK";
    static final String FAILED = "FAILED";
    static final String ERROR = "ERROR";

    private static final String OUTPUT = "\n\nOUTPUT:\n";
    private static final String TIME = "\n\nExecution time: ";
    private static final String TRACE = "\n\nAUDIT TRACE:\n";
    private static final String UNDERSTANDING = "\n\nQUERY UNDERSTANDING:\n";
    private static final String RUN_LOG = "\n\nRun log: ";
    private static final String QUESTION = "\nQuestion: ";

    private static final Pattern STEP = Pattern.compile("(?m)^- ([^\\s(][^\\n(]*?) \\((.*)\\)$");
    private static final Pattern DURATION = Pattern.compile("duration(?:Ms)?=(\\d+)");
    private static final Pattern KIND = Pattern.compile("(?:outcome|status|event)=([A-Za-z_]+)");
    private static final Pattern SOURCE = Pattern.compile("(?m)^\\s*- Sources?:\\s+(.+?)\\s*$");
    private static final int LONGEST_ID = 200;

    private static final ObjectMapper JSON = new ObjectMapper();

    private PegasusAnswers() {
    }

    static String status(JsonNode answer) {
        return answer.path("telemetry").path("status").asText();
    }

    static RagResult read(String useCaseId, String question, JsonNode answer) {
        String text = answer.path("output").asText().replace("\r\n", "\n");
        JsonNode telemetry = answer.path("telemetry");
        String status = status(answer);
        boolean completed = !FAILED.equals(status) && !ERROR.equals(status);
        // Some use cases give only their text, without saying whether it is valid
        boolean valid = OK.equals(status) ? telemetry.path("valid").asBoolean() : completed;
        List<RagIssue> issues = new ArrayList<>();
        String output = null;
        if (ERROR.equals(status)) {
            issues.add(new RagIssue("PEGASUS_ERROR", errorMessage(text, question), RagIssue.ERROR));
        } else {
            output = output(text);
            if (!completed) {
                issues.add(new RagIssue("PEGASUS_FAILED", "PegasusRAG stopped before the end", RagIssue.ERROR));
            } else if (!valid) {
                issues.add(new RagIssue("NOT_VALID", "PegasusRAG does not accept its own answer", RagIssue.ERROR));
            }
        }
        RagTrace trace = new RagTrace(telemetry.path("runId").asText("-"), useCaseId, null, events(text));
        return new RagResult(completed ? RagOutcome.COMPLETED : RagOutcome.ABORTED, valid, useCaseId, output,
                format(output), sources(output), issues, trace,
                new RagAudit(valid ? "PASSED" : FAILED, null, null));
    }

    /** The library gives only these words when a model is too slow; that Ollama itself is there, the caller knows. */
    static boolean modelDidNotAnswer(RagResult result) {
        StringBuilder said = new StringBuilder(result.output() == null ? "" : result.output());
        result.issues().forEach(issue -> said.append('\n').append(issue.message()));
        return said.indexOf("Could not call Ollama API") >= 0 || said.indexOf("timed out") >= 0;
    }

    private static String withoutEnd(String text) {
        int end = text.lastIndexOf(UNDERSTANDING);
        if (end < 0) {
            end = text.lastIndexOf(RUN_LOG);
        }
        return (end < 0 ? text : text.substring(0, end)).strip();
    }

    /** The text of an answer that is not read yet. */
    static String textOf(String answer) {
        try {
            return withoutEnd(JSON.readTree(answer).path("output").asText());
        } catch (JsonProcessingException e) {
            return ""; // the caller finds out, too
        }
    }

    private static String output(String text) {
        int start = text.indexOf(OUTPUT);
        int end = text.lastIndexOf(TIME);
        return start >= 0 && end >= start + OUTPUT.length()
                ? text.substring(start + OUTPUT.length(), end).strip() : withoutEnd(text);
    }

    private static String errorMessage(String text, String question) {
        String all = withoutEnd(text);
        int start = all.indexOf(QUESTION + question.strip());
        String message = start < 0 ? "" : all.substring(start + QUESTION.length() + question.strip().length()).strip();
        return message.isEmpty() || "null".equals(message) ? "PegasusRAG gives no reason" : message;
    }

    private static String format(String output) {
        if (output == null) {
            return null;
        }
        if (output.startsWith("{") || output.startsWith("[")) {
            try {
                JSON.readTree(output);
                return "JSON";
            } catch (JsonProcessingException e) {
                return "TEXT"; // only looks like JSON
            }
        }
        return "TEXT";
    }

    /** The sources the answer names. It gives no score for them: 0. */
    private static List<RagSource> sources(String output) {
        if (output == null) {
            return List.of();
        }
        return SOURCE.matcher(output).results().map(found -> found.group(1)).distinct()
                .map(source -> new RagSource(RagSource.SOURCE,
                        source.length() > LONGEST_ID ? source.substring(0, LONGEST_ID) : source, 0, null)).toList();
    }

    static List<RagTrace.Event> events(String text) {
        int start = text.lastIndexOf(TRACE);
        if (start < 0) {
            return List.of();
        }
        List<RagTrace.Event> events = new ArrayList<>();
        Matcher steps = STEP.matcher(withoutEnd(text.substring(start)));
        while (steps.find()) {
            Matcher duration = DURATION.matcher(steps.group(2));
            Matcher kind = KIND.matcher(steps.group(2));
            events.add(new RagTrace.Event(steps.group(1), kind.find() ? kind.group(1) : "STEP",
                    duration.find() ? Long.parseLong(duration.group(1)) : 0));
        }
        return events;
    }

    static RunLog runLog(JsonNode summary, List<RunLog.Entry> entries) {
        return new RunLog(summary.path("fileName").asText(), null, text(summary, "useCaseId"), text(summary, "status"),
                text(summary, "timestamp"), summary.path("durationMs").asLong(), entries);
    }

    /** The steps of the run as lines. */
    static List<RunLog.Entry> entries(String log) {
        List<RunLog.Entry> entries = new ArrayList<>();
        for (RagTrace.Event event : events(log.replace("\r\n", "\n"))) {
            entries.add(new RunLog.Entry(entries.size() + 1L, null, "INFO", event.operator(),
                    event.type() + ", " + event.durationMs() + " ms"));
        }
        return entries;
    }

    static RunLog.Analysis analysis(JsonNode summary) {
        return new RunLog.Analysis(summary.path("fileName").asText(), text(summary, "runId"), text(summary, "timestamp"),
                text(summary, "useCaseId"), text(summary, "sessionId"), text(summary, "command"),
                text(summary, "status"), summary.path("valid").asBoolean(), summary.path("durationMs").asLong(),
                text(summary, "model"), text(summary, "guardrailStatus"), texts(summary.path("sources")),
                texts(summary.path("errors")));
    }

    /** @return {@code null} if it is missing or empty */
    static String text(JsonNode node, String field) {
        String text = node.path(field).asText("");
        return text.isBlank() || node.path(field).isNull() ? null : text;
    }

    static List<String> texts(JsonNode list) {
        List<String> texts = new ArrayList<>();
        list.forEach(item -> texts.add(item.asText()));
        return texts;
    }
}
