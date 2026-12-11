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

/*
 * POST /ml/algorithms/{id}/runs in Swagger UI (E4.10): the examples of the body have the id of their algorithm as name.
 * Choosing one puts this id into the path field, so that Execute works at once. Loaded by quarkus.swagger-ui.scripts and
 * started by quarkus.swagger-ui.on-complete (application.properties).
 */
function stackflowAlgorithms(ui) {
    'use strict';

    var PATH = window.location.pathname.split('/q/')[0] + '/api/v1/ml/algorithms/{id}/runs';

    document.addEventListener('change', function (event) {
        var list = event.target;
        if (!list.closest || list.tagName !== 'SELECT' || !list.closest('.opblock-section-request-body')) {
            return;
        }
        var path = list.closest('.opblock').querySelector('.opblock-summary-path');
        if (!path || path.getAttribute('data-path') !== PATH) {
            return;
        }
        var operation = ui.specSelectors.specJson().getIn(['paths', PATH, 'post']);
        if (operation.hasIn(['requestBody', 'content', 'application/json', 'examples', list.value])) {
            var id = operation.get('parameters').find(function (parameter) {
                return parameter.get('name') === 'id';
            });
            ui.specActions.changeParamByIdentity([PATH, 'post'], id, list.value, false);
        }
    }, true); // before Swagger UI draws the list again
}
