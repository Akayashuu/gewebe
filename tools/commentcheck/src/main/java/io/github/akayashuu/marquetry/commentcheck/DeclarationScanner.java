package io.github.akayashuu.marquetry.commentcheck;

import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModifiersTree;
import com.sun.source.tree.PackageTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.SourcePositions;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.lang.model.element.Modifier;

final class DeclarationScanner {
    private static final Set<Tree.Kind> INTERFACE_LIKE =
            Set.of(Tree.Kind.INTERFACE, Tree.Kind.ANNOTATION_TYPE);

    private final CompilationUnitTree unit;
    private final SourcePositions positions;
    private final List<Declaration> found = new ArrayList<>();

    private enum Scope {
        TOP_LEVEL,
        API_CLASS,
        API_INTERFACE,
        HIDDEN;

        boolean api() {
            return this != HIDDEN;
        }

        boolean interfaceLike() {
            return this == API_INTERFACE;
        }
    }

    private DeclarationScanner(CompilationUnitTree unit, SourcePositions positions) {
        this.unit = unit;
        this.positions = positions;
    }

    static List<Declaration> scan(
            CompilationUnitTree unit, SourcePositions positions, boolean packageInfo) {
        DeclarationScanner scanner = new DeclarationScanner(unit, positions);
        PackageTree declared = unit.getPackage();
        if (declared != null) {
            String name = "package " + declared.getPackageName();
            int start = scanner.start(declared, declared.getAnnotations());
            Declaration.Doc doc = packageInfo ? Declaration.Doc.REQUIRED : Declaration.Doc.ALLOWED;
            scanner.found.add(new Declaration(name, start, doc));
        }
        for (Tree type : unit.getTypeDecls()) {
            if (type instanceof ClassTree declaredType) {
                scanner.type(declaredType, Scope.TOP_LEVEL);
            }
        }
        return List.copyOf(scanner.found);
    }

    private void type(ClassTree type, Scope enclosing) {
        boolean api = enclosing.api() && visible(type.getModifiers(), enclosing);
        String name = "type " + type.getSimpleName();
        found.add(new Declaration(name, start(type, type.getModifiers()), required(api)));
        Scope inner = inner(api, type);
        for (Tree member : type.getMembers()) {
            member(member, inner);
        }
    }

    private void member(Tree member, Scope scope) {
        switch (member) {
            case ClassTree nested -> type(nested, scope);
            case MethodTree method -> method(method, scope);
            case VariableTree field -> field(field, scope);
            default -> {}
        }
    }

    private void method(MethodTree method, Scope scope) {
        boolean api = scope.api() && visible(method.getModifiers(), scope);
        boolean constructor = method.getName().contentEquals("<init>");
        boolean optional = constructor || overrides(method.getModifiers());
        Declaration.Doc doc = optional ? allowed(api) : required(api);
        String name = constructor ? "constructor" : "method " + method.getName();
        found.add(new Declaration(name, start(method, method.getModifiers()), doc));
    }

    private void field(VariableTree field, Scope scope) {
        boolean api = scope.api() && visible(field.getModifiers(), scope);
        String name = "field " + field.getName();
        found.add(new Declaration(name, start(field, field.getModifiers()), allowed(api)));
    }

    private static Scope inner(boolean api, ClassTree type) {
        if (!api) {
            return Scope.HIDDEN;
        }
        return INTERFACE_LIKE.contains(type.getKind()) ? Scope.API_INTERFACE : Scope.API_CLASS;
    }

    private static Declaration.Doc required(boolean api) {
        return api ? Declaration.Doc.REQUIRED : Declaration.Doc.REFUSED;
    }

    private static Declaration.Doc allowed(boolean api) {
        return api ? Declaration.Doc.ALLOWED : Declaration.Doc.REFUSED;
    }

    private static boolean visible(ModifiersTree modifiers, Scope scope) {
        Set<Modifier> flags = modifiers.getFlags();
        if (flags.contains(Modifier.PUBLIC) || flags.contains(Modifier.PROTECTED)) {
            return true;
        }
        return scope.interfaceLike() && !flags.contains(Modifier.PRIVATE);
    }

    private static boolean overrides(ModifiersTree modifiers) {
        return modifiers.getAnnotations().stream()
                .map(annotation -> annotation.getAnnotationType().toString())
                .anyMatch(type -> type.equals("Override") || type.equals("java.lang.Override"));
    }

    private int start(Tree tree, ModifiersTree modifiers) {
        return start(tree, modifiers.getAnnotations());
    }

    private int start(Tree tree, List<? extends AnnotationTree> annotations) {
        long start = positions.getStartPosition(unit, tree);
        for (AnnotationTree annotation : annotations) {
            start = Math.min(start, positions.getStartPosition(unit, annotation));
        }
        return Math.toIntExact(start);
    }
}
