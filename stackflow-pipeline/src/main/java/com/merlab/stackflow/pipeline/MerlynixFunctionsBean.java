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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ProgramFailedException;
import com.merlab.stackflow.domain.merlynix.ProgramFunction;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.OperationExtensions;
import com.merlab.stackflow.storage.dao.MerlynixProgramDao;
import com.merlab.stackflow.storage.entity.MerlynixPrograms;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The functions of the saved Merlynix programs as operations: {@code function smooth} of the program {@code averages} is
 * {@code averages.smooth}, in expressions, pipelines and other programs (N2.4).
 */
@ApplicationScoped
public class MerlynixFunctionsBean implements OperationExtensions {

    /** Functions of programs that call each other, one inside the other. */
    static final int MAX_DEPTH = 16;

    private static final Pattern TOKEN = Pattern.compile("([A-Za-z_]\\w*)\\.([A-Za-z_]\\w*)");
    private static final ThreadLocal<Calls> CALLS = new ThreadLocal<>();

    private final MerlynixProgramDao programs;
    private final MerlynixSteps merlynix;

    @Inject
    public MerlynixFunctionsBean(MerlynixProgramDao programs, MerlynixSteps merlynix) {
        this.programs = programs;
        this.merlynix = merlynix;
    }

    /** What runs in this thread at the moment. */
    private static final class Calls {
        private final BooleanSupplier stopped;
        private int depth;

        private Calls(BooleanSupplier stopped) {
            this.stopped = stopped;
        }
    }

    @Override
    public List<OperationDescriptor> descriptors() {
        List<OperationDescriptor> all = new ArrayList<>();
        for (MerlynixPrograms program : programs.find(0, Integer.MAX_VALUE)) {
            MerlynixServiceBean.saved(program).functions().forEach(function -> all.add(describe(program, function)));
        }
        return all;
    }

    @Override
    public Added operation(String token) {
        Matcher parts = TOKEN.matcher(token);
        MerlynixPrograms program = parts.matches() ? programs.findByName(parts.group(1)) : null;
        if (program == null || !program.getName().equals(parts.group(1))) { // MariaDB finds Averages for averages, too
            return null;
        }
        return MerlynixServiceBean.saved(program).functions().stream()
                .filter(function -> function.name().equals(parts.group(2))).findFirst()
                .map(function -> new Added(describe(program, function),
                        values -> List.of(call(token, program.getCode(), function.name(), values)))).orElse(null);
    }

    private static OperationDescriptor describe(MerlynixPrograms program, ProgramFunction function) {
        String token = program.getName() + "." + function.name();
        String call = token + "(" + String.join(", ", function.parameters()) + ")";
        return new OperationDescriptor(token, function.name(), "Merlynix", function.parameters().size(),
                call + (program.getDescription() == null ? "" : ": " + program.getDescription()),
                (String.join(" ", function.parameters()) + " " + token).strip(), OperationSource.MERLYNIX, false);
    }

    private StackElement call(String token, String code, String function, List<StackElement> values) {
        Calls outer = CALLS.get();
        Calls calls = outer != null ? outer : new Calls(limit(token));
        if (calls.depth == MAX_DEPTH) {
            throw new ConflictException(token + ": functions of programs call each other without end");
        }
        CALLS.set(calls);
        calls.depth++;
        try {
            return merlynix.call(code, function, values, calls.stopped);
        } catch (ProgramFailedException e) {
            throw new ConflictException(token + ", " + e.getMessage());
        } finally {
            calls.depth--;
            if (outer == null) {
                CALLS.remove();
            }
        }
    }

    /** Ends with the program that has called it; without one, after a while. */
    private static BooleanSupplier limit(String token) {
        BooleanSupplier stopped = MerlynixSteps.running();
        long end = System.nanoTime() + Duration.ofSeconds(MerlynixServiceBean.MAX_SECONDS).toNanos();
        return () -> {
            if (stopped == null && System.nanoTime() - end > 0) {
                throw new ConflictException(token + " needs more than " + MerlynixServiceBean.MAX_SECONDS + " seconds");
            }
            return stopped != null && stopped.getAsBoolean();
        };
    }
}
