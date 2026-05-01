# ProofVault

ProofVault is a self-contained Java evidence locker built for a final-year BE CSE project. It focuses on file integrity, secure evidence storage, authentication, audit logging, and report generation without requiring Maven or Gradle.

## Features

- User registration and login
- Case creation and case timeline management
- Evidence upload with SHA-256 hash generation
- Evidence verification against the original stored hash
- Verification audit trail
- PDF case report export
- Local persistent storage using serialized Java objects

## Project Structure

- `src/proofvault/Main.java` launches the app
- `src/proofvault/model` contains serializable domain objects
- `src/proofvault/service` contains hashing, storage, persistence, and report generation
- `src/proofvault/ui` contains the Swing desktop interface
- `data/evidence` stores uploaded copies of evidence files
- `data/reports` stores exported PDF reports

## Run

From `C:\Users\ullas\Desktop\proofofvault`:

```bat
run.bat
```

Or build manually:

```bat
build.bat
java -cp out proofvault.Main
```

## Notes

- The app uses only the installed JDK, so it compiles in environments where build tools are unavailable.
- Data persists in `data/proofvault.ser`.
- Evidence files are copied into `data/evidence` so later verification remains stable even if the original file is moved.
