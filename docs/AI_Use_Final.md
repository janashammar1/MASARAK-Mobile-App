# Final Submission AI use

This supplement records Codex assistance during final integration. The existing [Milestone 2 log](../Milestone_2/CSC402_AI_Use_Log_Template%203.pdf) covers earlier work.

| Member | Tool | Assistance | Files affected | Verification |
| --- | --- | --- | --- | --- |
| Jana Al-Shammary, integration | OpenAI Codex | Reviewed final integration against CSC402 F1–F10 and implemented targeted changes to navigation, UI resources, Room access, attachment handling, and notifications. | AndroidApp/app/src, README.md | Inspected the local diff and reviewed the Gradle build, JVM unit tests and Lint. Building the Android test APK does not run its tests. |
| Jana Al-Shammary, integration | OpenAI Codex | Added Routes for Splash and Welcome, routed notification session data access through a ViewModel, moved attendance form state to its Route and academic grade drafts to TrainingViewModel, and extracted additional UI strings. | AppNavGraph.kt, NotificationSessionEffect.kt, NotificationSessionViewModel.kt, MasarakViewModelFactory.kt, the affected onboarding, training, login, profile, home and notification screens, AddAttachmentSheet.kt, and strings.xml | Reviewed the changed paths and ran local Gradle verification. Device verification of Android alert delivery, file opening and rotation is a separate check. |

These entries describe integration work on existing team screens. Section 7 of the Final Submission form records the original ownership of each screen and feature. Each member should review their own disclosure and add any further AI use from M3 onward.
