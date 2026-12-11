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
package com.merlab.stackflow.adapter.merlabcore;

import com.merlab.stackflow.adapter.merlabcore.algorithm.PrintedText;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.function.Supplier;

/**
 * Some operations of MerLabCore print while they calculate ({@code +} prints {@code ADD REQUIRE_EQUAL}). On a server
 * that would fill the log, so during a calculation nothing that <b>this thread</b> prints is shown (E2.3). All other
 * threads print as usual.
 */
final class QuietConsole extends PrintStream {

    private static final ThreadLocal<Boolean> QUIET = new ThreadLocal<>();

    private final PrintStream original;

    private QuietConsole(PrintStream original) {
        super(new Filter(original), true, original.charset());
        this.original = original;
    }

    /** Before it becomes bytes: the console of Windows has no arrows, for example. */
    @Override
    public void print(String text) {
        if (!PrintedText.keep(String.valueOf(text))) {
            super.print(text);
        }
    }

    /** Calculates without printing. */
    static <T> T quietly(Supplier<T> calculation) {
        install();
        Boolean before = QUIET.get();
        QUIET.set(Boolean.TRUE);
        try {
            return calculation.get();
        } finally {
            if (before == null) {
                QUIET.remove();
            }
        }
    }

    /**
     * Runs a demo. {@code ExampleRunner} replaces the console of the whole program meanwhile; afterwards it is this one
     * again, whatever another thread has done in between.
     */
    static <T> T restoring(Supplier<T> demo) {
        PrintStream before;
        synchronized (QuietConsole.class) {
            install();
            before = System.out;
        }
        try {
            return demo.get();
        } finally {
            synchronized (QuietConsole.class) {
                System.setOut(before);
            }
        }
    }

    private static synchronized void install() {
        if (!(System.out instanceof QuietConsole)) {
            System.setOut(new QuietConsole(System.out));
        }
    }

    /** Puts the original console back, when the application stops (in development it starts again in the same process). */
    static synchronized void uninstall() {
        if (System.out instanceof QuietConsole quiet) {
            System.setOut(quiet.original);
        }
    }

    private static final class Filter extends OutputStream {

        private final PrintStream original;

        private Filter(PrintStream original) {
            this.original = original;
        }

        @Override
        public void write(int b) {
            if (!PrintedText.keep(String.valueOf((char) (b & 0xFF))) && QUIET.get() == null) {
                original.write(b);
            }
        }

        @Override
        public void write(byte[] bytes, int offset, int length) throws IOException {
            if (!PrintedText.keep(new String(bytes, offset, length, original.charset())) && QUIET.get() == null) {
                original.write(bytes, offset, length);
            }
        }

        @Override
        public void flush() {
            original.flush();
        }
    }
}
