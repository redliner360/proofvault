package proofvault.service;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import proofvault.model.AppState;

public class StorageService {
    private final Path rootDirectory;
    private final Path stateFile;
    private final Path evidenceDirectory;
    private final Path reportsDirectory;

    public StorageService() {
        this.rootDirectory = Path.of("data");
        this.stateFile = rootDirectory.resolve("proofvault.ser");
        this.evidenceDirectory = rootDirectory.resolve("evidence");
        this.reportsDirectory = rootDirectory.resolve("reports");
        initialize();
    }

    private void initialize() {
        try {
            Files.createDirectories(rootDirectory);
            Files.createDirectories(evidenceDirectory);
            Files.createDirectories(reportsDirectory);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not initialize storage directories.", exception);
        }
    }

    public AppState loadState() {
        if (!Files.exists(stateFile)) {
            return new AppState();
        }

        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(stateFile))) {
            return (AppState) input.readObject();
        } catch (IOException | ClassNotFoundException exception) {
            throw new IllegalStateException("Could not load saved ProofVault state.", exception);
        }
    }

    public void saveState(AppState state) {
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(stateFile))) {
            output.writeObject(state);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not persist ProofVault state.", exception);
        }
    }

    public String importEvidenceFile(Path sourceFile) throws IOException {
        String sanitizedName = sourceFile.getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        String storedFileName = UUID.randomUUID() + "_" + sanitizedName;
        Files.copy(sourceFile, evidenceDirectory.resolve(storedFileName), StandardCopyOption.REPLACE_EXISTING);
        return storedFileName;
    }

    public Path getEvidenceDirectory() {
        return evidenceDirectory;
    }

    public Path getReportsDirectory() {
        return reportsDirectory;
    }
}
