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
package com.merlab.stackflow.adapter.merlabcore;

import com.merlab.signals.miniserver.AlgorithmCatalog;
import com.merlab.signals.miniserver.AlgorithmDescriptor;
import com.merlab.signals.miniserver.ExampleRunner;
import com.merlab.signals.rpn.RPNOperation;
import com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmDatabase;
import com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmEngine;
import com.merlab.stackflow.adapter.merlabcore.algorithm.ServerAccess;
import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.error.AlgorithmNotExecutableException;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogEntry.Kind;
import com.merlab.stackflow.domain.ml.ExampleRun;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.OperationExtensions;
import com.merlab.stackflow.ports.TrainedAlgorithm;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * {@link MerLabCorePort} with the real MerLabCore (E1.5). Plain Java (R3); {@link MerLabCoreProducer} makes it a bean.
 */
public final class MerLabCoreAdapter implements MerLabCorePort {

    private static final Logger LOG = Logger.getLogger(MerLabCoreAdapter.class.getName());

    /** They also do something outside the stack: store. On the server, plot does not draw (DA-010). */
    private static final Set<String> SIDE_EFFECTS = Set.of("save");

    /** {@code ExampleRunner} replaces the console of the whole program, so two demos must not run at once. */
    private static final Object ONE_DEMO = new Object();

    /** A missing library, for example; after the next colon comes the long path of the server. */
    private static final Pattern JAVA_ERROR = Pattern.compile("ERROR running \\S+ \\(\\w+\\): ([^:]*)");

    /** The message of a demo that does not find its data is only the path. */
    private static final Pattern FILE = Pattern.compile("\\S+\\.(csv|json|txt)");

    private final Map<String, OperationDescriptor> operations = new LinkedHashMap<>();
    private final AlgorithmCatalog library = AlgorithmCatalog.defaultCatalog();
    private final List<CatalogEntry> catalog = Stream.concat(library.list().stream(), ExtraDemos.descriptors().stream())
            .map(MerLabCoreAdapter::describe).toList();

    private final AlgorithmEngine algorithms;
    private final OperationExtensions extensions;

    /** For examples and tests: the files of the algorithms are in the usual folder, and there is no database. */
    public MerLabCoreAdapter() {
        this(new ServerAccess(() -> Path.of(ConfigKeys.defaultValue(ConfigKeys.ML_FILES_DIR).orElseThrow()),
                () -> ConfigKeys.defaultValue(ConfigKeys.ML_HTTP_HOSTS).orElseThrow(),
                () -> new AlgorithmDatabase("", "", "", false)));
    }

    /** @param access what the algorithms may reach outside their own numbers */
    public MerLabCoreAdapter(ServerAccess access) {
        this(access, OperationExtensions.NONE);
    }

    /**
     * @param access     what the algorithms may reach outside their own numbers
     * @param extensions their operations stand in the same list and work in the same expressions (L1.4, N2.4)
     */
    public MerLabCoreAdapter(ServerAccess access, OperationExtensions extensions) {
        this.extensions = extensions;
        algorithms = new AlgorithmEngine(ids(Kind.ALGORITHM), ids(Kind.COMPONENT), access, new ServerFormulas());
        ServerOperations.engine((title, signal) -> { },
                signal -> { }).listOperations().stream().map(MerLabCoreAdapter::describe)
                .forEach(operation -> operations.put(operation.token(), operation));
        StackWords.descriptors().forEach(word -> operations.put(word.token(), word));
    }

    @Override
    public List<OperationDescriptor> listRpnOperations() {
        return Stream.concat(operations.values().stream(), extensions.descriptors().stream()).toList();
    }

    @Override
    public List<OperationDescriptor> listAlgorithms() {
        return catalog.stream().filter(entry -> entry.kind() == Kind.ALGORITHM)
                .map(entry -> new OperationDescriptor(entry.id(), entry.name(), entry.category(), 0,
                        entry.description(), null, OperationSource.MERLABCORE_ALGORITHM, false))
                .toList();
    }

    @Override
    public List<CatalogEntry> catalog() {
        return catalog;
    }

    @Override
    public ExampleRun runExample(String key) {
        ExtraDemos.Demo extra = ExtraDemos.find(key);
        AlgorithmDescriptor demo = extra != null ? extra.descriptor() : library.find(key);
        if (demo == null || demo.exampleClass().isBlank()) {
            throw new NotFoundException("Example not found: " + key);
        }
        if (extra != null && extra.onlyInTheIde() != null) {
            throw new AlgorithmNotExecutableException(demo.id() + extra.onlyInTheIde());
        }
        if (DesktopDemos.contains(demo.id())) {
            throw new AlgorithmNotExecutableException(demo.id()
                    + " opens a window, which nobody would see on a server; run it in the IDE");
        }
        ExampleRunner.RunResult result;
        synchronized (ONE_DEMO) {
            result = QuietConsole.restoring(() -> extra != null ? ExtraDemos.run(extra) : library.run(demo.id()));
        }
        if (!result.success()) {
            String output = result.consoleOutput();
            Matcher error = JAVA_ERROR.matcher(output);
            throw failed(demo.id(), error.lookingAt() ? error.group(1)
                    : output.replace("ERROR running " + demo.id() + ": ", "").replace("ERROR: ", ""));
        }
        return new ExampleRun(result.consoleOutput(), result.chartHtml());
    }

    private List<String> ids(Kind kind) {
        return catalog.stream().filter(entry -> entry.kind() == kind).map(CatalogEntry::id).toList();
    }

    @Override
    public AlgorithmShape describeAlgorithm(String algorithm) {
        return algorithms.describe(algorithm);
    }

    @Override
    public void checkAlgorithm(AlgorithmRun run) {
        QuietConsole.quietly(() -> {
            algorithms.check(run);
            return null;
        });
    }

    @Override
    public AlgorithmOutcome runAlgorithm(AlgorithmRun run) {
        return QuietConsole.quietly(() -> algorithms.run(run));
    }

    @Override
    public TrainedAlgorithm.Training trainAlgorithm(AlgorithmRun run) {
        TrainedAlgorithm.Training training = QuietConsole.quietly(() -> algorithms.train(run));
        TrainedAlgorithm model = training.model();
        return new TrainedAlgorithm.Training(training.outcome(), new TrainedAlgorithm() {

            @Override
            public AlgorithmOutcome run(List<AlgorithmRun.Action> actions) {
                return QuietConsole.quietly(() -> model.run(actions));
            }

            @Override
            public long bytes() {
                return model.bytes();
            }
        });
    }

    private static UnprocessableResultException failed(String key, String message) {
        String here = Path.of("").toAbsolutePath() + File.separator;
        String reason = message.replace(here, "").strip();
        if (reason.equals("null")) {
            reason = "it gives no reason";
        } else if (FILE.matcher(reason).matches()) {
            reason = "the server does not have the file " + reason;
        }
        return new UnprocessableResultException("The demo " + key + " failed: " + reason, null);
    }

    /** A demo of the catalog has an example class; everything else is a class of the library. */
    private static CatalogEntry describe(AlgorithmDescriptor entry) {
        boolean demo = !entry.exampleClass().isBlank();
        Kind kind = demo ? Kind.EXAMPLE : LibraryClasses.kind(entry.id(), entry.category());
        boolean executable = demo ? !DesktopDemos.contains(entry.id()) && ExtraDemos.runsOnTheServer(entry.id())
                : kind == Kind.ALGORITHM && !LibraryClasses.needsFormula(entry.id());
        return new CatalogEntry(entry.id(), kind,
                entry.aliases(), entry.displayName(), entry.category(), entry.description(), entry.status().name(),
                entry.configurableParameters(), executable);
    }

    @Override
    public List<StackElement> applyRpn(String token, List<StackElement> stack, Map<String, Object> options,
            Function<StackElement, String> save) {
        OperationDescriptor operation = operations.get(token);
        if (operation == null) {
            OperationExtensions.Added added = extensions.operation(token);
            operation = added == null ? null : added.descriptor();
        }
        if (operation == null) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("token", "there is no operation " + token)));
        }
        boolean ofMerLabCore = operation.source() == OperationSource.MERLABCORE_RPN;
        if (!ofMerLabCore && !options.isEmpty()) {
            throw new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("params",
                    token + (operation.source() == OperationSource.PLUGIN ? " is an operation of a plugin and takes none"
                            : " takes none"))));
        }
        int rest = Math.max(0, stack.size() - operation.arity());
        try {
            List<StackElement> result = new ArrayList<>(stack.subList(0, rest));
            result.addAll(QuietConsole.quietly(() -> {
                RpnCalculation calculation = new RpnCalculation(stack.subList(rest, stack.size()), save, extensions);
                if (!ofMerLabCore) {
                    calculation.run(List.of(token), Map.of());
                } else {
                    calculation.run(token, options);
                }
                return calculation.result();
            }).stack());
            return result;
        } catch (RpnCalculation.Problem ex) {
            throw new ConflictException(token + ": " + ex.reason());
        }
    }

    @Override
    public RpnResult evaluate(List<String> tokens, List<StackElement> inputs, Map<String, StackElement> variables,
            Function<StackElement, String> save) {
        try {
            return QuietConsole.quietly(() -> {
                RpnCalculation calculation = new RpnCalculation(inputs, save, extensions);
                calculation.run(tokens, variables);
                return calculation.result();
            });
        } catch (RpnCalculation.Problem ex) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("expression", ex.getMessage())));
        }
    }

    @Override
    public StackElement loadHdf5(Path file, String inputs, String targets) {
        com.merlab.signals.data.DataSet data;
        try {
            data = new com.merlab.signals.data.HDF5DataLoader(file, inputs, targets).load();
        } catch (java.io.IOException | RuntimeException ex) {
            throw new UnprocessableResultException("MerLabCore could not read the HDF5 file (tables " + inputs + " and "
                    + targets + " of doubles): " + ex.getClass().getSimpleName() + " " + ex.getMessage(), null);
        }
        List<List<Double>> in = data.getInputs().stream().map(s -> List.copyOf(s.getValues())).toList();
        List<List<Double>> out = data.getTargets().stream().map(s -> List.copyOf(s.getValues())).toList();
        return new StackElement(com.merlab.stackflow.domain.stack.ElementType.DATASET, null,
                Map.of("inputs", in, "targets", out), Map.of());
    }

    @Override
    public EngineHealth health() {
        return EngineHealth.of(ENGINE, works() ? HealthState.UP : HealthState.DOWN);
    }

    /** The mean of 1, 2 and 3, calculated by MerLabCore, is 2. */
    private boolean works() {
        try {
            return List.of(StackElement.scalar(2))
                    .equals(applyRpn("mean", List.of(StackElement.signal(List.of(1.0, 2.0, 3.0)))));
        } catch (RuntimeException | LinkageError ex) {
            LOG.log(Level.WARNING, "MerLabCore does not work", ex);
            return false;
        }
    }

    private static OperationDescriptor describe(RPNOperation operation) {
        String token = operation.getName();
        return new OperationDescriptor(token, token, operation.getCategory(),
                operation.arity(), operation.getDescription(), operation.getExample(), OperationSource.MERLABCORE_RPN,
                SIDE_EFFECTS.contains(token));
    }
}
