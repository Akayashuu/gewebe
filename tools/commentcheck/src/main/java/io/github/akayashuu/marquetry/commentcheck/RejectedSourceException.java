package io.github.akayashuu.marquetry.commentcheck;

import java.util.List;

final class RejectedSourceException extends Exception {
    private final List<Finding> findings;

    RejectedSourceException(List<Finding> findings) {
        super(findings.getFirst().message());
        this.findings = List.copyOf(findings);
    }

    RejectedSourceException(Finding finding, Throwable cause) {
        super(finding.message(), cause);
        this.findings = List.of(finding);
    }

    List<Finding> findings() {
        return findings;
    }
}
