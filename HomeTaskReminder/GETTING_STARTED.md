# Home Task Reminder - Getting Started Checklist

## ✅ Prerequisites

- [ ] Android Studio (Flamingo or newer) installed
- [ ] Android SDK 26+ installed
- [ ] Gradle 8.0+ available
- [ ] Kotlin 1.9+ compatible
- [ ] At least 2GB free disk space for build artifacts
- [ ] USB debugged device OR emulator configured

## ✅ Initial Setup

### Step 1: Project Import
- [ ] Open Android Studio
- [ ] Select "Open" and navigate to `HomeTaskReminder` folder
- [ ] Wait for Gradle sync to complete (may take 2-5 minutes)
- [ ] Verify no red errors in project

### Step 2: Verify Build Configuration
- [ ] Check `local.properties` exists (auto-created or copy from `local.properties.example`)
- [ ] Verify Android SDK path is correct
- [ ] Check Gradle version matches requirement (view in `build.gradle`)

### Step 3: Dependencies Check
- [ ] Open `app/build.gradle`
- [ ] Verify all dependencies are listed correctly
- [ ] Room database library is included
- [ ] WorkManager is included
- [ ] Material Components 3 is included

## ✅ Building the App

### Step 4: Build Project
- [ ] Click `Build` → `Make Project` (or use Ctrl+F9)
- [ ] Wait for build to complete
- [ ] Verify no compiler errors
- [ ] Check "Build" tab at bottom for SUCCESS message

### Step 5: Prepare Device/Emulator
- [ ] Either:
  - [ ] Connect physical Android device with debug mode enabled, OR
  - [ ] Open existing emulator, OR
  - [ ] Create new emulator (API 26+ target)
- [ ] Verify device appears in `Run` configuration dropdown

### Step 6: Run Application
- [ ] Click `Run` button or press Shift+F10
- [ ] Select target device/emulator
- [ ] Wait for app to build, install, and launch (2-3 minutes first time)
- [ ] App should open with empty task list

## ✅ Post-Launch Verification

### Step 7: Test Core Features
- [ ] **Add Task**
  - [ ] Tap the green **+** button
  - [ ] Enter test task "Test Task"
  - [ ] Select any date
  - [ ] Click Save
  - [ ] Task appears in main list

- [ ] **Edit Task**
  - [ ] Tap edit icon on task
  - [ ] Modify task details
  - [ ] Click Save
  - [ ] Changes appear on main list

- [ ] **Recurring Task**
  - [ ] Create new task
  - [ ] Check "Make this a recurring task"
  - [ ] Set frequency (e.g., 3)  
  - [ ] Choose unit (e.g., MONTHS)
  - [ ] Save
  - [ ] Verify "Every 3 MONTHS" appears on task

- [ ] **Complete Task**
  - [ ] Click "Complete" button on task
  - [ ] Task text becomes strike-through
  - [ ] Button becomes disabled

- [ ] **Snooze Notification**
  - [ ] Click "Snooze 15min" button
  - [ ] No error occurs

- [ ] **Delete Task**
  - [ ] Click delete icon on task
  - [ ] Task disappears from list

## ✅ Permissions & Notifications

### Step 8: Check Permissions
- [ ] Open Settings on device
- [ ] Find "Home Task Reminder" app
- [ ] Grant permissions:
  - [ ] POST_NOTIFICATIONS
  - [ ] SCHEDULE_EXACT_ALARM
- [ ] Return to app (should work without relaunch)

### Step 9: Test Notifications (Optional)
- [ ] Create task with date = today
- [ ] Wait 15 minutes for WorkManager to trigger TaskCheckWorker
- [ ] Notification should appear in system tray
- [ ] Alt: Manually run TaskCheckWorker via:
  - [ ] Logcat debug commands (for testing)

## ✅ Development Workflow

### Step 10: Code Changes
- [ ] Make code modifications
- [ ] Option A (Fast): Click `Apply Changes` (⚡ icon) for instant hot-reload
- [ ] Option B (Recompile): Click `Run` again for full rebuild
- [ ] Check Logcat for runtime errors

### Step 11: Database Inspection
- [ ] Click View → Tool Windows → App Inspection
- [ ] Select Device Tile
- [ ] Select App: com.example.hometaskreminder
- [ ] Explore Database
- [ ] View "tasks" table
- [ ] Verify data in real-time

### Step 12: Debugging
- [ ] Set breakpoints by clicking line numbers
- [ ] Press Shift+F9 (Debug)
- [ ] Step through code with:
  - [ ] Step Over (F10)
  - [ ] Step Into (F11)
  - [ ] Resume (F8)
- [ ] Inspect variables in Variables pane

## ✅ Testing

### Step 13: Unit Tests
- [ ] Right-click `app/src/test/` → Run Tests
- [ ] Or click green ▶ icon next to test class/method
- [ ] Verify all tests pass (green checkmarks)

### Step 14: Instrumentation Tests
- [ ] Right-click `app/src/androidTest/` → Run Tests
- [ ] Or click green ▶ icon next to test class/method  
- [ ] Select target device/emulator
- [ ] Verify all tests pass

## ✅ Building Release APK (Optional)

### Step 15: Create Signed APK
- [ ] Click Build → Generate Signed Bundle/APK
- [ ] Select APK
- [ ] Create new key store or use existing
- [ ] Choose Release build type
- [ ] Finish
- [ ] APK saved to `app/release/` folder

## ✅ Troubleshooting

### Common Issues

**Gradle Sync Fails**
- [ ] File → Sync Now
- [ ] Delete `.gradle` folder and retry
- [ ] Check Android SDK installation
- [ ] Verify internet connection

**Build Errors**
- [ ] Press Ctrl+F9 (Recompile)
- [ ] Check for red squiggles in editor
- [ ] Verify Kotlin plugin version
- [ ] Check Build menu for details

**App Crashes on Launch**
- [ ] Check Logcat (View → Tool Windows → Logcat)
- [ ] Search for "Exception" in logs
- [ ] Verify all permissions granted
- [ ] Check for NullPointerException

**No Notifications**
- [ ] Check permissions are granted
- [ ] Verify notification channel created
- [ ] Check WorkManager is enabled
- [ ] Wait 15+ minutes or trigger manually

**Database Errors**
- [ ] Check Database Inspector
- [ ] Verify schema matches entities
- [ ] Clear app data and rebuild
- [ ] Check for Room migration issues

## ✅ Next Steps

- [ ] Read [README.md](README.md) for feature overview
- [ ] Read [QUICK_START.md](QUICK_START.md) for user guide
- [ ] Read [ARCHITECTURE.md](ARCHITECTURE.md) for technical details
- [ ] Read [PROJECT_STRUCTURE.md](PROJECT_STRUCTURE.md) for file organization
- [ ] Customize colors in `colors.xml`
- [ ] Modify icons in `drawable/` folder
- [ ] Add your custom enhancements!

## ✅ Performance Tips

- [ ] Use emulator with at least 2GB RAM allocated
- [ ] Disable unnecessary emulator sensors
- [ ] Hot reload for faster iteration (instead of full rebuild)
- [ ] Keep live literal debugging in development
- [ ] Profile initial startup with Profiler tool

## 📱 Device Requirements

**Minimum**
- Android 8.0 (API 26)
- 50MB free space
- 256MB RAM

**Recommended**
- Android 12+ (API 31+)
- 100MB free space
- 2GB+ RAM

## 📚 Documentation Map

| Document | Purpose |
|----------|---------|
| README.md | Overview & feature guide |
| QUICK_START.md | User tutorial |
| ARCHITECTURE.md | Technical design |
| PROJECT_STRUCTURE.md | File organization |
| This File | Setup checklist |

---

## ✨ Success Indicators

Your setup is complete when:
- ✅ App builds without errors
- ✅ App runs on device/emulator
- ✅ Empty task list displays
- ✅ Can create and view tasks
- ✅ Can edit and delete tasks
- ✅ Permissions are granted
- ✅ Unit tests pass
- ✅ No crashes in Logcat

**Congratulations! You're ready to develop!** 🎉

---

**Date**: February 13, 2026  
**Version**: 1.0
