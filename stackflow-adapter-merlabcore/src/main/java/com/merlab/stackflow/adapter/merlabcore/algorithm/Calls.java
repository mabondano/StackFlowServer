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
package com.merlab.stackflow.adapter.merlabcore.algorithm;

import com.merlab.stackflow.domain.error.UnprocessableResultException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.NoSuchFileException;
import java.sql.SQLException;
import java.util.function.Supplier;

/** Calls MerLabCore. Whatever goes wrong inside becomes a readable error. */
final class Calls {

    private Calls() {
    }

    /** @param self {@code null} for a constructor or a static method */
    static Object invoke(Executable target, Object self, Object[] arguments, String at) {
        try {
            return target instanceof Constructor<?> constructor ? constructor.newInstance(arguments)
                    : ((Method) target).invoke(self, arguments);
        } catch (InvocationTargetException e) {
            throw failed(e.getCause(), at);
        } catch (ReflectiveOperationException e) {
            throw failed(e, at);
        }
    }

    /** Several calls, not through reflection. */
    static <T> T calculate(Supplier<T> work, String at) {
        try {
            return work.get();
        } catch (RuntimeException | Error e) {
            throw failed(e, at);
        }
    }

    private static UnprocessableResultException failed(Throwable cause, String at) {
        if (cause instanceof UnprocessableResultException known) {
            return known;
        }
        if (cause instanceof OutOfMemoryError) {
            return new UnprocessableResultException(at + ": it needs more memory than the server has", null);
        }
        if (cause instanceof Error error && !(error instanceof LinkageError) && !(error instanceof StackOverflowError)) {
            throw error;
        }
        if (cause instanceof NoSuchFileException file) {
            return new UnprocessableResultException(at + ": the server does not have the file " + file.getFile(), null);
        }
        if (cause instanceof SQLException || cause.getCause() instanceof SQLException) {
            return new UnprocessableResultException(at + ": "
                    + reason((SQLException) (cause instanceof SQLException ? cause : cause.getCause())), null);
        }
        String reason = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
        return new UnprocessableResultException(at + ": " + reason, null);
    }

    /** What a wrong table or column is called; nothing else about the database of the server. */
    private static String reason(SQLException problem) {
        String state = String.valueOf(problem.getSQLState());
        return switch (state) {
            case "42S02", "42S22" -> problem.getMessage().replaceFirst("^\\(conn=\\d+\\) ", "")
                    .replaceAll("'[^'.]+\\.([^'.]+)'", "'$1'");
            default -> state.startsWith("08") ? "the database cannot be reached"
                    : "the database refused it (SQLState " + state + ")";
        };
    }
}
