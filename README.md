# Ramadan Rise: Sehri & Iftar

*Rise for Sehri. Rise in Iman.*

Ramadan Rise is a motivational Ramadan companion for Pakistan, in English and Urdu. It wakes you for
Sehri, counts down to Iftar, and keeps you going all month with a Daily Spark, small daily
challenges, a forgiving streak, badges and share cards. It works offline. There is no account and
no server, and everything you log stays on the phone.

- Android 8.0 or newer (minSdk 26, targetSdk 36)
- Package name `com.ramadanrise.app`. The test build is `com.ramadanrise.app.debug`, named
  "Ramadan Rise (test)", so it installs next to the store version.
- Kotlin and Jetpack Compose (Material 3). Times come from the Adhan library. Ads use Google
  AdMob with Google's consent form (UMP).

---

## Features

| Area | What it does |
|---|---|
| **Today** | A live countdown that changes through the year: days to Ramadan with a preparation checklist, then Sehri ends / Iftar in, then night mode. On odd nights 21–29 it shows a Laylatul Qadr reminder. Chand Raat and Eid week have their own modes, and Eid week points to the six fasts of Shawwal. A **Daily Spark** (a Quran verse or hadith with its reference) and a **mini challenge** each day. |
| **Daily check-in** | Fasted, excused or missed, plus deeds: 5 prayers, Quran, Taraweeh, dhikr goal, charity and the mini challenge. |
| **Streak and badges** | Excused days (illness, travel, periods) count toward the streak and never break it. 13 badges, confetti and progress share cards. |
| **Alarms** | A Sehri wake alarm that rings like an alarm clock until you stop it (with snooze), a last call 10 minutes before Sehri ends, a 20-minute Iftar countdown, Iftar time, optional prayer reminders, a midday Spark, an evening check-in, a Ramadan countdown and moon-sighting prompts. An **Alarm check** page has a 1-minute test alarm, step-by-step battery settings for Vivo, Oppo/Realme, Xiaomi, Infinix/Tecno, Samsung and more, and an optional backup alarm in the phone's own Clock app. |
| **Timetable** | The whole month with today highlighted. Share it as an image. |
| **Tools** | Tasbeeh, duas (Sehri, Iftar, each Ashra, Laylatul Qadr), Qibla compass, Zakat calculator, and a Fitrana & Fidya calculator. |
| **Widget** | A home-screen countdown to Sehri or Iftar. |
| **Settings** | 115 cities (86 in Pakistan and 29 abroad), or "Use my location", which picks the nearest city on the phone. Hanafi or Jafaria, the calculation method, moon shift (a day earlier or later), month length (29/30), 12 or 24 hour clock, and English or Urdu (full right-to-left). |

**How times are calculated:** Karachi method. Sehri ends 1 minute before Fajr and Iftar is 1 minute
after sunset, which matches the 2026 Hanafi tables published in Pakistan. Jafaria adds about 10
minutes at each end. Pakistan's Ramadan is assumed to start one day after Saudi Arabia's (Umm al-Qura)
and to last 30 days until the Eid moon is reported. Users can shift the start by a day, or set 29 days,
in Settings.

**Ads (kept light on purpose):** banners only on the Timetable and Tools tabs. A full-screen ad shows
only when you leave the Zakat, Fitrana or Qibla page, at most 3 a day, at least 4 minutes apart, and
never on the day the app was installed. There are no ads on the Today screen, on alarms or during
onboarding.

---

## What has been checked, and what has not

**Checked on the build machine (not on a phone):**
- The release app bundle (AAB), release APK and test APK all build. Android lint reports no issues.
- 68 automated tests pass. They cover the prayer-time engine against published 2026 Pakistani
  timetables, Ramadan dates, the alarm planner, streaks, badges, calculators and content.
- 32 screen images were rendered (English and Urdu, including the widget and share cards) and
  checked by eye. The store screenshots are made from them.

**NOT tested yet. These need your phone:**
- Alarms ringing with the screen locked, after the app is swiped away, and after a restart.
  Vivo's battery manager is the biggest risk.
- What notifications look and sound like on Vivo.
- The widget on the Vivo launcher.
- Real ads and the consent form. Only Google's test ads were used.
- "Use my location" (GPS) and the Qibla compass on a real sensor.
- Speed on a 4 GB phone.

Use the checklist below before you send the app to testers.

---

## 1. Install the test app on your phone (no PC tools needed)

1. Copy `RamadanRise-test.apk` to the phone, by USB cable or Google Drive.
2. Open it from the **Files** app. Android asks you to allow "Install unknown apps" for Files. Allow it
   and tap **Install**.
3. If Play Protect warns that the app is unknown, choose **Install anyway**. This is your own test
   build.

The test app shows **Google test ads** only, so you cannot click a live ad by accident.

If you later run the app from Android Studio on your laptop, uninstall this test app first. Your
laptop signs it with a different debug key, so Android won't install over it.

## 2. Phone test checklist (Vivo Y24)

Do these in order and note anything odd, with a screenshot.

1. **Onboarding:** choose the language, your city (also try *Use my location*), Hanafi or Jafaria,
   goals and reminders. Allow notifications. Allow **Alarms & reminders** when asked.
2. On the reminders step, tap **Open auto-start settings** and allow Ramadan Rise. Then open
   *Settings › Battery › Background power consumption* and allow Ramadan Rise. Menu names differ a
   little between Vivo versions.
3. Tap the **⚙️ gear** at the top of the Today screen › **Reminders › Alarm check › Ring a test alarm
   in 1 minute**. Lock the phone straight away. It should ring with sound and vibration until you press Stop. Try Snooze too.
4. Swipe Ramadan Rise away from *Recents* and repeat the test alarm.
5. **Overnight test (the most important one):** in *⚙️ › Reminders*, turn on
   **Sehri/Iftar alerts outside Ramadan** and the Sehri wake alarm. Leave the phone locked overnight.
   The Sehri alarm should ring at the right time before Fajr, and the Iftar alert at sunset.
   Compare the times with a local timetable for your city.
6. **Restart** the phone, do not open the app, and check that the next alarm still rings that night.
7. Add the **widget** (long-press the home screen › Widgets › Ramadan Rise). Check the countdown and
   that the text is not cut off.
8. Check the Urdu version (*⚙️ › Language*): the times, timetable and Journey screens.
9. Try the **Qibla** page (hold the phone flat) and every calculator.
10. Share a card from the Journey tab to WhatsApp and check the image and link.

When you are done, turn off "alerts outside Ramadan" if you don't want them, or uninstall the test
app. Its data never mixes with the store version.

---

## 3. Open and build on Windows

1. Install **Android Studio** (free): <https://developer.android.com/studio>
2. Unzip `RamadanRise-source.zip` to a short path, such as `C:\dev\ramadan-rise`.
3. Android Studio › **File › Open** › choose the `ramadan-rise` folder (the one with
   `settings.gradle.kts`) › **Trust project**. The first sync downloads Gradle, the Android SDK 36
   and libraries (about 1–2 GB). If it asks for missing SDK parts, click Install.
4. If Android Studio offers to **upgrade the Android Gradle Plugin, say no**. The project is pinned
   to versions that were built and tested together.
5. Run on your phone: turn on USB debugging on the Vivo (*Settings › About phone › tap Software
   version 7 times*, then *Settings › System › Developer options › USB debugging*), plug it in,
   allow the prompt on the phone, choose it in Android Studio and press **Run ▶**.

Command line (PowerShell, in the project folder, after the first sync in Android Studio):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug        # test APK  -> app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat testDebugUnitTest    # all tests -> app\build\reports\tests\testDebugUnitTest\index.html
```

The screenshot tests need about 3 GB of memory and download a test copy of Android the first time.

---

## 4. Ads: putting in your AdMob IDs

Keep the test IDs until you have created the app in AdMob. Then:

1. In AdMob: **Apps › Add app › Android**. Before the app is on Play, answer "No" to "Is the app
   listed?". Create one **Banner** and one **Interstitial** ad unit.
2. Put your IDs in your *user-level* Gradle file (create it if it does not exist), not in the
   project: `C:\Users\<you>\.gradle\gradle.properties`

   ```properties
   ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
   ADMOB_BANNER_ID=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
   ADMOB_INTERSTITIAL_ID=ca-app-pub-XXXXXXXXXXXXXXXX/WWWWWWWWWW
   ```

3. Release builds pick them up automatically. Test builds keep using Google's test ads.
4. Before you install the Play version on your own phone, add the phone as a **test device** in
   AdMob (*Settings › Test devices*).
5. **Never click your own live ads, and never ask testers, friends or family to click.** Invalid
   clicks are the fastest way to lose an AdMob account.
6. After the app is live, link it to its Play listing in AdMob and publish `app-ads.txt`. See
   `docs/LAUNCH-PLAN.md`.

---

## 5. Release: package name, upload key and signed bundle

**Package name (decide before the first upload; it can never change after that):** the project uses
`com.ramadanrise.app`. If Play Console says it is already taken, change only `applicationId` in
`app/build.gradle.kts`, for example to `com.yourname.ramadanrise`. Leave `namespace` as it is.
The Rate button and the share links follow the new ID automatically.

**Create your upload key (once):**
1. Android Studio › **Build › Generate Signed App Bundle or APK › Android App Bundle › Next**.
2. Click **Create new…**. Save the key **outside the project**, for example
   `C:\keys\ramadan-rise-upload.jks`. Use a strong password, alias `upload` and validity 25 years.
3. Choose the `release` variant and click **Create**. The signed bundle is written to
   `app\release\app-release.aab`.
4. **Back up the `.jks` file and both passwords in two safe places**, for example a USB drive and a
   password manager. Play App Signing keeps the real app-signing key at Google. If you lose the
   upload key, Google support can reset it, but that takes time.

**Or sign from the command line:** create `keystore.properties` in the project root. Never share it
or upload it; it is already in `.gitignore`.

```properties
storeFile=C:/keys/ramadan-rise-upload.jks
storePassword=your-store-password
keyAlias=upload
keyPassword=your-key-password
```

```powershell
.\gradlew.bat bundleRelease   # -> app\build\outputs\bundle\release\app-release.aab
```

**For every update:** raise `versionCode` by 1 and change `versionName` in `app/build.gradle.kts`.

---

## 6. Things to update every year

| What | Where | When |
|---|---|---|
| Fitrana / Fidya rates (2026: wheat Rs 300, barley 1,100, dates 1,600, raisins 3,800, munaqqa 5,400 per person) | `core/Calculators.kt` › `Fitrana.rates` and `RATES_YEAR` | When the Council of Islamic Ideology announces new rates, usually just before Ramadan |
| Official Zakat nisab (2026: Rs 503,529) | `core/Calculators.kt` › `OFFICIAL_NISAB_2026_PKR` (rename the year) and the text in `ui/ToolsScreens.kt` | When the government announces it before Ramadan |
| Ramadan dates | `core/RamadanCalendar.kt` (table runs to 1457 AH / 2035) | Only if Pakistan's start differs; users can also shift a day in Settings |
| Target Android version | `compileSdk` / `targetSdk` in `app/build.gradle.kts` | Google Play raises the requirement every year, around 31 August |
| Daily Sparks, challenges and duas | `core/Content.kt` | Any time |

All paths are under `app/src/main/java/com/ramadanrise/app/`.

---

## 7. Regenerating screenshots and store images

The images in `store/` are already finished. You only need this after you change screens.

1. `.\gradlew.bat testDebugUnitTest` renders the app screens to `app\build\screenshots\` and the
   512 px icon to `app\build\store\`.
2. `python tools\make_store_assets.py` (needs Python 3 and `pip install pillow`) builds
   `store\feature-graphic-1024x500.png`, `store\screenshots\en\01–08.png` and
   `store\screenshots\ur\01–04.png`. On Windows it falls back to Segoe UI and Arial. Urdu letters
   only join correctly if your Pillow has Raqm text layout, so check the Urdu images.

---

## Project map

```
app/src/main/java/com/ramadanrise/app/
  core/      pure Kotlin, unit tested: prayer times, Ramadan calendar, phases, alarm planner,
             tracker and streaks, badges, calculators, cities, content (English + Urdu)
  data/      Repo: settings and logs in SharedPreferences, as plain StateFlows
  alarm/     Scheduler (AlarmManager), receivers, notifications, Vivo/Oppo/Xiaomi battery helpers
  ads/       AdMob banner and interstitial with frequency limits, UMP consent
  ui/        Compose screens: Onboarding, Today, Timetable, Journey, Tools, Settings
  widget/    home-screen widget
  share/     share-card images
app/src/test/  core tests, screenshot tests (Robolectric), store icon export
docs/        store listing, Play Console answers, privacy policy, launch plan
store/       ready-to-upload Play graphics
tools/       make_store_assets.py
```
