package proofvault.model;

import java.io.Serializable;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;

public class EvidenceRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String caseId;
    private final String originalFileName;
    private final String storedFileName;
    private final String contentType;
    private final long sizeBytes;
    private final String sha256Hash;
    private final String description;
    private final LocalDateTime uploadedAt;

    public EvidenceRecord(String caseId, String originalFileName, String storedFileName, String contentType,
            long sizeBytes, String sha256Hash, String description) {
        this.id = UUID.randomUUID().toString();
        this.caseId = caseId;
        this.originalFileName = originalFileName;
        this.storedFileName = storedFileName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.sha256Hash = sha256Hash;
        this.description = description;
        this.uploadedAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getCaseId() {
        return caseId;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public String getStoredFileName() {
        return storedFileName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256Hash() {
        return sha256Hash;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public Path resolveStoredPath(Path evidenceDirectory) {
        return evidenceDirectory.resolve(storedFileName);
    }
}
