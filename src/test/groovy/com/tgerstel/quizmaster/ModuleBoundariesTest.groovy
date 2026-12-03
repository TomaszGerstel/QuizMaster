package com.tgerstel.quizmaster

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.ArchRule
import spock.lang.Shared
import spock.lang.Specification

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses

/**
 * Module boundaries from ADR-0001 and decision M2: vertical modules with a hexagon inside each.
 * Legacy packages (com.tgerstel.quizmaster.domain, .adapter, .configuration) are out of scope
 * until ticket 16 removes them; the rules below only select classes of the new modules.
 */
class ModuleBoundariesTest extends Specification {

    private static final String ROOT = 'com.tgerstel.quizmaster'
    private static final List<String> MODULES = ['quiz', 'survey', 'access', 'notification']

    @Shared
    JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(ROOT)

    def "#description"() {
        when:
        rule.check(classes)

        then:
        noExceptionThrown()

        where:
        description                                          | rule
        'quiz does not depend on survey'                     | moduleMustNotDependOn('quiz', 'survey')
        'survey does not depend on quiz'                     | moduleMustNotDependOn('survey', 'quiz')
        'access does not depend on quiz or survey'           | moduleMustNotDependOn('access', 'quiz', 'survey')
        'notification does not depend on quiz or survey'     | moduleMustNotDependOn('notification', 'quiz', 'survey')
        'domain does not depend on application or adapters'  | domainMustNotDependOnOuterLayers()
        'domain is free of Spring, Mongo and servlet types'  | domainMustBeFrameworkFree()
        'application does not depend on adapters'            | applicationMustNotDependOnAdapters()
        'shared kernel depends on no module and no framework'| sharedKernelMustBeIndependent()
        'modules do not depend on the web package'           | modulesMustNotDependOnWeb()
    }

    private static ArchRule sharedKernelMustBeIndependent() {
        noClasses().that().resideInAPackage("${ROOT}.shared..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        (MODULES.collect { pkg(it) } + ["${ROOT}.web..".toString(), 'org.springframework..']) as String[])
                .allowEmptyShould(true)
    }

    private static ArchRule modulesMustNotDependOnWeb() {
        noClasses().that().resideInAnyPackage(MODULES.collect { pkg(it) } as String[])
                .should().dependOnClassesThat().resideInAPackage("${ROOT}.web..")
                .allowEmptyShould(true)
    }

    private static ArchRule moduleMustNotDependOn(String module, String... forbidden) {
        noClasses().that().resideInAPackage(pkg(module))
                .should().dependOnClassesThat().resideInAnyPackage(forbidden.collect { pkg(it) } as String[])
                .allowEmptyShould(true)
    }

    private static ArchRule domainMustNotDependOnOuterLayers() {
        noClasses().that().resideInAnyPackage(layer('domain'))
                .should().dependOnClassesThat().resideInAnyPackage((layer('application') + layer('adapter')) as String[])
                .allowEmptyShould(true)
    }

    private static ArchRule domainMustBeFrameworkFree() {
        noClasses().that().resideInAnyPackage(layer('domain'))
                .should().dependOnClassesThat().resideInAnyPackage(
                        'org.springframework..', 'com.mongodb..', 'org.bson..', 'jakarta.servlet..')
                .allowEmptyShould(true)
    }

    private static ArchRule applicationMustNotDependOnAdapters() {
        noClasses().that().resideInAnyPackage(layer('application'))
                .should().dependOnClassesThat().resideInAnyPackage(layer('adapter'))
                .allowEmptyShould(true)
    }

    private static String pkg(String module) {
        "${ROOT}.${module}..".toString()
    }

    private static String[] layer(String name) {
        MODULES.collect { "${ROOT}.${it}.${name}..".toString() } as String[]
    }
}
