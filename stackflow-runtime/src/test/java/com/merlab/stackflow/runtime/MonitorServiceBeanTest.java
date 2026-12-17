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
package com.merlab.stackflow.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.ExampleRun;
import com.merlab.stackflow.domain.ml.ForgeModel;
import com.merlab.stackflow.domain.ml.ForgeStatus;
import com.merlab.stackflow.domain.monitor.Component;
import com.merlab.stackflow.domain.monitor.Component.Kind;
import com.merlab.stackflow.domain.monitor.MetricSource;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.ModelForgePort;
import com.merlab.stackflow.ports.PegasusRagPort;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.junit.jupiter.api.Test;

/** {@link MonitorServiceBean} with simulated readiness checks (the real one is tested in the host). */
class MonitorServiceBeanTest {

    private static HealthCheck check(String name, HealthCheckResponse.Status status) {
        return () -> new HealthCheckResponse(name, status, Optional.of(Map.of("<default>", status.name())));
    }

    private static final HealthCheck DATABASE_UP =
            check(DatabaseHealth.DATASOURCE_CHECK, HealthCheckResponse.Status.UP);
    private static final HealthCheck OTHER_UP = check("Some other check", HealthCheckResponse.Status.UP);

    /** The usual server: ModelForge is optional, so it never lowers the state. */
    private static final ModelForgePort NO_MODELFORGE = new ModelForgePort() {
        @Override
        public ForgeStatus status() {
            return ForgeStatus.notInstalled("not here");
        }

        @Override
        public List<ForgeModel> models() {
            throw new UnsupportedOperationException();
        }

        @Override
        public EngineHealth health() {
            return EngineHealth.of(ENGINE, HealthState.NOT_INSTALLED);
        }
    };

    /** PegasusRAG is optional too; the monitor only asks for its health. */
    private static final PegasusRagPort NO_PEGASUS = (PegasusRagPort) Proxy.newProxyInstance(
            PegasusRagPort.class.getClassLoader(), new Class<?>[]{PegasusRagPort.class}, (proxy, method, args) -> {
                assertEquals("health", method.getName());
                return EngineHealth.of(PegasusRagPort.ENGINE, HealthState.NOT_INSTALLED);
            });

    private static MerLabCorePort merLabCore(HealthState state) {
        return new MerLabCorePort() {
            @Override
            public List<OperationDescriptor> listRpnOperations() {
                return List.of();
            }

            @Override
            public List<CatalogEntry> catalog() {
                throw new UnsupportedOperationException();
            }

            @Override
            public AlgorithmShape describeAlgorithm(String algorithm) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void checkAlgorithm(AlgorithmRun run) {
                throw new UnsupportedOperationException();
            }

            @Override
            public AlgorithmOutcome runAlgorithm(AlgorithmRun run) {
                throw new UnsupportedOperationException();
            }

            @Override
            public ExampleRun runExample(String key) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<OperationDescriptor> listAlgorithms() {
                return List.of();
            }

            @Override
            public List<StackElement> applyRpn(String token, List<StackElement> stack, Map<String, Object> options,
                    Function<StackElement, String> save) {
                throw new UnsupportedOperationException();
            }

            @Override
            public RpnResult evaluate(List<String> tokens, List<StackElement> inputs, Map<String, StackElement> variables,
                    Function<StackElement, String> save) {
                throw new UnsupportedOperationException();
            }

            @Override
            public EngineHealth health() {
                return EngineHealth.of(ENGINE, state);
            }
        };
    }

    private static EngineHealth health(HealthState merLabCore, HealthCheck... checks) {
        return new MonitorServiceBean(List.of(checks), merLabCore(merLabCore), NO_PEGASUS, NO_MODELFORGE,
                List.of(), List.of()).health();
    }

    @Test
    void withoutTheDataSourceCheckOnlyTheEnginesAreComponents() {
        EngineHealth health = health(HealthState.UP, OTHER_UP);
        assertEquals("stackflow", health.engine());
        assertEquals(HealthState.UP, health.state());
        assertEquals(Map.of("merlabcore", HealthState.UP,
                "pegasus", HealthState.NOT_INSTALLED, "modelforge", HealthState.NOT_INSTALLED), health.components());
    }

    @Test
    void databaseUpIsAComponent() {
        EngineHealth health = health(HealthState.UP, OTHER_UP, DATABASE_UP);
        assertEquals(HealthState.UP, health.state());
        assertEquals(Map.of("database", HealthState.UP, "merlabcore", HealthState.UP,
                "pegasus", HealthState.NOT_INSTALLED, "modelforge", HealthState.NOT_INSTALLED), health.components());
    }

    @Test
    void databaseDownBringsTheServerDown() {
        EngineHealth health = health(HealthState.UP,
                check(DatabaseHealth.DATASOURCE_CHECK, HealthCheckResponse.Status.DOWN));
        assertEquals(HealthState.DOWN, health.state());
        assertEquals(Map.of("database", HealthState.DOWN, "merlabcore", HealthState.UP,
                "pegasus", HealthState.NOT_INSTALLED, "modelforge", HealthState.NOT_INSTALLED), health.components());
    }

    @Test
    void aFailingOtherCheckIsSkipped() {
        HealthCheck broken = () -> {
            throw new IllegalStateException("broken check");
        };
        EngineHealth health = health(HealthState.UP, broken, DATABASE_UP);
        assertEquals(Map.of("database", HealthState.UP, "merlabcore", HealthState.UP,
                "pegasus", HealthState.NOT_INSTALLED, "modelforge", HealthState.NOT_INSTALLED), health.components());
    }

    /** The database still works, so the server is not down: users, projects and jobs can be read. */
    @Test
    void merLabCoreDownDegradesTheServer() {
        EngineHealth health = health(HealthState.DOWN, DATABASE_UP);
        assertEquals(HealthState.DEGRADED, health.state());
        assertEquals(Map.of("database", HealthState.UP, "merlabcore", HealthState.DOWN,
                "pegasus", HealthState.NOT_INSTALLED, "modelforge", HealthState.NOT_INSTALLED), health.components());
    }

    /** While the database is off, the numbers of the others are still there. */
    @Test
    void aSourceThatFailsDoesNotHideTheOthers() {
        Logger log = Logger.getLogger(MonitorServiceBean.class.getName());
        log.setLevel(Level.OFF);
        MetricSource broken = () -> {
            throw new IllegalStateException("no database");
        };
        MonitorServiceBean monitor = new MonitorServiceBean(List.of(), merLabCore(HealthState.UP), NO_PEGASUS,
                NO_MODELFORGE, List.of(() -> Map.of("streams.running", 2.0), broken, () -> Map.of("jobs.pending", 1.0)),
                List.of());
        assertEquals("{jobs.pending=1.0, streams.running=2.0}", monitor.metrics().toString());
        log.setLevel(null);
    }

    @Test
    void theComponentsAreInOrderAndSayWhatIsWrong() {
        Component storage = new Component("storage", Kind.STORAGE, HealthState.UP, null, null, null);
        Component database = new Component("database", Kind.DATABASE, HealthState.UP, "11", null, null);
        List<Component> all = new MonitorServiceBean(List.of(), merLabCore(HealthState.DOWN), NO_PEGASUS, NO_MODELFORGE,
                List.of(), List.of(() -> storage, () -> database)).components();
        assertEquals(List.of("database", "merlabcore", "pegasus", "modelforge", "storage", "messaging"),
                all.stream().map(Component::name).toList());
        assertEquals(List.of(HealthState.DOWN, "It cannot calculate"), List.of(all.get(1).state(), all.get(1).detail()));
        assertEquals("not here", all.get(3).detail());
    }

    @Test
    void theJvmHasNumbers() {
        Map<String, Double> jvm = new JvmMetricsBean(new ResourceManagerBean(null)).metrics();
        assertTrue(jvm.get("jvm.heap.used.percent") > 0 && jvm.get("jvm.heap.used.percent") <= 100, jvm.toString());
        assertTrue(jvm.get("jvm.threads") >= 1, jvm.toString());
    }
}
