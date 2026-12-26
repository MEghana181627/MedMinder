# MedMinder

MedMinder is an Android medication-management application that helps users organise medicines, create schedules, receive reminders and record dose outcomes.

The application is designed for adults who manage regular medication. It supports medication organisation but does not provide diagnosis, prescribe treatment or recommend dosage changes.

## Main Features

- Biometric authentication before accessing medication information
- Add, edit and delete medicines
- Daily, weekly, monthly and one-time schedules
- Dosage and instruction recording
- Medicine photo capture using the device camera
- OpenFDA medicine-name suggestions
- Search suggestions stop after selecting a medicine
- Offline handling when OpenFDA or the internet is unavailable
- One-hour-before medication reminders
- Exact dose-time reminders where Android exact alarms are permitted
- One-hour-after missed-dose checking
- Taken, Missed and Skipped dose recording
- Missed medication section on the dashboard
- Dismiss missed-dose cards while retaining history
- Deactivate and reactivate medicines
- Automatic reminder cancellation for inactive medicines
- Automatic reminder restoration after device restart
- My History screen with:
  - All
  - Taken
  - Missed
  - Skipped
- Recent activity displayed first
- Local Room database persistence
- Medication sharing through Android share functionality
- Light and dark theme support

## Application Screens

### Authentication Screen

- Displays the MedMinder secure-access screen
- Uses Android BiometricPrompt
- Supports fingerprint, face authentication or device credentials where available
- Requests notification permission on Android 13 and later

### Medication Dashboard

- Displays missed medications
- Displays upcoming active medications
- Shows medicine name, dosage, schedule and next dose
- Provides Taken, Skipped and Missed buttons
- Provides Edit, Share, Deactivate and Delete actions
- Provides Add Medication and My History navigation

### Add/Edit Medication Screen

- Medicine name
- Dosage
- Instructions
- Medicine photo
- Daily, weekly, monthly and one-time schedules
- Weekday selection for weekly schedules
- Day selection for monthly schedules
- Date selection for one-time schedules
- Dose time selection
- OpenFDA medicine suggestions
- Save and Cancel actions

### My History Screen

- Displays medication dose activity
- Displays deactivated medication activity
- Sorts the latest activity first
- Filters by All, Taken, Missed and Skipped
- Provides medication reactivation
- Provides a Back to Dashboard button

## Notification Behaviour

MedMinder schedules three reminder stages:

1. One hour before the scheduled dose
2. At the scheduled dose time
3. One hour after the scheduled dose if no outcome was recorded

## OpenFDA Integration

MedMinder uses the OpenFDA drug-label API to provide medicine-name suggestions.

The process is:

1. The user types at least two characters.
2. Retrofit sends the medicine-name query to OpenFDA.
3. Gson converts the JSON response into Kotlin models.
4. Generic and brand names are extracted.
5. Duplicate results are removed.
6. The user can select a suggestion using the Use button.
7. Searching stops after the suggestion is selected.

If the device is offline, the application remains open and displays a manual-entry message.


## Technologies Used

- Kotlin
- Android SDK
- Jetpack Compose
- Navigation Compose
- Room Database
- Kotlin Flow
- Kotlin Coroutines
- Retrofit
- Gson
- OpenFDA API
- Android BiometricPrompt
- Gradle Kotlin DSL
- Gradle Version Catalog
- Android Studio
- GitHub
- Trello

