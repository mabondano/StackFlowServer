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

/** Keeps the text that MerLabCore prints in this thread, for the classes whose result is a text on the console. */
public final class PrintedText {

    private static final ThreadLocal<StringBuilder> TEXT = new ThreadLocal<>();

    private PrintedText() {
    }

    static String of(Runnable calculation) {
        TEXT.set(new StringBuilder());
        try {
            calculation.run();
            return TEXT.get().toString().replace(System.lineSeparator(), "\n");
        } finally {
            TEXT.remove();
        }
    }

    /**
     * For the console.
     *
     * @return {@code false} if nobody asked for the text
     */
    public static boolean keep(String text) {
        StringBuilder kept = TEXT.get();
        if (kept != null) {
            kept.append(text);
        }
        return kept != null;
    }
}
