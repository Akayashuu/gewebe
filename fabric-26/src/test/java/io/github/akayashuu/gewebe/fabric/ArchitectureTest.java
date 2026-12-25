package io.github.akayashuu.gewebe.fabric;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
        packages = "io.github.akayashuu.gewebe.fabric",
        importOptions = ImportOption.DoNotIncludeTests.class)
final class ArchitectureTest {
    @ArchTest
    static final ArchRule NOTHING_WRITES_TO_THE_CONSOLE =
            noClasses().should().accessClassesThat().haveFullyQualifiedName("java.io.PrintStream");

    private ArchitectureTest() {}
}
