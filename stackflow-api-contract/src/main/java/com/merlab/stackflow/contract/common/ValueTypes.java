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
package com.merlab.stackflow.contract.common;

/**
 * How a key/value entry stored as text is read: user settings ({@code UserSettingDTO}) and server
 * configuration ({@code ConfigEntryDTO}) use the same types. A missing type means {@link #STRING}.
 */
public final class ValueTypes {

    public static final String STRING = "STRING";
    public static final String NUMBER = "NUMBER";
    public static final String BOOLEAN = "BOOLEAN";
    public static final String JSON = "JSON";

    /** Regular expression that accepts exactly one type name. */
    public static final String PATTERN = "STRING|NUMBER|BOOLEAN|JSON";

    private ValueTypes() {
    }
}
