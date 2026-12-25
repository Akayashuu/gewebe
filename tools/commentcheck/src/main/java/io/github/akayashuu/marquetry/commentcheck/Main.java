package io.github.akayashuu.marquetry.commentcheck;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.Writer;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Starts the comment check over the roots given as arguments. */
public final class Main {
    private Main() {}

    /** Runs the program with the process arguments. */
    public static void main(String[] args) {
        System.exit(run(List.of(args), writerOf(System.out), writerOf(System.err)).code());
    }

    static Exit run(List<String> roots, Writer data, Writer diagnostics) {
        try {
            return check(roots, data, diagnostics);
        } catch (IOException unwritable) {
            reportUnwritable(diagnostics, unwritable);
            return Exit.IO_ERROR;
        }
    }

    private static void reportUnwritable(Writer diagnostics, IOException unwritable) {
        PrintWriter bestEffort = new PrintWriter(diagnostics);
        bestEffort.print(
                "commentcheck: cannot write the findings: " + unwritable.getMessage() + "\n");
        bestEffort.flush();
    }

    private static Exit check(List<String> roots, Writer data, Writer diagnostics)
            throws IOException {
        if (roots.isEmpty()) {
            return diagnose(diagnostics, "usage: commentcheck <root>...\n", Exit.USAGE);
        }
        List<String> lines;
        try {
            lines = findings(roots);
        } catch (IOException unreadable) {
            String text = "commentcheck: " + cause(unreadable) + "\n";
            return diagnose(diagnostics, text, Exit.NO_INPUT);
        } catch (NoSourceSetException misplaced) {
            String text = "commentcheck: " + misplaced.getMessage() + "\n";
            return diagnose(diagnostics, text, Exit.USAGE);
        }
        for (String line : lines) {
            data.write(line + "\n");
        }
        data.flush();
        return lines.isEmpty() ? Exit.SUCCESS : Exit.FINDINGS;
    }

    private static String cause(IOException unreadable) {
        return switch (unreadable) {
            case NoSuchFileException missing -> "no such file: " + missing.getFile();
            case AccessDeniedException denied -> "permission denied: " + denied.getFile();
            case FileSystemException failed when failed.getReason() != null ->
                    failed.getReason() + ": " + failed.getFile();
            default -> String.valueOf(unreadable.getMessage());
        };
    }

    private static List<String> findings(List<String> roots)
            throws IOException, NoSourceSetException {
        List<String> lines = new ArrayList<>();
        for (String argument : roots) {
            Path root = Path.of(argument).toAbsolutePath();
            for (Finding finding : CommentCheck.run(root)) {
                lines.add(finding.render(root));
            }
        }
        return lines;
    }

    private static Exit diagnose(Writer diagnostics, String text, Exit exit) throws IOException {
        diagnostics.write(text);
        diagnostics.flush();
        return exit;
    }

    private static Writer writerOf(PrintStream stream) {
        return new BufferedWriter(new OutputStreamWriter(stream, stream.charset()));
    }
}
