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
package com.merlab.stackflow.adapter.merlynix;

import java.util.List;
import java.util.Locale;

/** What Merlynix itself knows, because it gives yes or no and not a value of the stack. */
enum Builtin {

    CROSSES_UP, CROSSES_DOWN;

    static final int ARGUMENTS = 2;

    /** @return {@code null} if the name is none of them */
    static Builtin find(String name) {
        for (Builtin one : values()) {
            if (one.name().toLowerCase(Locale.ROOT).equals(name)) {
                return one;
            }
        }
        return null;
    }

    /** From the last but one value to the last one; as the alert rules count it (DA-028). */
    boolean happens(List<?> values, double limit) {
        double before = ((Number) values.get(values.size() - 2)).doubleValue();
        double now = ((Number) values.get(values.size() - 1)).doubleValue();
        return this == CROSSES_UP ? before <= limit && now > limit : before >= limit && now < limit;
    }
}
