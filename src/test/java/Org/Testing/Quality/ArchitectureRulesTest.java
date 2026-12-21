package Org.Testing.Quality;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Module 13c: architecture rules written as tests with ArchUnit.
 *
 * <p>Code review catches a wrong dependency once; a rule catches it on every build.
 * ArchUnit reads the compiled classes and fails with the exact class and line that
 * breaks a rule. Writing these rules found a real issue: the payments service used
 * the web layer's request type, so it was changed to take its own {@code PaymentCommand}.
 */
public class ArchitectureRulesTest {

    private JavaClasses service;
    private JavaClasses testFramework;

    @BeforeClass
    public void importClasses() {
        service = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.logesh.payments");
        testFramework = new ClassFileImporter().importPackages("Org.Testing.Framework");
    }

    @Test(description = "Payments service layers: api -> service -> domain, never backwards")
    public void serviceLayersOnlyPointDownwards() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Api").definedBy("com.logesh.payments.api..")
                .layer("Service").definedBy("com.logesh.payments.service..")
                .layer("Events").definedBy("com.logesh.payments.events..")
                .layer("Domain").definedBy("com.logesh.payments.domain..")
                .whereLayer("Api").mayNotBeAccessedByAnyLayer()
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Api")
                .whereLayer("Events").mayOnlyBeAccessedByLayers("Service")
                .whereLayer("Domain").mayOnlyBeAccessedByLayers("Api", "Service", "Events")
                .check(service);
    }

    @Test(description = "Controllers go through the service, never straight to the repository")
    public void controllersDoNotUseRepositories() {
        noClasses().that().resideInAPackage("com.logesh.payments.api..")
                .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .check(service);
    }

    @Test(description = "Production code never depends on test code")
    public void mainCodeDoesNotDependOnTests() {
        noClasses().should().dependOnClassesThat().resideInAPackage("Org.Testing..")
                .check(service);
    }

    @Test(description = "Framework classes hold no shared mutable static state (unsafe in parallel runs)")
    public void frameworkHasNoMutableStaticFields() {
        fields().that().areDeclaredInClassesThat().resideInAPackage("Org.Testing.Framework..")
                .and().areStatic()
                .should().beFinal()
                .because("a static field that can be reassigned is shared, unguarded state between parallel tests;"
                        + " per-thread state belongs in a ThreadLocal (see TestContext)")
                .check(testFramework);
    }

    @Test(description = "Framework code never sleeps: waiting is done with Awaitility or retries")
    public void frameworkDoesNotCallThreadSleep() {
        noClasses().should().callMethod(Thread.class, "sleep", long.class)
                .because("fixed sleeps make suites slow and still flaky; poll for the condition instead")
                .check(testFramework);
    }

    @Test(description = "Framework API clients are named *ApiClient and live in the client package")
    public void apiClientsFollowTheNamingConvention() {
        classes().that().areAssignableTo("Org.Testing.Framework.client.BaseApiClient")
                .and().doNotHaveSimpleName("BaseApiClient")
                .should().haveSimpleNameEndingWith("ApiClient")
                .andShould().resideInAPackage("Org.Testing.Framework.client")
                .check(testFramework);
    }
}
