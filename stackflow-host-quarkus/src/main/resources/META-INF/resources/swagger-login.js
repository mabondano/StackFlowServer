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
 * Login box on top of Swagger UI: user name (default "admin") and password. "Log in" calls POST /auth/login and
 * gives the token to Swagger UI (scheme bearerAuth), so nobody has to copy it. Loaded by quarkus.swagger-ui.scripts
 * and started by quarkus.swagger-ui.on-complete (application.properties).
 *
 * While the page stays open the token is renewed before it expires. For that the password is kept only in the memory
 * of this page: never in localStorage, a cookie or the URL. The token itself survives a reload (Swagger UI's
 * persistAuthorization).
 */
function stackflowLogin(ui) {
    'use strict';

    var SCHEME = 'bearerAuth';
    var RENEW_BEFORE_MS = 5 * 60 * 1000;
    var CHECK_EVERY_MS = 30 * 1000;
    var LOGIN_URL = window.location.pathname.split('/q/')[0] + '/api/v1/auth/login';

    var credentials = null; // only in memory, to renew the token
    var expiresAt = 0;
    var busy = false;

    if (document.getElementById('stackflow-login')) {
        return;
    }

    var form = document.createElement('form');
    form.id = 'stackflow-login';
    form.style.cssText = 'display:flex;flex-wrap:wrap;gap:12px;align-items:center;max-width:1420px;margin:16px auto;'
            + 'padding:14px 20px;box-sizing:border-box;border:1px solid #4990e2;border-radius:6px;background:#eef5fd;'
            + 'color:#1f2d3d;font-family:sans-serif;font-size:14px';

    var username = field('Username', 'username', 'text', 'username');
    username.value = 'admin';
    var password = field('Password', 'password', 'password', 'current-password');
    var loginButton = button('Log in', 'submit', '#4990e2', '#ffffff');
    var logoutButton = button('Log out', 'button', '#ffffff', '#1f2d3d');
    var status = document.createElement('strong');
    status.id = 'stackflow-login-status';
    status.setAttribute('role', 'status');
    form.appendChild(status);

    var root = document.getElementById('swagger-ui');
    root.parentNode.insertBefore(form, root);

    form.addEventListener('submit', function (event) {
        event.preventDefault();
        login({username: username.value.trim(), password: password.value});
    });
    logoutButton.addEventListener('click', function () {
        logout('Not logged in');
    });

    restore();
    window.setInterval(check, CHECK_EVERY_MS);
    window.addEventListener('focus', check);

    function login(data) {
        if (busy) {
            return;
        }
        busy = true;
        loginButton.disabled = true;
        fetch(LOGIN_URL, {
            method: 'POST',
            headers: {'Content-Type': 'application/json', 'Accept': 'application/json'},
            body: JSON.stringify(data)
        }).then(function (response) {
            return response.json().then(function (body) {
                if (!response.ok) {
                    logout(message(body));
                    return;
                }
                credentials = data;
                ui.preauthorizeApiKey(SCHEME, body.token);
                ui.authActions.persistAuthorizationIfNeeded(); // preauthorizeApiKey alone is lost on reload
                loggedIn(data.username, body.roles, Date.parse(body.expiresAt));
            });
        }).catch(function () {
            show('The server does not answer. Is it running?', false);
        }).then(function () {
            busy = false;
            loginButton.disabled = false;
        });
    }

    function logout(text) {
        credentials = null;
        expiresAt = 0;
        var authorized = ui.authSelectors.authorized();
        if (authorized && authorized.get && authorized.get(SCHEME)) { // Swagger UI fails if there is no token to drop
            ui.authActions.logoutWithPersistOption([SCHEME]);
        }
        show(text, false);
    }

    /** Renews the token shortly before it expires; without the password in memory it asks for a new login. */
    function check() {
        if (expiresAt === 0) {
            return;
        }
        if (credentials && Date.now() > expiresAt - RENEW_BEFORE_MS) {
            login(credentials);
        } else if (Date.now() > expiresAt) {
            logout('The login has expired. Please log in again.');
        }
    }

    /** After a reload Swagger UI still has the token: show who is logged in, or drop an expired one. */
    function restore() {
        var claims = null;
        try {
            var saved = JSON.parse(window.localStorage.getItem('authorized') || '{}');
            var part = saved[SCHEME].value.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
            claims = JSON.parse(window.atob(part));
        } catch (e) {
            claims = null; // nobody was logged in
        }
        if (!claims || !claims.exp) {
            show('Not logged in', false);
        } else if (claims.exp * 1000 <= Date.now()) {
            logout('The login has expired. Please log in again.');
        } else {
            loggedIn(claims.sub, claims.roles || [], claims.exp * 1000);
        }
    }

    function loggedIn(name, roles, until) {
        expiresAt = until;
        var time = new Date(until).toLocaleTimeString([], {hour: '2-digit', minute: '2-digit'});
        show('✔ Logged in as ' + name + ' (' + roles.join(', ') + ') until ' + time, true);
    }

    /** The message of an ErrorDTO with its field details. */
    function message(body) {
        var details = (body.details || []).filter(function (d) {
            return d.field === 'username' || d.field === 'password';
        }).map(function (d) {
            return d.field + ' ' + d.message;
        });
        return details.length > 0 ? details.join(', ') : body.message || 'Login failed';
    }

    function show(text, ok) {
        status.textContent = text;
        status.style.color = ok ? '#1b7f3b' : '#b3261e';
    }

    function field(label, name, type, autocomplete) {
        var wrapper = document.createElement('label');
        wrapper.textContent = label + ' ';
        var input = document.createElement('input');
        input.name = name;
        input.type = type;
        input.autocomplete = autocomplete;
        input.required = true;
        input.style.cssText = 'padding:8px 10px;border:1px solid #9fb3c8;border-radius:4px;min-width:190px;'
                + 'background:#ffffff;color:#1f2d3d';
        wrapper.appendChild(input);
        form.appendChild(wrapper);
        return input;
    }

    function button(text, type, background, color) {
        var element = document.createElement('button');
        element.type = type;
        element.textContent = text;
        element.style.cssText = 'padding:8px 18px;border:1px solid #4990e2;border-radius:4px;font-weight:bold;'
                + 'cursor:pointer;background:' + background + ';color:' + color;
        form.appendChild(element);
        return element;
    }
}
