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
package com.merlab.stackflow.domain.ml;

import java.util.Objects;

/**
 * What a demo has shown.
 *
 * @param console   the text it printed
 * @param chartHtml its chart as a web page; {@code null} if it draws none
 */
public record ExampleRun(String console, String chartHtml) {

    public ExampleRun {
        Objects.requireNonNull(console, "console");
    }
}
