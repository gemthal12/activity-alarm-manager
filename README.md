# Activity Alarm Manager

An Android app for managing multiple alarms to control and organize your daily activities.

## Screenshots

| Alarm List | Add Alarm | Empty State |
|:---:|:---:|:---:|
| ![Alarm List](screenshots/alarm_list.png) | ![Add Alarm](screenshots/add_alarm.png) | ![Empty State](screenshots/empty_state.png) |

## Features

- **Create Activity Alarms** - Set alarms with custom activity names (e.g., "Morning Exercise", "Study Time", "Meditation")
- **Time Picker** - Intuitive clock-based time picker for setting alarm times
- **Repeat Scheduling** - Configure alarms to repeat on specific days of the week (weekdays, weekends, or custom)
- **Enable/Disable** - Toggle individual alarms on or off without deleting them
- **Notes** - Add optional notes to each alarm for additional context
- **Notifications** - Get high-priority notifications with sound and vibration when alarms trigger
- **Boot Persistence** - Alarms are automatically rescheduled after device restart
- **Material Design 3** - Modern UI with dynamic color theming and dark mode support

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose with Material 3
- **Database**: Room (SQLite)
- **Alarm Scheduling**: AlarmManager with exact alarms
- **Architecture**: MVVM (ViewModel + StateFlow + Room)
- **Min SDK**: 26 (Android 8.0)
- **Target SDK**: 34 (Android 14)

## Project Structure

```
app/src/main/java/com/activityalarm/
├── data/
│   ├── Alarm.kt              # Room entity
│   ├── AlarmDao.kt            # Data access object
│   ├── AlarmDatabase.kt       # Room database
│   ├── AlarmRepository.kt     # Repository pattern
│   └── AlarmScheduler.kt      # AlarmManager wrapper
├── receiver/
│   ├── AlarmReceiver.kt       # Handles alarm triggers
│   └── BootReceiver.kt        # Re-schedules alarms on boot
├── ui/
│   ├── theme/
│   │   └── Theme.kt           # Material 3 theming
│   ├── AddEditAlarmDialog.kt  # Add/edit alarm dialog
│   └── AlarmListScreen.kt     # Main alarm list screen
├── viewmodel/
│   └── AlarmViewModel.kt      # ViewModel with CRUD ops
├── ActivityAlarmApp.kt        # Application class
└── MainActivity.kt            # Entry point
```

## Building

1. Clone the repository
2. Open in Android Studio or build via command line:
   ```bash
   ./gradlew assembleDebug
   ```
3. Install the APK on your device or emulator

## Permissions

- `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` - For precise alarm scheduling
- `POST_NOTIFICATIONS` - For alarm notifications (Android 13+)
- `RECEIVE_BOOT_COMPLETED` - To reschedule alarms after device restart
- `VIBRATE` - For alarm vibration
- `WAKE_LOCK` - To wake device for alarm delivery

## License

This project is open source and available under the [MIT License](LICENSE).
