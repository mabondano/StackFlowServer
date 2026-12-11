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
package com.merlab.stackflow.rpn;

import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/**
 * Splits an RPN expression into its tokens (E2.1). Spaces separate them, as in MerLabCore; a text in {@code "…"} or
 * {@code '…'} stays together and keeps its quotes: {@code 'My title' a plot}.
 */
public final class RpnExpression {

    private static final Pattern TOKEN = Pattern.compile("\"[^\"]*\"(?!\\S)|'[^']*'(?!\\S)|\\S+");

    private RpnExpression() {
    }

    /**
     * The tokens from left to right.
     *
     * @throws IllegalArgumentException if a quote is not closed
     */
    public static List<String> tokens(String expression) {
        List<String> tokens = TOKEN.matcher(expression).results().map(MatchResult::group).toList();
        for (String token : tokens) {
            char first = token.charAt(0);
            if ((first == '"' || first == '\'') && (token.length() < 2 || token.charAt(token.length() - 1) != first)) {
                throw new IllegalArgumentException("a text is not closed: " + token);
            }
        }
        return tokens;
    }
}
