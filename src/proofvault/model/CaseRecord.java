package proofvault.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

public class CaseRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String userId;
    private final String title;
    private final String type;
    private final String description;
    private final LocalDateTime createdAt;

    public CaseRecord(String userId, String title, String type, String description) {
        this.id = UUID.randomUUID().toString();
        this.userId = userId;
        this.title = title;
        this.type = type;
        this.description = description;
        this.createdAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public String getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return title + " [" + type + "]";
    }
}
