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
package com.merlab.stackflow.plugin.example;

import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.plugin.PluginImporter;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** {@code LINES}: a text file with one number per line. The option {@code skip} leaves out the first lines. */
class LinesImporter implements PluginImporter {

    @Override
    public String format() {
        return "LINES";
    }

    @Override
    public Set<ElementType> targets() {
        return Set.of(ElementType.SIGNAL);
    }

    @Override
    public Set<String> options() {
        return Set.of("skip");
    }

    @Override
    public StackElement read(InputStream content, ElementType target, Map<String, Object> options) throws IOException {
        int skip = options.get("skip") instanceof Number number ? number.intValue() : 0;
        List<Double> values = new ArrayList<>();
        BufferedReader lines = new BufferedReader(new InputStreamReader(content, StandardCharsets.UTF_8));
        int at = 0;
        for (String line = lines.readLine(); line != null; line = lines.readLine()) {
            at++;
            if (at <= skip || line.isBlank()) {
                continue;
            }
            try {
                values.add(Double.valueOf(line.strip()));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Line " + at + " is no number");
            }
        }
        if (values.isEmpty()) {
            throw new IllegalArgumentException("The file has no numbers");
        }
        return StackElement.signal(values);
    }
}
