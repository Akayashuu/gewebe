package io.github.akayashuu.marquetry.commentcheck;

import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreeScanner;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

final class AnnotationScanner extends TreeScanner<@Nullable Void, @Nullable Void> {
    private final CompilationUnitTree unit;
    private final SourcePositions positions;
    private final List<AnnotationUse> found = new ArrayList<>();

    private AnnotationScanner(CompilationUnitTree unit, SourcePositions positions) {
        this.unit = unit;
        this.positions = positions;
    }

    static List<AnnotationUse> collect(CompilationUnitTree unit, SourcePositions positions) {
        AnnotationScanner scanner = new AnnotationScanner(unit, positions);
        scanner.scan(unit, null);
        return List.copyOf(scanner.found);
    }

    @Override
    public @Nullable Void visitAnnotation(AnnotationTree annotation, @Nullable Void unused) {
        int start = Math.toIntExact(positions.getStartPosition(unit, annotation));
        found.add(new AnnotationUse(simpleName(annotation.getAnnotationType()), start));
        return super.visitAnnotation(annotation, null);
    }

    static String simpleName(Tree type) {
        if (type instanceof MemberSelectTree qualified) {
            return qualified.getIdentifier().toString();
        }
        return type.toString();
    }
}
