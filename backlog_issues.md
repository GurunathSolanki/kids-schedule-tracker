# Backlog Issues

The following issues are open in the backlog:

## 1. Google Drive Backup & Restore Integration ☁️ (Unresolved)
* **Problem**: Currently, the Settings screen displays buttons to trigger backup to Google Drive and restore from Google Drive, but these operations are simulated. We need to integrate Google Sign-In and Google Drive API to fully support cloud backup/restore.
* **Proposed Implementations**:
  * Integrate Google Sign-In / Credential Manager.
  * Use the Google Drive API with `drive.appdata` scope to securely upload and download backup files.
  * Implement sync conflict resolution and automatic periodic syncs in the background.


