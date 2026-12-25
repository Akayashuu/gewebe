package io.github.akayashuu.marquetry.commentcheck;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.PackageTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.Trees;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticListener;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import org.jspecify.annotations.Nullable;

final class JavaSource {
    private static final String PACKAGE_INFO = "package-info.java";
    private static final int MEBIBYTE = 1024 * 1024;
    private static final int MAX_BYTES = 4 * MEBIBYTE;
    private static final String OVERSIZED =
            "over " + MAX_BYTES / MEBIBYTE + " MiB: commentcheck does not read it, split it";
    private static final String NOT_UTF_8 =
            "not UTF-8: the build compiles sources as UTF-8, save it in that encoding";

    private final Path path;
    private final String text;
    private final CompilationUnitTree unit;
    private final boolean packageInfo;
    private final int packageStart;
    private final List<Declaration> declarations;
    private final List<AnnotationUse> annotations;
    private final Map<Integer, Declaration> byStart;

    private JavaSource(Path path, String text, CompilationUnitTree unit, Trees trees) {
        this.path = path;
        this.text = text;
        this.unit = unit;
        this.packageInfo = String.valueOf(path.getFileName()).equals(PACKAGE_INFO);
        this.declarations = DeclarationScanner.scan(unit, trees.getSourcePositions(), packageInfo);
        PackageTree declared = unit.getPackage();
        this.packageStart =
                declared == null
                        ? 0
                        : Math.toIntExact(
                                trees.getSourcePositions().getStartPosition(unit, declared));
        this.annotations = AnnotationScanner.collect(unit, trees.getSourcePositions());
        this.byStart =
                declarations.stream()
                        .collect(
                                Collectors.toMap(
                                        Declaration::start,
                                        Function.identity(),
                                        (first, second) -> first));
    }

    static JavaSource read(Path path) throws IOException, RejectedSourceException {
        byte[] bytes;
        try (InputStream input = Files.newInputStream(path)) {
            bytes = input.readNBytes(MAX_BYTES + 1);
        }
        if (bytes.length > MAX_BYTES) {
            throw new RejectedSourceException(List.of(new Finding(path, 1, OVERSIZED)));
        }
        return of(path, decoded(path, bytes));
    }

    private static String decoded(Path path, byte[] bytes) throws RejectedSourceException {
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException undecodable) {
            throw new RejectedSourceException(new Finding(path, 1, NOT_UTF_8), undecodable);
        }
    }

    static JavaSource of(Path path, String text) throws IOException, RejectedSourceException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        JavaFileObject file = new InMemorySource(path.toUri(), text);
        List<Finding> errors = new ArrayList<>();
        DiagnosticListener<JavaFileObject> listener =
                diagnostic -> {
                    if (diagnostic.getKind() == Diagnostic.Kind.ERROR) {
                        errors.add(syntaxError(path, diagnostic));
                    }
                };
        JavacTask task =
                (JavacTask)
                        compiler.getTask(
                                null, null, listener, List.of("-proc:none"), null, List.of(file));
        Iterator<? extends CompilationUnitTree> units = task.parse().iterator();
        if (!errors.isEmpty()) {
            throw new RejectedSourceException(errors);
        }
        if (!units.hasNext()) {
            throw new IOException(path + ": javac returned no compilation unit");
        }
        return new JavaSource(path, text, units.next(), Trees.instance(task));
    }

    private static Finding syntaxError(Path path, Diagnostic<? extends JavaFileObject> error) {
        String message = "javac cannot parse this file: " + error.getMessage(Locale.ROOT);
        return new Finding(path, Math.toIntExact(error.getLineNumber()), message);
    }

    Path path() {
        return path;
    }

    String text() {
        return text;
    }

    boolean packageInfo() {
        return packageInfo;
    }

    boolean packageAnnotatedWith(String simpleName) {
        PackageTree declared = unit.getPackage();
        if (declared == null) {
            return false;
        }
        return declared.getAnnotations().stream()
                .map(annotation -> AnnotationScanner.simpleName(annotation.getAnnotationType()))
                .anyMatch(simpleName::equals);
    }

    int packageLine() {
        return line(packageStart);
    }

    int line(int offset) {
        return Math.toIntExact(unit.getLineMap().getLineNumber(offset));
    }

    List<Declaration> declarations() {
        return declarations;
    }

    List<AnnotationUse> annotations() {
        return annotations;
    }

    @Nullable Declaration declarationAt(int offset) {
        return byStart.get(offset);
    }

    private static final class InMemorySource extends SimpleJavaFileObject {
        private final String text;

        InMemorySource(URI uri, String text) {
            super(uri, Kind.SOURCE);
            this.text = text;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return text;
        }
    }
}
