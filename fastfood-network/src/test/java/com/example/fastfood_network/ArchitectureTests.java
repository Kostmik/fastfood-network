package com.example.fastfood_network;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import org.junit.jupiter.api.Test;

import java.util.List;

class ArchitectureTests {
    private static final JavaClasses application =
            new ClassFileImporter()
                    .withImportOption(new ImportOption.DoNotIncludeTests())
                    .importPackages("com.example.fastfood_network");

    @Test
    void layersHaveOneDirection() {
        layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .layer("Controller")
                .definedBy("..controller..")
                .layer("Service")
                .definedBy("..service..")
                .layer("Repository")
                .definedBy("..repository..")
                .layer("Model")
                .definedBy("..model..")
                .whereLayer("Controller")
                .mayNotBeAccessedByAnyLayer()
                .whereLayer("Service")
                .mayOnlyBeAccessedByLayers("Controller")
                .whereLayer("Repository")
                .mayOnlyBeAccessedByLayers("Service")
                .check(application);
    }

    @Test
    void domainIsIndependent() {
        classes()
                .that()
                .resideInAPackage("..model..")
                .should()
                .onlyDependOnClassesThat()
                .resideInAnyPackage("java..", "..model..")
                .check(application);
    }

    @Test
    void modulesAreAcyclic() {
        slices().matching("com.example.fastfood_network.(*)..")
                .should()
                .beFreeOfCycles()
                .check(application);
    }

    @Test
    void purchasingUsesOnlyStockReceiving() {
        noClasses()
                .that()
                .resideInAPackage("..purchasing..")
                .should()
                .dependOnClassesThat(
                        JavaClass.Predicates.resideInAPackage("..inventory..")
                                .and(
                                        DescribedPredicate.not(
                                                com.tngtech.archunit.core.domain.properties.HasName
                                                        .Predicates.nameMatching(
                                                        ".*\\.StockReceiving(\\$Line)?"))))
                .check(application);
    }

    @Test
    void modulesKeepRepositoriesPrivate() {
        for (String module : List.of("inventory", "orders", "purchasing", "analytics")) {
            noClasses()
                    .that()
                    .resideOutsideOfPackage(".." + module + "..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage(".." + module + ".repository..")
                    .check(application);
        }
    }

    @Test
    void ordersAndInventoryAreIndependent() {
        noClasses()
                .that()
                .resideInAPackage("..orders..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("..inventory..", "..analytics..", "..purchasing..")
                .check(application);
        noClasses()
                .that()
                .resideInAPackage("..inventory..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("..orders..", "..analytics..", "..purchasing..")
                .check(application);
    }
}
