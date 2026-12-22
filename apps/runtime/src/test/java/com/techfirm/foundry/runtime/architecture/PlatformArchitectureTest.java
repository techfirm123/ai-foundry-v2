
package com.techfirm.foundry.runtime.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
    packages = "com.techfirm.foundry",
    importOptions = ImportOption.DoNotIncludeTests.class
)
class PlatformArchitectureTest {

    @ArchTest
    static final ArchRule domain_must_not_depend_on_frameworks =
        noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                "org.springframework..",
                "org.hibernate..",
                "jakarta.persistence.."
            )
            .because("Domain models must remain independent of frameworks and persistence.")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule domain_must_not_depend_on_outer_layers =
        noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                "..application..",
                "..api..",
                "..adapter..",
                "..infrastructure.."
            )
            .because("Domain code must not depend on application, API, or infrastructure layers.")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule application_must_not_depend_on_adapters =
        noClasses()
            .that()
            .resideInAPackage("..application..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                "..adapter..",
                "..infrastructure..",
                "org.springframework..",
                "org.hibernate..",
                "jakarta.persistence.."
            )
            .because("Application services must depend on ports, not infrastructure implementations.")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule platform_must_not_depend_on_agentverse =
        noClasses()
            .that()
            .resideInAPackage("com.techfirm.foundry.platform..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.techfirm.foundry.agentverse..")
            .because("Foundry platform capabilities must remain reusable by independent applications.")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule runtime_must_not_become_a_module_dependency =
        noClasses()
            .that()
            .resideInAnyPackage(
                "com.techfirm.foundry.platform..",
                "com.techfirm.foundry.agentverse..",
                "com.techfirm.foundry.shared.."
            )
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.techfirm.foundry.runtime..")
            .because("The runtime is the composition root and must not be a dependency of business modules.")
            .allowEmptyShould(true);
}
