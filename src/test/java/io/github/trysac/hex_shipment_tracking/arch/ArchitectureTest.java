package io.github.trysac.hex_shipment_tracking.arch;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * ArchUnit tests of the hexagonal layer rules. The available ArchUnit build has no {@code
 * ImportOption} to skip the test classes, so every rule restricts itself to the production classes
 * by excluding the {@code *Test} classes, which plays the same role as {@code
 * ImportOption.DoNotIncludeTests}.
 */
@AnalyzeClasses(packages = "io.github.trysac.hex_shipment_tracking")
class ArchitectureTest {

  @ArchTest
  static final ArchRule domainPointsOnlyInward =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .and()
          .haveSimpleNameNotEndingWith("Test")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..application..", "..adapters..", "..bootstrap..");

  @ArchTest
  static final ArchRule applicationPointsOnlyInward =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .and()
          .haveSimpleNameNotEndingWith("Test")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..adapters..", "..bootstrap..");

  @ArchTest
  static final ArchRule adaptersNeverCallBootstrap =
      noClasses()
          .that()
          .resideInAPackage("..adapters..")
          .and()
          .haveSimpleNameNotEndingWith("Test")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..bootstrap..");

  @ArchTest
  static final ArchRule domainIsFreeOfFrameworks =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .and()
          .haveSimpleNameNotEndingWith("Test")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("io.grpc..", "com.fasterxml..");

  @ArchTest
  static final ArchRule portsAreInterfaces =
      classes().that().resideInAPackage("..application.port..").should().beInterfaces();
}
