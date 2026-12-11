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
package com.merlab.stackflow.registry;

import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import java.util.List;

/** Everything the server can do, in one list (DISENO_REVISION_3 §5): first the RPN operations, then the algorithms. */
public interface OperationRegistry {

    /** @throws com.merlab.stackflow.domain.error.NotFoundException if there is no such operation */
    OperationDescriptor get(String token);

    /** In the order of the list; possibly none. */
    List<OperationDescriptor> search(OperationQuery query);

    /** How many operations come from there. */
    long count(OperationSource source);
}
