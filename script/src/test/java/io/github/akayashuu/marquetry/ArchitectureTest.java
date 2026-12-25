package io.github.akayashuu.marquetry;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
        packages = "io.github.akayashuu.marquetry",
        importOptions = ImportOption.DoNotIncludeTests.class)
final class ArchitectureTest {
    @ArchTest
    static final ArchRule PACKAGES_NEVER_DEPEND_ON_EACH_OTHER_IN_CIRCLES =
            slices().matching("io.github.akayashuu.marquetry.(**)").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule NOTHING_WRITES_TO_THE_CONSOLE =
            noClasses().should().accessClassesThat().haveFullyQualifiedName("java.io.PrintStream");

    @ArchTest
    static final ArchRule ONLY_THE_ENGINE_OWNS_A_THREAD =
            noClasses()
                    .that()
                    .doNotHaveSimpleName("Engine")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("java.util.concurrent..");

    private ArchitectureTest() {}
}
