package proofvault.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import proofvault.model.AppState;
import proofvault.model.CaseRecord;
import proofvault.model.EvidenceRecord;
import proofvault.model.User;
import proofvault.model.VerificationLog;

public class ProofVaultService {
    private static final DateTimeFormatter REPORT_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final StorageService storageService;
    private final HashingService hashingService;
    private final PdfReportService pdfReportService;
    private final AppState state;

    public ProofVaultService() {
        this.storageService = new StorageService();
        this.hashingService = new HashingService();
        this.pdfReportService = new PdfReportService();
        this.state = storageService.loadState();
    }

    public User registerUser(String name, String email, String password) {
        validateRegistration(name, email, password);

        if (findUserByEmail(email).isPresent()) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        String salt = hashingService.generateSalt();
        String passwordHash = hashingService.hashPassword(password, salt);
        User user = new User(name.trim(), email.trim(), passwordHash, salt);
        state.getUsers().add(user);
        persist();
        return user;
    }

    public User login(String email, String password) {
        User user = findUserByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));
        String candidateHash = hashingService.hashPassword(password, user.getSalt());
        if (!candidateHash.equals(user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }
        return user;
    }

    public CaseRecord createCase(User user, String title, String type, String description) {
        if (user == null) {
            throw new IllegalArgumentException("User session is missing.");
        }
        if (isBlank(title) || isBlank(type)) {
            throw new IllegalArgumentException("Case title and case type are required.");
        }

        CaseRecord caseRecord = new CaseRecord(user.getId(), title.trim(), type.trim(), safe(description));
        state.getCases().add(caseRecord);
        persist();
        return caseRecord;
    }

    public List<CaseRecord> getCasesForUser(User user) {
        return state.getCases().stream()
                .filter(caseRecord -> caseRecord.getUserId().equals(user.getId()))
                .sorted(Comparator.comparing(CaseRecord::getCreatedAt).reversed())
                .toList();
    }

    public EvidenceRecord addEvidence(CaseRecord caseRecord, Path sourceFile, String description) {
        if (caseRecord == null) {
            throw new IllegalArgumentException("Select a case before adding evidence.");
        }
        if (sourceFile == null || !Files.exists(sourceFile)) {
            throw new IllegalArgumentException("Choose a valid file to upload.");
        }

        try {
            String hash = hashingService.hashFile(sourceFile);
            String storedFileName = storageService.importEvidenceFile(sourceFile);
            String contentType = Optional.ofNullable(Files.probeContentType(sourceFile)).orElse("application/octet-stream");
            long size = Files.size(sourceFile);

            EvidenceRecord evidenceRecord = new EvidenceRecord(
                    caseRecord.getId(),
                    sourceFile.getFileName().toString(),
                    storedFileName,
                    contentType,
                    size,
                    hash,
                    safe(description));

            state.getEvidenceRecords().add(evidenceRecord);
            persist();
            return evidenceRecord;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not import the selected evidence file.", exception);
        }
    }

    public VerificationLog verifyEvidence(EvidenceRecord evidenceRecord, Path fileToCompare) {
        if (evidenceRecord == null) {
            throw new IllegalArgumentException("Select an evidence record before verification.");
        }
        if (fileToCompare == null || !Files.exists(fileToCompare)) {
            throw new IllegalArgumentException("Choose a valid file to compare.");
        }

        try {
            String attemptedHash = hashingService.hashFile(fileToCompare);
            boolean match = attemptedHash.equals(evidenceRecord.getSha256Hash());
            VerificationLog log = new VerificationLog(
                    evidenceRecord.getId(),
                    fileToCompare.getFileName().toString(),
                    attemptedHash,
                    match);
            state.getVerificationLogs().add(log);
            persist();
            return log;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not verify the selected file.", exception);
        }
    }

    public List<EvidenceRecord> getEvidenceForCase(CaseRecord caseRecord) {
        if (caseRecord == null) {
            return List.of();
        }

        return state.getEvidenceRecords().stream()
                .filter(evidence -> evidence.getCaseId().equals(caseRecord.getId()))
                .sorted(Comparator.comparing(EvidenceRecord::getUploadedAt).reversed())
                .toList();
    }

    public List<VerificationLog> getVerificationLogsForEvidence(EvidenceRecord evidenceRecord) {
        if (evidenceRecord == null) {
            return List.of();
        }

        return state.getVerificationLogs().stream()
                .filter(log -> log.getEvidenceId().equals(evidenceRecord.getId()))
                .sorted(Comparator.comparing(VerificationLog::getVerifiedAt).reversed())
                .toList();
    }

    public Path exportCaseReport(CaseRecord caseRecord) {
        if (caseRecord == null) {
            throw new IllegalArgumentException("Select a case before exporting a report.");
        }

        List<EvidenceRecord> evidence = getEvidenceForCase(caseRecord);
        List<VerificationLog> logs = evidence.stream()
                .flatMap(item -> getVerificationLogsForEvidence(item).stream())
                .sorted(Comparator.comparing(VerificationLog::getVerifiedAt))
                .toList();

        String reportName = caseRecord.getTitle()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (reportName.isBlank()) {
            reportName = "case-report";
        }
        Path reportPath = storageService.getReportsDirectory().resolve(reportName + ".pdf");

        try {
            pdfReportService.writeReport(reportPath, buildReportLines(caseRecord, evidence, logs));
            return reportPath;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not export the case report.", exception);
        }
    }

    public Path getStoredEvidencePath(EvidenceRecord evidenceRecord) {
        return evidenceRecord.resolveStoredPath(storageService.getEvidenceDirectory());
    }

    private List<String> buildReportLines(CaseRecord caseRecord, List<EvidenceRecord> evidence, List<VerificationLog> logs) {
        String header = "ProofVault Evidence Report";
        String divider = "------------------------------------------------------------";
        List<String> lines = new java.util.ArrayList<>();
        lines.add(header);
        lines.add(divider);
        lines.add("Case Title: " + caseRecord.getTitle());
        lines.add("Case Type: " + caseRecord.getType());
        lines.add("Created At: " + REPORT_DATE.format(caseRecord.getCreatedAt()));
        lines.add("Description: " + safe(caseRecord.getDescription()));
        lines.add("");
        lines.add("Evidence Timeline");
        lines.add(divider);
        if (evidence.isEmpty()) {
            lines.add("No evidence uploaded.");
        } else {
            for (EvidenceRecord item : evidence) {
                lines.add("File: " + item.getOriginalFileName());
                lines.add("Uploaded: " + REPORT_DATE.format(item.getUploadedAt()));
                lines.add("Size: " + item.getSizeBytes() + " bytes");
                lines.add("Content Type: " + item.getContentType());
                lines.add("SHA-256: " + item.getSha256Hash());
                lines.add("Description: " + safe(item.getDescription()));
                lines.add("");
            }
        }

        lines.add("Verification Audit");
        lines.add(divider);
        if (logs.isEmpty()) {
            lines.add("No verification attempts logged.");
        } else {
            for (VerificationLog log : logs) {
                lines.add("Checked File: " + log.getAttemptedFileName());
                lines.add("Verified At: " + REPORT_DATE.format(log.getVerifiedAt()));
                lines.add("Result: " + (log.isMatch() ? "MATCH" : "MISMATCH"));
                lines.add("Observed Hash: " + log.getAttemptedHash());
                lines.add("");
            }
        }
        return lines;
    }

    private Optional<User> findUserByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return state.getUsers().stream()
                .filter(user -> user.getEmail().equalsIgnoreCase(email.trim()))
                .findFirst();
    }

    private void validateRegistration(String name, String email, String password) {
        if (isBlank(name) || isBlank(email) || isBlank(password)) {
            throw new IllegalArgumentException("Name, email, and password are required.");
        }
        if (!email.contains("@") || !email.contains(".")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        if (password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private void persist() {
        storageService.saveState(state);
    }
}
