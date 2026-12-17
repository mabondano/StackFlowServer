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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;

/** What is wrong with a program, with line and column as an editor counts them: both begin with 1. */
final class Problems extends BaseErrorListener {

    static final String FIELD = "code";

    /** After so many, the rest usually follows from the first ones. */
    private static final int MAX = 20;

    private static final String EXPECTING = "expecting ";
    private static final String MISSING = "missing ";

    private final List<ErrorDetail> found = new ArrayList<>();

    /** @param column as ANTLR counts it, from 0 */
    void add(int line, int column, String message) {
        if (found.size() < MAX) {
            found.add(new ErrorDetail(FIELD, "line " + line + ", column " + (column + 1) + ": " + message));
        }
    }

    void add(Token at, String message) {
        add(at.getLine(), at.getCharPositionInLine(), message);
    }

    @Override
    public void syntaxError(Recognizer<?, ?> recognizer, Object symbol, int line, int column, String message,
            RecognitionException e) {
        if (!(symbol instanceof Token token)) {
            add(line, column, "there is a character that Merlynix does not know, or a text without its closing \"");
        } else if (token.getType() == Token.EOF) {
            add(line, column, "the program stops too early; perhaps an end is missing");
        } else if (token.getType() == MerlynixLexer.NL) {
            add(line, column, "the line stops too early" + expected(message));
        } else {
            add(line, column, "unexpected " + token.getText() + expected(message));
        }
    }

    /** ANTLR says what could stand there; a long list helps nobody. */
    private static String expected(String message) {
        int at = message.indexOf(EXPECTING);
        String what = "";
        if (at >= 0) {
            what = message.substring(at + EXPECTING.length());
        } else if (message.startsWith(MISSING)) {
            what = message.substring(MISSING.length(), message.lastIndexOf(" at "));
        }
        what = what.replace("NL", "a new line").replace("ID", "a name");
        return what.isEmpty() || what.length() > 40 ? "" : "; expected " + what;
    }

    void stopIfAny() {
        if (!found.isEmpty()) {
            throw toException();
        }
    }

    ValidationFailedException toException() {
        return new ValidationFailedException("The program is not correct: " + found.get(0).message(), found);
    }
}
