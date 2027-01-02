$device = (adb devices | Select-String "emulator-\d+\s+device" | Select-Object -First 1).ToString().Split()[0]
$env:ANDROID_SERIAL = $device
adb -s $device reverse tcp:8080 tcp:8080
Push-Location android
.\gradlew.bat installDebug
Pop-Location
adb -s $device reverse tcp:8080 tcp:8080
adb -s $device shell pm grant com.baiju13.attendx android.permission.POST_NOTIFICATIONS
adb -s $device shell monkey -p com.baiju13.attendx -c android.intent.category.LAUNCHER 1
