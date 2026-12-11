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
 * Swagger UI: the examples of these bodies are named after their algorithm (E4.10) or operation (E5.1). Choosing one also
 * writes the name into the path field, so that Execute works at once; what follows a space is only to tell two examples
 * apart. Loaded by quarkus.swagger-ui.scripts and started by quarkus.swagger-ui.on-complete (application.properties).
 */
function stackflowExamples(ui) {
    'use strict';

    var API = window.location.pathname.split('/q/')[0] + '/api/v1';
    var FIELDS = {};
    FIELDS[API + '/ml/algorithms/{id}/runs'] = 'id';
    FIELDS[API + '/operations/{token}/execute'] = 'token';

    document.addEventListener('change', function (event) {
        var list = event.target;
        if (!list.closest || list.tagName !== 'SELECT' || !list.closest('.opblock-section-request-body')) {
            return;
        }
        var summary = list.closest('.opblock').querySelector('.opblock-summary-path');
        var path = summary && summary.getAttribute('data-path');
        if (!FIELDS[path]) {
            return;
        }
        var operation = ui.specSelectors.specJson().getIn(['paths', path, 'post']);
        if (operation.hasIn(['requestBody', 'content', 'application/json', 'examples', list.value])) {
            var field = operation.get('parameters').find(function (parameter) {
                return parameter.get('name') === FIELDS[path];
            });
            ui.specActions.changeParamByIdentity([path, 'post'], field, list.value.split(' ')[0], false);
        }
    }, true); // before Swagger UI draws the list again
}
