# مسارك | MASARAK

MASARAK is an Android app for documenting cooperative training and coordinating student, field supervisor, and academic supervisor workflows for CSC402.

## Open and build

Open the repository's `AndroidApp` directory in Android Studio. Install Android SDK Platform 37 in SDK Manager, select the Gradle JDK configured for Android Studio, and sync the project. Select the `app` configuration and a device running Android 8.0 (API 26) or later. Run the app using Android Studio.

| Setting | Value in the project |
| --- | --- |
| Gradle Wrapper | 9.5.0 |
| Gradle daemon toolchain | Java 25 |
| Android Gradle Plugin | 9.3.3 |
| Kotlin Compose plugin | 2.2.10 |
| Compile and target SDK | 37 |
| Minimum SDK | 26 |
| Java source and target compatibility | 11 |
| Compose BOM | 2026.02.01 |
| Navigation Compose | 2.10.2 |
| Room | 2.8.5 |
| KSP | 2.3.10 |

From `AndroidApp` on Windows, run `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`. For instrumentation tests, connect a separate emulator with disposable data and run `.\gradlew.bat :app:connectedDebugAndroidTest` there. Keep the presentation emulator disconnected during that command so the test runner cannot modify its installation.

## Demo accounts and data

The application creates missing demo accounts with password `password123`. Existing accounts keep their existing passwords and data.

| Role | Email |
| --- | --- |
| Student with training record | `student@iau.edu.sa` |
| Student with training record | `student2@iau.edu.sa` |
| Student without training record | `student3@iau.edu.sa` |
| Field supervisor | `supervisor.field@iau.edu.sa` |
| Field supervisor | `supervisor.field2@iau.edu.sa` |
| Academic supervisor | `supervisor.academic@iau.edu.sa` |

The application uses a default training target of **240 hours** for each new training record. This target is stored in minutes (240 × 60) to support accurate duration calculations and progress tracking.

If the first student's first training record does not contain any tasks, the application seeds it with a demo task titled **"Build the login API."**

The values displayed in the existing demo installation, including **18/100 hours**, **Week 3**, and the accepted supervisor links, are specific to that installation and should not be considered default values for all users.

To prepare samples on one device, send linking requests from the supervisor accounts and accept them from the student's Profile. Submit tasks and a weekly attendance record from the student account, using a non-personal sample PDF for the report. From the field account, review tasks and confirm attendance. From the academic account, review task relevance and grade an eligible week. Exchange messages, then reopen the app to verify that the local samples remain available.

## Features and limits

- Role-based login, supervisor linking, task submissions and resubmissions, task reviews, attendance and confirmed hours, weekly reports and evaluations, and local chat are implemented.
- The notification inbox is stored locally. Android alerts depend on the signed-in session, system permission, and channel status. The app establishes a baseline on the first sign-in for each account on a device. Subsequent sign-ins can post newer unread events for that account if Android allows it. There is no server or background push mechanism for delivery when the app is fully stopped.
- Room stores data in the current installation. An APK or source archive does not carry the local database, and accounts do not synchronize across devices.
- Attachments refer to local document-provider files. Opening a file requires the source document, a valid read grant, and a compatible reader. Moving or deleting the source can make the attachment unavailable.
- Public account registration, training export, and a final evaluation are outside the implemented scope.

## Final Submission evidence

- Single Activity and Navigation Compose: `AndroidManifest.xml`, `MainActivity.kt`, and `AppNavGraph.kt`.
- Route, Screen, and ViewModel examples: student home, notifications, task details, and academic weekly evaluation under `ui/screens` and `ui/viewmodel`.
- Room and role checks: `data/MasarakDatabase.kt`, `data/entity`, `data/dao`, and `data/repository`. The 14 entity types correspond to the entities listed in `docs/database/Team01_MASARAK_M3A_Database.pdf`.
- Device verification: use a disposable emulator to verify PDF access after reopening the app, notification delivery and navigation, role changes, and persisted records. Record actual results and the device in the Final Submission form.
- Release verification: merge the reviewed code into main through pull requests and verify it there. Export and test the ZIP from the same commit as `v1.0-final`. Include the Gradle wrapper and this README, and exclude build output, local SDK configuration, and secrets.
- AI disclosure: see [Final Submission AI use](docs/AI_Use_Final.md) for the recorded Codex assistance. Each team member should reconcile their own entries with Section 8 and the existing milestone log.
