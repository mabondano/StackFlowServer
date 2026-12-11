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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CatalogQueryTest {

    private static final CatalogEntry K_MEANS = new CatalogEntry("a.KMeansProcessor2", CatalogEntry.Kind.ALGORITHM,
            List.of(), "KMeansProcessor2", "ml", "Groups points", "IMPLEMENTED", List.of(), false);

    private static boolean finds(String text, String category, String status) {
        return new CatalogQuery(text, category, status).matches(K_MEANS);
    }

    @Test
    void allConditionsApplyTogether() {
        assertTrue(CatalogQuery.ALL.matches(K_MEANS));
        assertTrue(finds("POINTS kmeans", "ML", "IMPLEMENTED"));
        assertFalse(finds("points forest", null, null));
        assertFalse(finds("points", "processor", null));
        assertFalse(finds(null, null, "EXPERIMENTAL"));
    }
}
