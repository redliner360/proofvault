package proofvault.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class AppState implements Serializable {
    private static final long serialVersionUID = 1L;

    private final List<User> users = new ArrayList<>();
    private final List<CaseRecord> cases = new ArrayList<>();
    private final List<EvidenceRecord> evidenceRecords = new ArrayList<>();
    private final List<VerificationLog> verificationLogs = new ArrayList<>();

    public List<User> getUsers() {
        return users;
    }

    public List<CaseRecord> getCases() {
        return cases;
    }

    public List<EvidenceRecord> getEvidenceRecords() {
        return evidenceRecords;
    }

    public List<VerificationLog> getVerificationLogs() {
        return verificationLogs;
    }
}
