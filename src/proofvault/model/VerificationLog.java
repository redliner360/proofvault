package proofvault.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

public class VerificationLog implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String evidenceId;
    private final String attemptedFileName;
    private final String attemptedHash;
    private final boolean match;
    private final LocalDateTime verifiedAt;

    public VerificationLog(String evidenceId, String attemptedFileName, String attemptedHash, boolean match) {
        this.id = UUID.randomUUID().toString();
        this.evidenceId = evidenceId;
        this.attemptedFileName = attemptedFileName;
        this.attemptedHash = attemptedHash;
        this.match = match;
        this.verifiedAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getEvidenceId() {
        return evidenceId;
    }

    public String getAttemptedFileName() {
        return attemptedFileName;
    }

    public String getAttemptedHash() {
        return attemptedHash;
    }

    public boolean isMatch() {
        return match;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }
}
