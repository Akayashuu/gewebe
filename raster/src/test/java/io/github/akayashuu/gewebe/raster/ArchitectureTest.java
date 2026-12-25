package io.github.akayashuu.gewebe.raster;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
        packages = "io.github.akayashuu.gewebe.raster",
        importOptions = ImportOption.DoNotIncludeTests.class)
final class ArchitectureTest {
    @ArchTest
    static final ArchRule DRAWING_KNOWS_NOTHING_OF_SCRIPTS =
            noClasses()
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("io.github.akayashuu.gewebe.script..");

    private ArchitectureTest() {}
}
