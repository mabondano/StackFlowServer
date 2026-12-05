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
package com.merlab.stackflow.contract.support;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * JSON helpers for DTO tests.
 *
 * <p>The mapper is configured like the REST layer will be (step B1.2): {@code null} fields are left
 * out and unknown properties make deserialization fail, so a typo in a DTO is caught by a test.</p>
 */
public final class JsonTestSupport {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .setSerializationInclusion(JsonInclude.Include.NON_NULL)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    private JsonTestSupport() {
    }

    /** The mapper used by these helpers. */
    public static ObjectMapper mapper() {
        return MAPPER;
    }

    /** Serializes {@code value} to JSON. */
    public static String toJson(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("cannot serialize " + value, e);
        }
    }

    /** Reads {@code json} as an instance of {@code type}. */
    public static <T> T fromJson(String json, Class<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("cannot read " + type.getSimpleName() + " from " + json, e);
        }
    }

    /** Serializes {@code value} and reads it back as {@code type}: the result should equal {@code value}. */
    public static <T> T roundTrip(T value, Class<T> type) {
        return fromJson(toJson(value), type);
    }

    /** Reads {@code json} as a generic type, e.g. {@code new TypeReference<PageDTO<ErrorDTO>>() {}}. */
    public static <T> T fromJson(String json, TypeReference<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("cannot read " + type.getType() + " from " + json, e);
        }
    }

    /** Like {@link #roundTrip(Object, Class)} for generic types such as {@code PageDTO<T>}. */
    public static <T> T roundTrip(T value, TypeReference<T> type) {
        return fromJson(toJson(value), type);
    }
}
