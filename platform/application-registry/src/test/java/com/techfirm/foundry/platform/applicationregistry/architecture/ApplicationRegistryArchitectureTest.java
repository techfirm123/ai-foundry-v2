package com.techfirm.foundry.platform.applicationregistry.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
    packages = "com.techfirm.foundry.platform.applicationregistry",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ApplicationRegistryArchitectureTest {

  @ArchTest
  static final ArchRule domain_must_not_depend_on_outer_layers =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "..application..",
              "..port..",
              "..adapter..",
              "org.springframework..",
              "jakarta.persistence..")
          .because("Registry domain exceptions must remain framework independent.");

  @ArchTest
  static final ArchRule application_must_not_depend_on_adapters_or_frameworks =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "..adapter..", "org.springframework..", "org.hibernate..", "jakarta.persistence..")
          .because("Application services must depend on ports, not infrastructure.");

  @ArchTest
  static final ArchRule ports_must_not_depend_on_adapters_or_frameworks =
      noClasses()
          .that()
          .resideInAPackage("..port..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "..adapter..", "org.springframework..", "org.hibernate..", "jakarta.persistence..")
          .because("Ports define technology-independent module boundaries.");
}
