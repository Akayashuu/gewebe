package dev.vsk.vitrail;

import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

final class PackageDirectionTest {
    @Test
    void packagesNeverDependOnEachOtherInCircles() {
        var classes =
                new ClassFileImporter()
                        .withImportOption(new ImportOption.DoNotIncludeTests())
                        .importPackages("dev.vsk.vitrail");

        slices().matching("dev.vsk.vitrail.(*)..").should().beFreeOfCycles().check(classes);
    }
}
