package io.github.akayashuu.marquetry.showcase;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
        packages = "io.github.akayashuu.marquetry.showcase",
        importOptions = ImportOption.DoNotIncludeTests.class)
final class ArchitectureTest {
    @ArchTest
    static final ArchRule THE_EXAMPLE_ONLY_USES_THE_PUBLIC_MOD =
            noClasses()
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("io.github.akayashuu.marquetry.view..");

    private ArchitectureTest() {}
}
