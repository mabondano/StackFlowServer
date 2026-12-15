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
package com.merlab.stackflow.domain.pipeline;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Names of the configuration inside a program (DISENO_GSM §2, P3): an RPN step uses them as variables, and the values of an
 * algorithm as {@code "$name"}. {@code "$stack"} is the top of the stack, so no value can be called {@code stack}.
 */
public final class ConfigNames {

    /** A letter, then letters, digits and {@code _}. */
    public static final String PATTERN = "(?!stack$)[A-Za-z][A-Za-z0-9_]{0,99}";

    private static final Pattern NAME = Pattern.compile(PATTERN);
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$([A-Za-z][A-Za-z0-9_]{0,99}(?:\\.\\w+)?)");

    private ConfigNames() {
    }

    public static boolean isName(String text) {
        return NAME.matcher(text).matches();
    }

    /**
     * What a value of an algorithm stands for: {@code cutoff} for {@code "$cutoff"}, {@code stack.inputs} for
     * {@code "$stack.inputs"}, and {@code null} for an ordinary value.
     */
    public static String placeholder(Object value) {
        if (!(value instanceof String text)) {
            return null;
        }
        Matcher matcher = PLACEHOLDER.matcher(text);
        return matcher.matches() ? matcher.group(1) : null;
    }
}
