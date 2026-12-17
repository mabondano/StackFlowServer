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
package com.merlab.stackflow.application.data;

import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.plugin.PluginImporter;
import com.merlab.stackflow.storage.importer.FileImporter;
import com.merlab.stackflow.storage.importer.ImportFormat;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/** The format of a plugin (L1.4): foreign code, so its result is checked. */
final class PluginFileImporter implements FileImporter {

    private static final Logger LOG = Logger.getLogger(PluginFileImporter.class.getName());

    private final PluginImporter importer;

    PluginFileImporter(PluginImporter importer) {
        this.importer = importer;
    }

    @Override
    public boolean supports(ImportFormat format) {
        return false; // it is none of the formats of the server
    }

    @Override
    public Set<String> options() {
        return importer.options();
    }

    @Override
    public StackElement read(InputStream content, ElementType target, Map<String, Object> options) throws IOException {
        StackElement element;
        try {
            element = importer.read(content, target, options);
        } catch (StackflowException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            throw new ValidationFailedException("The file is no " + importer.format() + ": " + e.getMessage());
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            LOG.log(Level.WARNING, "The format " + importer.format() + " of a plugin failed", e);
            throw new UnprocessableResultException("The format " + importer.format() + " of a plugin failed: "
                    + e.getClass().getSimpleName(), null);
        }
        if (element == null || element.isReference() || element.type() != target) {
            throw new UnprocessableResultException("The format " + importer.format() + " of a plugin did not make a "
                    + target.name().toLowerCase(), null);
        }
        return element;
    }
}
