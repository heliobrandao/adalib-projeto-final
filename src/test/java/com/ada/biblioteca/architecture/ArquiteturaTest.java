package com.ada.biblioteca.architecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import org.springframework.stereotype.Service;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;


import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.ada.biblioteca")
class ArquiteturaTest {

    @ArchTest
    static final com.tngtech.archunit.lang.ArchRule
            controllersNaoDevemAcessarRepositories =

            noClasses()
                .that()
                .resideInAPackage("..controller..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..repository..");

    @ArchTest
    static final com.tngtech.archunit.lang.ArchRule
            servicesDevemEstarNoPacoteService =

            classes()
                .that()
                .areAnnotatedWith(Service.class)
                .should()
                .resideInAPackage("..service..");
}