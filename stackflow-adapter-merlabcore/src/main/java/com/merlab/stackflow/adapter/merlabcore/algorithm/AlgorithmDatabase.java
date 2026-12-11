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
package com.merlab.stackflow.adapter.merlabcore.algorithm;

import java.util.regex.Pattern;

/**
 * Where the algorithms find and store their tables (E7.8, DA-013). It comes only from the configuration: no request gives
 * the address of a database or a password.
 *
 * @param own {@code true} if it is only for the algorithms; in the one of StackFlow they reach only the tables {@code ml_…}
 */
public record AlgorithmDatabase(String url, String user, String password, boolean own) {

    private static final String PREFIX = "ml_";

    /** MerLabCore writes the names into the SQL text, so nothing else than a name may get there. */
    private static final Pattern NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,63}");

    void checkTable(String table, String at) {
        if (!NAME.matcher(table).matches() || !own && !table.startsWith(PREFIX)) {
            throw new InputProblem(at, "must be a name of letters, digits and _" + (own ? "" : " that begins with " + PREFIX));
        }
    }

    static void checkColumn(String column, String at) {
        if (!NAME.matcher(column).matches()) {
            throw new InputProblem(at, "must be a name of letters, digits and _");
        }
    }

    /** Without the password, which must not get into a log. */
    @Override
    public String toString() {
        return "AlgorithmDatabase[url=" + url + ", own=" + own + "]";
    }
}
