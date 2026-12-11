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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class RpnExpressionTest {

    @Test
    void spacesSeparateTheTokens() {
        assertEquals(List.of("a", "b", "+", "mean"), RpnExpression.tokens("  a b\n +\tmean "));
        assertEquals(List.of(), RpnExpression.tokens("  "));
    }

    @Test
    void aTextStaysTogether() {
        assertEquals(List.of("'My title'", "a", "plot"), RpnExpression.tokens("'My title' a plot"));
        assertEquals(List.of("\"It's here\"", "a", "plot"), RpnExpression.tokens("\"It's here\" a plot"));
    }

    @Test
    void anOpenTextIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> RpnExpression.tokens("'My title a plot"));
        assertThrows(IllegalArgumentException.class, () -> RpnExpression.tokens("a \""));
    }
}
