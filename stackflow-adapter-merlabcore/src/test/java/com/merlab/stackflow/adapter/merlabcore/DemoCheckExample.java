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

import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.ExampleRun;
import java.io.PrintStream;

/**
 * Runs every demo that the server offers, one after the other, and shows which ones work (E4.1). To start in the IDE: Run
 * File. It takes about two minutes. Without a screen on purpose: a demo that opens a window fails and is found.
 */
public final class DemoCheckExample {

    private DemoCheckExample() {
    }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        PrintStream out = System.out;
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter();
        int good = 0;
        int bad = 0;
        for (CatalogEntry demo : merLabCore.catalog()) {
            if (demo.kind() != CatalogEntry.Kind.EXAMPLE || !demo.executable()) {
                continue;
            }
            long start = System.nanoTime();
            try {
                ExampleRun run = merLabCore.runExample(demo.id());
                good++;
                out.printf("OK     %-28s %6d ms %s%n", demo.id(), (System.nanoTime() - start) / 1_000_000,
                        run.chartHtml() == null ? "" : "with chart");
            } catch (StackflowException e) {
                bad++;
                out.printf("FAILED %-28s %s%n", demo.id(), e.getMessage().lines().findFirst().orElse(""));
            }
        }
        out.printf("%d demos work, %d do not%n", good, bad);
    }
}
