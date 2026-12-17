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
package com.merlab.stackflow.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Architecture rules of StackFlowServer v2 (docs/v2/design/DECISIONES.md, DA-006 and DA-002;
 * DISENO_REVISION_3 §13).
 *
 * <p>Each rule is a plain JUnit test that calls {@link ArchRule#check(JavaClasses)}. Rules about
 * packages that do not exist yet use {@code allowEmptyShould(true)}: they start guarding a module
 * the moment it is created.</p>
 */
class ArchitectureTest {

    static final String DOMAIN = "com.merlab.stackflow.domain..";
    static final String PORTS = "com.merlab.stackflow.ports..";
    static final String PLUGIN_API = "com.merlab.stackflow.plugin";
    static final String CONTRACT = "com.merlab.stackflow.contract..";
    static final String ADAPTER_JAKARTA = "com.merlab.stackflow.adapter.jakarta..";
    static final String HOST = "com.merlab.stackflow.host..";
    static final String ADAPTER_MERLABCORE = "com.merlab.stackflow.adapter.merlabcore..";
    static final String ADAPTER_MARKET = "com.merlab.stackflow.adapter.market..";
    static final String ADAPTER_MERLYNIX = "com.merlab.stackflow.adapter.merlynix..";
    static final String ADAPTER_PEGASUS = "com.merlab.stackflow.adapter.pegasus..";
    static final String ADAPTER_MODELFORGE = "com.merlab.stackflow.adapter.modelforge..";
    static final String RPN = "com.merlab.stackflow.rpn..";
    static final String STORAGE = "com.merlab.stackflow.storage..";
    static final String JOBS = "com.merlab.stackflow.jobs..";
    static final String PIPELINE = "com.merlab.stackflow.pipeline..";
    static final String SCENARIO = "com.merlab.stackflow.scenario..";
    static final String STACKFLOW = "com.merlab.stackflow..";

    /** R1: domain and ports are pure Java. */
    static final ArchRule DOMAIN_AND_PORTS_DO_NOT_USE_JAKARTA =
            noClasses().that().resideInAnyPackage(DOMAIN, PORTS)
                    .should().dependOnClassesThat().resideInAnyPackage("jakarta..", "javax..")
                    .because("domain and ports are pure Java (DA-006, R1)")
                    .allowEmptyShould(true);

    /** L1.1: a plugin is compiled against its API and the domain, so these two must not need anything else. */
    static final ArchRule PLUGIN_API_IS_SMALL =
            noClasses().that().resideInAPackage(PLUGIN_API)
                    .should().dependOnClassesThat(resideInAPackage("com.merlab..")
                            .and(not(resideInAnyPackage(DOMAIN, PLUGIN_API))).or(resideInAPackage("jakarta..")))
                    .because("a plugin sees only com.merlab.stackflow.plugin and the domain (DA-026)");

    /** R1: the REST contract may only use Bean Validation from Jakarta. */
    static final ArchRule CONTRACT_ONLY_USES_BEAN_VALIDATION =
            noClasses().that().resideInAPackage(CONTRACT)
                    .should().dependOnClassesThat(
                            resideInAPackage("jakarta..").and(not(resideInAPackage("jakarta.validation.."))))
                    .because("DTOs may only use jakarta.validation (R1)")
                    .allowEmptyShould(true);

    /** Only the MerLabCore adapter talks to the MerLabCore library. */
    static final ArchRule ONLY_MERLABCORE_ADAPTER_USES_MERLABCORE =
            noClasses().that().resideInAPackage(STACKFLOW)
                    .and().resideOutsideOfPackage(ADAPTER_MERLABCORE)
                    .should().dependOnClassesThat().resideInAnyPackage("com.merlab.signals..", "com.merlab.nn..",
                            "com.merlab.llm..")
                    .because("MerLabCore is reached only through MerLabCorePort (DISENO_REVISION_2 §2)")
                    .allowEmptyShould(true);

    /** Only the Pegasus adapter talks to the PegasusRAG library. */
    static final ArchRule ONLY_PEGASUS_ADAPTER_USES_PEGASUS =
            noClasses().that().resideInAPackage(STACKFLOW)
                    .and().resideOutsideOfPackage(ADAPTER_PEGASUS)
                    .should().dependOnClassesThat().resideInAPackage("pegasus..")
                    .because("PegasusRAG is reached only through PegasusRagPort (DISENO_REVISION_2 §2)")
                    .allowEmptyShould(true);

    /** The inbound Jakarta adapter is used only by the host. */
    static final ArchRule ONLY_HOST_USES_JAKARTA_ADAPTER =
            noClasses().that().resideInAPackage(STACKFLOW)
                    .and().resideOutsideOfPackages(ADAPTER_JAKARTA, HOST)
                    .should().dependOnClassesThat().resideInAPackage(ADAPTER_JAKARTA)
                    .because("only stackflow-host-quarkus depends on stackflow-adapter-jakarta")
                    .allowEmptyShould(true);

    /** R3: engine adapters are plain Java classes, not EJBs. */
    static final ArchRule ENGINE_ADAPTERS_ARE_NOT_EJBS =
            noClasses().that().resideInAnyPackage(ADAPTER_MERLABCORE, ADAPTER_MARKET, ADAPTER_MERLYNIX, ADAPTER_PEGASUS,
                            ADAPTER_MODELFORGE)
                    .should().dependOnClassesThat().resideInAPackage("jakarta.ejb..")
                    .because("engine adapters are plain Java, exposed by a small CDI producer (R3)")
                    .allowEmptyShould(true);

    /** DA-006: Quarkus with CDI, no EJB anywhere. */
    static final ArchRule NO_CLASS_USES_EJB =
            noClasses().that().resideInAPackage(STACKFLOW)
                    .should().dependOnClassesThat().resideInAPackage("jakarta.ejb..")
                    .because("StackFlowServer uses CDI beans, not EJBs (DA-006)");

    /** R4: only DAO beans use the EntityManager. */
    static final ArchRule ONLY_DAO_BEANS_USE_ENTITY_MANAGER =
            noClasses().that().resideInAPackage(STACKFLOW)
                    .and().haveSimpleNameNotEndingWith("DaoBean")
                    .should().dependOnClassesThat().haveFullyQualifiedName("jakarta.persistence.EntityManager")
                    .because("services access data only through XDao (R4)")
                    .allowEmptyShould(true);

    /** R7: pure Java code does not use JBoss Logging. */
    static final ArchRule PURE_CODE_DOES_NOT_USE_JBOSS_LOGGING =
            noClasses().that().resideInAnyPackage(DOMAIN, PORTS, RPN,
                            ADAPTER_MERLABCORE, ADAPTER_MARKET, ADAPTER_MERLYNIX, ADAPTER_PEGASUS, ADAPTER_MODELFORGE)
                    .should().dependOnClassesThat().resideInAPackage("org.jboss.logging..")
                    .because("pure Java code uses java.util.logging or SLF4J (R7)")
                    .allowEmptyShould(true);

    /** DA-015: a scenario runs a pipeline; the pipeline does not know who runs it. */
    static final ArchRule PIPELINE_DOES_NOT_KNOW_SCENARIOS =
            noClasses().that().resideInAnyPackage(DOMAIN, PORTS, RPN, STORAGE, JOBS, PIPELINE)
                    .should().dependOnClassesThat().resideInAPackage(SCENARIO)
                    .because("stackflow-scenario uses stackflow-pipeline, never the other way round (DA-015)")
                    .allowEmptyShould(true);

    /** DA-015: both modules work with the domain; the DTOs stay in the adapter. */
    static final ArchRule PIPELINES_AND_SCENARIOS_DO_NOT_USE_THE_CONTRACT =
            noClasses().that().resideInAnyPackage(PIPELINE, SCENARIO)
                    .should().dependOnClassesThat().resideInAPackage(CONTRACT)
                    .because("only stackflow-adapter-jakarta translates DTOs (DA-015)")
                    .allowEmptyShould(true);

    /** GSM3.1: the engine itself is plain Java; a bean creates it with {@code new}. */
    static final ArchRule PIPELINE_RUNNER_IS_PLAIN_JAVA =
            noClasses().that().resideInAPackage(PIPELINE).and().haveSimpleNameStartingWith("PipelineRunner")
                    .should().dependOnClassesThat().resideInAnyPackage("jakarta..", STORAGE, JOBS)
                    .because("the pipeline engine is plain Java (DISENO_REVISION_3 §2)")
                    .allowEmptyShould(true);

    private static JavaClasses stackflowClasses;

    @BeforeAll
    static void importClasses() {
        stackflowClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.merlab.stackflow");
    }

    @Test
    void domainAndPortsDoNotUseJakarta() {
        DOMAIN_AND_PORTS_DO_NOT_USE_JAKARTA.check(stackflowClasses);
    }

    @Test
    void pluginApiIsSmall() {
        PLUGIN_API_IS_SMALL.check(stackflowClasses);
    }

    @Test
    void contractOnlyUsesBeanValidation() {
        CONTRACT_ONLY_USES_BEAN_VALIDATION.check(stackflowClasses);
    }

    @Test
    void onlyMerLabCoreAdapterUsesMerLabCore() {
        ONLY_MERLABCORE_ADAPTER_USES_MERLABCORE.check(stackflowClasses);
    }

    @Test
    void onlyPegasusAdapterUsesPegasus() {
        ONLY_PEGASUS_ADAPTER_USES_PEGASUS.check(stackflowClasses);
    }

    @Test
    void onlyHostUsesJakartaAdapter() {
        ONLY_HOST_USES_JAKARTA_ADAPTER.check(stackflowClasses);
    }

    @Test
    void engineAdaptersAreNotEjbs() {
        ENGINE_ADAPTERS_ARE_NOT_EJBS.check(stackflowClasses);
    }

    @Test
    void noClassUsesEjb() {
        NO_CLASS_USES_EJB.check(stackflowClasses);
    }

    @Test
    void onlyDaoBeansUseEntityManager() {
        ONLY_DAO_BEANS_USE_ENTITY_MANAGER.check(stackflowClasses);
    }

    @Test
    void pipelineDoesNotKnowScenarios() {
        PIPELINE_DOES_NOT_KNOW_SCENARIOS.check(stackflowClasses);
    }

    @Test
    void pipelinesAndScenariosDoNotUseTheContract() {
        PIPELINES_AND_SCENARIOS_DO_NOT_USE_THE_CONTRACT.check(stackflowClasses);
    }

    @Test
    void pipelineRunnerIsPlainJava() {
        PIPELINE_RUNNER_IS_PLAIN_JAVA.check(stackflowClasses);
    }

    @Test
    void pureCodeDoesNotUseJBossLogging() {
        PURE_CODE_DOES_NOT_USE_JBOSS_LOGGING.check(stackflowClasses);
    }
}
