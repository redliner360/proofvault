package proofvault;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import proofvault.model.CaseRecord;
import proofvault.model.EvidenceRecord;
import proofvault.model.User;
import proofvault.model.VerificationLog;
import proofvault.service.ProofVaultService;

public final class SmokeTest {
    private SmokeTest() {
    }

    public static void main(String[] args) throws Exception {
        ProofVaultService service = new ProofVaultService();
        String token = UUID.randomUUID().toString().substring(0, 8);
        String email = "proofvault-" + token + "@example.com";

        User user = service.registerUser("Smoke Test", email, "secret123");
        User loggedIn = service.login(email, "secret123");
        CaseRecord caseRecord = service.createCase(loggedIn, "Test Case " + token, "Cyber Complaint",
                "Automated verification path");

        Path tempEvidence = Files.createTempFile("proofvault-evidence-", ".txt");
        Files.writeString(tempEvidence, "tamper-proof test content " + token, StandardCharsets.UTF_8);

        EvidenceRecord evidenceRecord = service.addEvidence(caseRecord, tempEvidence, "Initial sample file");
        VerificationLog matching = service.verifyEvidence(evidenceRecord, tempEvidence);

        Path tamperedFile = Files.createTempFile("proofvault-tampered-", ".txt");
        Files.writeString(tamperedFile, "tampered content " + token, StandardCharsets.UTF_8);
        VerificationLog mismatch = service.verifyEvidence(evidenceRecord, tamperedFile);

        Path report = service.exportCaseReport(caseRecord);

        if (!matching.isMatch()) {
            throw new IllegalStateException("Expected matching verification to succeed.");
        }
        if (mismatch.isMatch()) {
            throw new IllegalStateException("Expected tampered verification to fail.");
        }
        if (!Files.exists(report)) {
            throw new IllegalStateException("Expected report file to be created.");
        }

        Files.deleteIfExists(tempEvidence);
        Files.deleteIfExists(tamperedFile);

        System.out.println("Smoke test passed.");
        System.out.println("User: " + user.getEmail());
        System.out.println("Report: " + report.toAbsolutePath());
    }
}
