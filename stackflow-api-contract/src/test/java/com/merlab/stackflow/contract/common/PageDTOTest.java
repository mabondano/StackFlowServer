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

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.core.type.TypeReference;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PageDTOTest {

    private static final TypeReference<PageDTO<ComponentHealthDTO>> PAGE_OF_COMPONENTS = new TypeReference<>() {
    };

    private static PageDTO<ComponentHealthDTO> secondPage() {
        return new PageDTO<>(List.of(new ComponentHealthDTO("database", "UP", null)), 137, 50, 50);
    }

    @Test
    void roundTripKeepsTheElementType() {
        PageDTO<ComponentHealthDTO> page = secondPage();
        assertEquals(page, roundTrip(page, PAGE_OF_COMPONENTS));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"items\":[{\"name\":\"database\",\"status\":\"UP\"}],\"total\":137,\"offset\":50,\"limit\":50}";
        assertEquals(secondPage(), fromJson(json, PAGE_OF_COMPONENTS));
    }

    @Test
    void pageAndEmptyPageAreValid() {
        assertValid(secondPage());
        assertValid(new PageDTO<ComponentHealthDTO>(List.of(), 0, 0, PageRequestParams.DEFAULT_LIMIT));
    }

    @Test
    void itemsAreValidatedToo() {
        PageDTO<ComponentHealthDTO> page = new PageDTO<>(
                List.of(new ComponentHealthDTO("", "UP", null)), 1, 0, 50);
        assertEquals(Set.of("items[0].name"), violatedFields(page));
    }

    @Test
    void itemsListIsRequired() {
        assertEquals(Set.of("items"), violatedFields(new PageDTO<ComponentHealthDTO>(null, 0, 0, 50)));
    }

    @Test
    void requestLimitsAreEnforced() {
        assertValid(new PageRequestParams(PageRequestParams.DEFAULT_OFFSET, PageRequestParams.DEFAULT_LIMIT));
        assertValid(new PageRequestParams(0, 1));
        assertValid(new PageRequestParams(0, PageRequestParams.MAX_LIMIT));
        assertEquals(Set.of("limit"), violatedFields(new PageRequestParams(0, 0)));
        assertEquals(Set.of("limit"), violatedFields(new PageRequestParams(0, PageRequestParams.MAX_LIMIT + 1)));
        assertEquals(Set.of("offset"), violatedFields(new PageRequestParams(-1, 50)));
    }

    @Test
    void pageLimitFollowsTheSameMaximum() {
        assertEquals(Set.of("limit"),
                violatedFields(new PageDTO<ComponentHealthDTO>(List.of(), 0, 0, PageRequestParams.MAX_LIMIT + 1)));
        assertEquals(Set.of("total", "offset"),
                violatedFields(new PageDTO<ComponentHealthDTO>(List.of(), -1, -1, 50)));
    }
}
