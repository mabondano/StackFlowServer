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
package com.merlab.stackflow.adapter.modelforge;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.domain.ml.ForgeModel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a {@code model.json} (DA-023). People write these files, so a wrong one is named exactly. Unknown fields are
 * ignored: ModelForge may add some.
 */
final class ModelCards {

    private ModelCards() {
    }

    /** @throws IllegalArgumentException if a needed field is missing or a value has the wrong type */
    static ForgeModel read(JsonNode card) {
        String name = needed(card, "name");
        String task = needed(card, "task");
        String status = needed(card, "status");
        if (!ForgeModel.STATUSES.contains(status)) {
            throw new IllegalArgumentException("status must be one of " + ForgeModel.STATUSES);
        }
        return new ForgeModel(name, version(card), task, status, text(card, "baseModel"),
                text(card, "method"), text(card, "format"), whole(card, "sizeBytes"), text(card, "trainedAt"),
                text(card, "dataset"), metrics(card), usedBy(card), text(card, "notes"));
    }

    /** The text of a field, or {@code null} if it is missing or empty. */
    static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isValueNode() && !value.isNull() && !value.asText().isBlank() ? value.asText() : null;
    }

    private static String needed(JsonNode card, String field) {
        String value = text(card, field);
        if (value == null) {
            throw new IllegalArgumentException(field + " is missing");
        }
        return value;
    }

    private static Integer version(JsonNode card) {
        Long value = whole(card, "version");
        if (value != null && value > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("version is too large");
        }
        return value == null ? null : value.intValue();
    }

    private static Long whole(JsonNode card, String field) {
        JsonNode value = card.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.asLong() < 0) {
            throw new IllegalArgumentException(field + " must be a whole number, 0 or more");
        }
        return value.asLong();
    }

    private static Map<String, Double> metrics(JsonNode card) {
        Map<String, Double> metrics = new LinkedHashMap<>();
        for (Map.Entry<String, JsonNode> metric : card.path("metrics").properties()) {
            if (!metric.getValue().isNumber()) {
                throw new IllegalArgumentException("metrics." + metric.getKey() + " must be a number");
            }
            metrics.put(metric.getKey(), metric.getValue().asDouble());
        }
        return metrics;
    }

    private static List<String> usedBy(JsonNode card) {
        List<String> names = new ArrayList<>();
        card.path("usedBy").forEach(name -> names.add(name.asText()));
        return names;
    }
}
