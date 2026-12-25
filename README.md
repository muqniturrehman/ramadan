# Ramadan Rise: Sehri & Iftar

*Rise for Sehri. Rise in Iman.*

Ramadan Rise is a motivational Ramadan and daily-prayer companion for Pakistan, in English and Urdu.
It wakes you for Sehri, counts down to Iftar, asks "Did you pray?" after each prayer (answer Yes or
Not yet right from the notification), teaches duas with their virtue and source, and keeps you going
with streaks, tiered badges, certificates and Instagram-style story images. It works offline. There
is no sign-up, and everything you log stays on the phone, unless you choose to join a private group
(optional, see section 4c).

- Android 8.0 or newer (minSdk 26, targetSdk 36)
- Package name `com.ramadanrise.app`. The test build is `com.ramadanrise.app.debug`, named
  "Ramadan Rise (test)", so it installs next to the store version.
- Kotlin and Jetpack Compose (Material 3). Times come from the Adhan library. Ads use Google
  AdMob with Google's consent form (UMP).
- Design ("Noor", light): every fast, prayer and good deed lights a lantern, and the sky on Today
  follows the real time of day. Clear first: what you can tap always looks tappable.
  - **A living sky.** Today's countdown sits on a sky that changes from Sehri night to dawn, day,
    sunset and evening, with stars and the real moon phase at night, the sun moving along its arc
    while you fast, and a mosque skyline. In the Mushaf and Kashi looks the sky shows through a
    framed window.
  - **Lanterns.** Today's five prayers are lanterns that light up when marked (with a small check for
    jamaat). Journey hangs the 30 days of Ramadan on three strings of lanterns: lit for a fast, silver
    when excused, pulsing for today. Tap a lantern to mark or change it.
  - **One main button per tab**, gold and raised, docked above the tab bar: "Mark Asr" when a prayer
    is due, otherwise "Share today" (Today), "Share today's prayers" (Prayers) or "Share my progress"
    (Journey). Smaller actions are rounded pills; links are text in the tap colour with a chevron (›).
  - Questions with a few answers (today's fast, a prayer, the moon) open a sheet of large tiles, two
    to a row.
  - **Big moments.** A kept fast, all five prayers in a day and a new badge each get a full-screen
    moment with a lantern or medal, sparks, the streak and a share link; an excused or missed day
    gets a gentle one. In the hour after Iftar, opening the app shows a sunset screen with the dua for
    breaking the fast and one button, "I kept my fast". A soft chime and a light vibration go with
    them (switch off in More › Notifications and alarms › In the app). The chime stays quiet when the
    phone is on silent or vibrate, and the animations stop when the phone's "Remove animations"
    setting is on.
- Three looks, chosen at onboarding or in More › Look:
  - **Sandstone** (default, dark): warm lamplight brown under a night-blue sky. Readex Pro.
  - **Mushaf**, after an illuminated Quran page: cream paper, lapis and gold; the sky in a gold-ruled
    frame with star corners. Markazi Text headings.
  - **Kashi**, after Lahore's blue tile work (kashi-kari): white glaze, cobalt and turquoise; the sky
    in a frame of checker tiles. Reem Kufi headings.

  Arabic always uses Amiri and Urdu the Nastaliq font Gulzar. Share images, stories, certificates and
  the widget follow the chosen look's colours (in their own, earlier style); the app icon stays
  Sandstone.

---

## Features

Four tabs: **Today · Prayers · Journey · More**. Everything else is one tap away inside them.

| Area | What it does |
|---|---|
| **Today** | The living sky with the Sehri/Iftar countdown (outside Ramadan, the next prayer's), today's fast with **Mark fast** (I fasted / Excused / I missed it), and today's five prayers as lanterns (tap one to mark it). Below them, **today's ayah, hadith or reminder** and the **dua of the day** in tabs, with Share. On odd nights 21–29 a Laylatul Qadr card with its dua. Chand Raat, Eid and "Ramadan is coming" (with a Get ready page) each have a short card. In the hour after Iftar, the Iftar screen asks whether you kept your fast. |
| **Prayers** | A dusk header with a ring of today's prayers and the one that is due. Today's five prayers with their times and status; tap one to mark it (Prayed, In jamaat, Late, Missed, Excused), and the main button marks the one that is due. **This week** as dots, with perfect days, best streak and Fajr on time, and **Earlier days** (any past day). Tiles for the **Qibla**, **Tasbeeh**, the 30-day **timetable** and **Qaza prayers** (logged misses plus your own estimate, "I made one up"). |
| **Journey** | The 30 days as lanterns on three strings under a night sky (tap a day to mark or change it), then **days of light** (fasts plus excused days) and the streak. Today's good deeds as tiles that turn green (Quran, Taraweeh, charity, dhikr, morning and evening adhkar, and the daily challenge). Four badges with "See all 15", your groups, the Ramadan certificate's progress, then Edit a day, Ramadan goals and fasts to make up. Main button: **Share my progress**. |
| **Duas** (in More) | 39 duas in categories (Ramadan, after salah, morning and evening, Quran duas, daily life, forgiveness, Friday). Each has the Arabic, transliteration, English and Urdu meaning, its **virtue (fazilat)** with a reference (Quran, Bukhari, Muslim, Tirmidhi, Abu Dawud…), when to read it, a tap counter for dhikr, favourites, and "I recited it". Weak or disputed reports are marked as such. |
| **Tasbeeh** (in Prayers and More) | A misbaha of 33 beads under a night sky, the same in every look. Tap anywhere in the lower half, or press either volume key, to count; each count lights a bead with a click you can feel, every 33 the ring flares with a heavier buzz, and the screen stays on. **Guided sets** move on by themselves: Tasbih Fatimah (33 · 33 · 34, Muslim 596 · Bukhari 5362) and After prayer (33 · 33 · 33 + the tahlil, Muslim 597). **100 a day**: SubhanAllahi wa bihamdihi, the tahlil and istighfar. **Any time** phrases count to your own goal (33, 99, 100, 1000 or no limit). Every phrase shows its Arabic, transliteration, meaning, virtue and source. Undo goes back one, a reset can be undone, the count is saved after every tap and adds to today's dhikr. No ads on this page. |
| **Badges and certificates** (in Journey) | 15 badges, each with **Bronze, Silver, Gold and Diamond** tiers (60 in all), and 5 **certificates** (Ramadan completed, Khatm al-Quran, Taraweeh every night, Laylatul Qadr seeker, 40 days of salah) with your name. |
| **Groups** (optional) | Private groups for family and friends, joined only with a 6-letter invite code (up to 50 people). A board ranks members by points for this Ramadan or this week, with their prayer streak and fasts kept. **Excused fasts and prayers score the same as kept ones**, so a board never shows anyone's private reasons. Community rules to agree to first, a name filter, hide and report for any member, owners can remove members (who then can't rejoin), leave or delete a group, and "Delete my group data". Needs a free Firebase project (section 4c); without one the store build hides Groups and the test build shows a made-up demo group. |
| **Notifications** | "Did you pray Dhuhr?" with **✓ Yes / 🕌 In jamaat / ⏰ Not yet**. Not yet reminds you again (up to twice, never after the prayer's time ends); Yes logs it and suggests the tasbih. Dua of the day, Quran, Taraweeh, last ten nights, Jumu'ah (al-Kahf and durood), and optional adhkar and before-sleep reminders, each with buttons. A **daily limit** (10, 15 or 20, or no limit; 15 by default) keeps it calm: Sehri, Iftar and moon questions always come, and anything you've already done is skipped. The Notifications page shows today's schedule. |
| **Sharing** | 9:16 story images (today's prayers, streak, badge, dua, Ramadan journey) and A4 certificates. Share straight to Instagram or WhatsApp, save to the gallery (no storage permission), or use any app. |
| **Alarms** | A Sehri wake alarm that rings like an alarm clock until you stop it (with snooze), a last call 10 minutes before Sehri ends, a 20-minute Iftar countdown, Iftar time, a Ramadan countdown and moon-sighting prompts. An **Alarm check** page has a 1-minute test alarm, step-by-step battery settings for Vivo, Oppo/Realme, Xiaomi, Infinix/Tecno, Samsung and more, and an optional backup alarm in the phone's own Clock app. |
| **More** | Tiles for Duas, Tasbeeh, Qibla, Timetable, the Zakat calculator, the Fitrana and fidya calculator, Groups and Certificates, then settings (location and timings, Ramadan dates, language, look, notifications and alarms, privacy), and share or rate the app. |
| **Widget** | A home-screen countdown to Sehri or Iftar. |
| **Looks** | Sandstone, Mushaf and Kashi (see Design above), with a small preview of each in More › Look and in onboarding. |
| **Settings** (in More) | 115 cities (86 in Pakistan and 29 abroad), or "Use my location", which picks the nearest city on the phone. Hanafi or Jafaria, the calculation method, moon shift (a day earlier or later), month length (29/30), 12 or 24 hour clock, and English or Urdu (full right-to-left). |

**How times are calculated:** Karachi method. Sehri ends 1 minute before Fajr and Iftar is 1 minute
after sunset, which matches the 2026 Hanafi tables published in Pakistan. Jafaria adds about 10
minutes at each end. Pakistan's Ramadan is assumed to start one day after Saudi Arabia's (Umm al-Qura)
and to last 30 days until the Eid moon is reported. Users can shift the start by a day, or set 29 days,
in More › Ramadan dates.

**Ads (kept light on purpose):** banners only on the Timetable page and the More tab. A full-screen ad shows
only when you leave the Zakat, Fitrana or Qibla page, at most 3 a day, at least 4 minutes apart, and
never on the day the app was installed. There are no ads on the Today screen, on alarms or during
onboarding.

---

## What has been checked, and what has not

**Checked on the build machine (not on a phone):**
- The release app bundle (AAB) and the test APK build. Android lint reports no issues.
- 167 automated tests pass. They cover the prayer-time engine against published 2026 Pakistani
  timetables, Ramadan dates, the alarm planner and the daily notification limit, prayer streaks and
  qaza, badges and certificates, the dua library, calculators and content. Four of them press the
  notification buttons (Yes, In jamaat, Not yet, I recited it) the way Android would and check what
  gets logged and which reminder gets booked. Four more check the test mode: after a jump, alarms
  still ring at the right real moment. Nine cover groups: excused days score exactly like kept ones,
  points and week numbers, the name filter, invite codes, and starting, joining, leaving and deleting
  on the demo backend (including that nothing is sent when nothing changed).
- The Firestore security rules pass 43 checks in Google's Firestore emulator (see section 4c).
- 128 screen and share images were rendered (English and Urdu, all three looks, the four tabs, the
  fast and prayer sheets, the big moments, the Iftar screen, the widget, stories, certificates and the
  group screens) and checked by eye, including the Urdu Nastaliq line height and right-to-left order. The store screenshots in `store/` are made from them
  (Sandstone only).

**NOT tested yet. These need your phone:**
- Alarms ringing with the screen locked, after the app is swiped away, and after a restart.
  Vivo's battery manager is the biggest risk.
- What notifications look and sound like on Vivo, and the Yes / Not yet buttons on a locked screen.
- Sharing a story to Instagram and WhatsApp, and saving an image to the gallery.
- The widget on the Vivo launcher.
- Real ads and the consent form. Only Google's test ads were used.
- "Use my location" (GPS) and the Qibla compass on a real sensor.
- Speed on a 4 GB phone.
- How the three looks, their fonts and the Urdu Nastaliq text look on a real screen (so far only
  checked in rendered images).
- The motion and sound of the new design: lanterns lighting and swaying, sparks, the breathing glow,
  the chime and the vibration. The tests only render still frames, so check these on the phone (and
  that they stop with "Remove animations" on, and the chime with the phone on silent).
- Groups against a real Firebase project (set it up as in section 4c, then try it on two phones:
  start a group, join with the code, log a prayer, leave, remove, report, delete my group data).
- The "Start a group", "Join with a code" and name sheets: they couldn't be rendered in the
  screenshot tests (a sheet with a text box doesn't settle there), so check them first.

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

## 2. Test Ramadan today: Test mode (test app only)

The test app has **More › Testing › Test mode**. It moves the app's own clock, not the phone's, so you can
try every Ramadan feature now. The alarms and notifications follow the moved clock too. The Play
version has no test mode.

1. **More › Test mode › 12th fast.** Today now shows a fasting day: the Iftar countdown, the fast
   check-in and the Ramadan good deeds. The time of day stays real, so in the evening you see
   Iftar/night mode. Use **Time on this day** to jump to Sehri time, 2 pm, 2 minutes before Iftar or
   Taraweeh time.
2. **Get a notification in 1 minute:** tap any line, for example **Sehri wake-up alarm**, and lock the
   phone. It should ring in about a minute. Try **Did you pray Asr?** and answer **Not yet**
   (it asks again 30 minutes later) or **Yes** (the prayer is ticked), and **Live Iftar countdown**.
3. Try **21st night** (Laylatul Qadr), **Chand Raat** and **Eid day**.
4. A "Test mode" line with the pretend date shows at the top of Today while it is on. Press **Back to
   real time** on the Test mode page when you are done. What you log while testing stays in the test app; to start fresh, clear its storage
   in *Android Settings › Apps › Ramadan Rise (test) › Storage*.

## 2b. Phone test checklist (Vivo Y24)

Do these in order and note anything odd, with a screenshot.

1. **Onboarding:** choose the language, your city (also try *Use my location*), Hanafi or Jafaria,
   goals and reminders. Allow notifications. Allow **Alarms & reminders** when asked.
2. On the reminders step, tap **Open auto-start settings** and allow Ramadan Rise. Then open
   *Settings › Battery › Background power consumption* and allow Ramadan Rise. Menu names differ a
   little between Vivo versions.
3. Open **More › Notifications and alarms › Alarm check** and press **Ring a test alarm in 1 minute**. Lock the phone straight away. It should ring with sound and vibration until you press Stop. Try Snooze too.
4. Swipe Ramadan Rise away from *Recents* and repeat the test alarm.
5. **Overnight test (the most important one):** in *More › Notifications and alarms*, turn on
   **Sehri and Iftar outside Ramadan** and the Sehri wake alarm. Leave the phone locked overnight.
   The Sehri alarm should ring at the right time before Fajr, and the Iftar alert at sunset.
   Compare the times with a local timetable for your city.
6. **Restart** the phone, do not open the app, and check that the next alarm still rings that night.
7. Add the **widget** (long-press the home screen › Widgets › Ramadan Rise). Check the countdown and
   that the text is not cut off.
8. **Prayer check-ins:** about 25–60 minutes after a prayer starts you get "Did you pray …?".
   Press **Not yet**: a short "I'll remind you at …" note appears and the question comes back about
   30 minutes later (15 for Fajr). Then press **Yes**: the Prayers tab shows it ticked. Check that
   nothing comes for a prayer you already ticked in the app.
9. **Daily limit:** in *More › Notifications and alarms*, open "See today's schedule" and check
   that the number you get in a day is not more than the limit you chose.
10. Check the Urdu version (*More › Language*): Today, Prayers, Journey, More and the Duas page.
11. Try the **Qibla** page (hold the phone flat) and every calculator.
12. **Sharing:** on Journey press **Share my progress** and try Instagram (choose Story), WhatsApp
    and *Save to photos*. Open a certificate in *Journey › Certificates*.

When you are done, turn off "alerts outside Ramadan" if you don't want them, or uninstall the test
app. Its data never mixes with the store version.

---

## 3. Open and build on Windows

1. Install **Android Studio** (free): <https://developer.android.com/studio>
2. Download the code as a ZIP. The newest version is on the branch `claude/v2-redesign`:
   <https://github.com/muqniturrehman/ramadan/archive/refs/heads/claude/v2-redesign.zip>
   (if it has been merged into `main`, use the green **Code › Download ZIP** button on the repository
   page instead). Unzip it to a short path, such as `C:\dev\ramadan-rise`.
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

## 4b. Optional: one-tap "Add to Instagram Story"

Without any setup, the Instagram button sends the image to Instagram and the user picks **Story**.
Meta only allows the direct "open the story editor with this image" intent for apps that pass a
Facebook App ID (rule since January 2023). If you want it:

1. Create a free app at <https://developers.facebook.com/> and copy its **App ID** (digits only).
2. Add it to your user-level `gradle.properties` (not the project): `FACEBOOK_APP_ID=1234567890`

The app then opens Instagram's story editor directly. Leave it out and everything else still works.

---

## 4c. Groups: setting up Firebase (free, about 15 minutes)

Groups need somewhere to keep the boards. The app uses Google Firebase on the free **Spark** plan:
anonymous sign-in (no email or password) and a Cloud Firestore database. Until you add the config file,
the store build hides Groups completely and the test build shows a made-up demo group.

1. Open https://console.firebase.google.com and **create a project** (for example "Ramadan Rise").
   You can turn **Google Analytics off**; the app doesn't use it.
2. In the project, **add an Android app** with the package name `com.ramadanrise.app`. Skip the SHA-1.
   Download **`google-services.json`** and put it in the `app/` folder, next to `app/build.gradle.kts`.
   Skip Firebase's "add the SDK" steps: the project already has it, and the build reads the file itself.
   The file is in `.gitignore`. Firebase says the key in it isn't a secret (it ships inside every copy
   of the app; the rules protect the data), but keep it out of the public repository anyway.
3. **Build › Authentication › Get started › Sign-in method › Anonymous › Enable**, then Save.
   Don't upgrade Authentication to "Identity Platform" if Firebase offers it: the app doesn't need it,
   and on the free plan that upgrade caps most sign-in methods at 3,000 daily users.
4. **Build › Firestore Database › Create database.** If it asks for an edition, choose **Standard**.
   Keep the database ID as **(default)**: the app uses the default database, and only a project's
   first database gets the free quota. Pick a location close to your users (for Pakistan,
   `asia-south1` Mumbai is the nearest; it can't be changed later) and **production mode**.
5. In Firestore, open the **Rules** tab, replace everything with the contents of
   `firebase/firestore.rules`, and press **Publish**. These rules are what keep groups private.
6. Build the app again (test APK or release bundle). Groups now use your project, in the test build too.
7. **Moderate.** Reports land in Firestore › Data › `reports` (group code, member ID, name, reason).
   Check it at least once a day while you have users. To remove someone from a group: open
   `groups/<code>`, delete their entry under `members`, and add the field `banned.<their ID>` = `true`
   (boolean) so they can't rejoin. Delete a whole group if needed. Play's user-generated content policy
   expects reports to be acted on in a timely way.
8. **Before you publish with groups**, update Play Console as described in `docs/PLAY-CONSOLE-ANSWERS.md`
   (section 14), host the updated `docs/privacy-policy.html`, and use the store text that mentions groups.

**Free limits** (Spark plan, per day): 50,000 document reads, 20,000 writes and 20,000 deletes, 1 GiB
stored; anonymous Auth costs nothing. A board is one document, a phone writes only when its numbers
change and at most every 15 minutes, so a few thousand daily users should fit. That's an estimate:
watch Firestore › Usage during Ramadan. If you hit a limit, groups pause until the next day (the
quota resets at midnight Pacific time, 1 pm in Pakistan); the rest of the app keeps working.
Because the config ships inside the app, someone could script junk groups to use up the free writes.
The rules limit what can be written; if Usage ever shows that kind of abuse, turn on Firebase App
Check with Play Integrity.

**Tested so far:** the rules pass 43 checks in Google's Firestore emulator (strangers can't read or
list groups, members can only change their own entry, removed members can't rejoin, 50 members at most,
reports are write-only). The app itself has only been run against the demo backend, not a live project.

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
| Ramadan dates | `core/RamadanCalendar.kt` (table runs to 1457 AH / 2035) | Only if Pakistan's start differs; users can also shift a day in More › Ramadan dates |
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
   `store\screenshots\ur\01–05.png`. On Windows it falls back to Segoe UI and Arial. Urdu letters
   only join correctly if your Pillow has Raqm text layout, so check the Urdu images.

---

## Fonts and licences

All fonts in `app/src/main/res/font` are under the SIL Open Font License 1.1.
Used unmodified: Marcellus (Astigmatic; "Marcellus" is a Reserved Font Name), Alegreya Sans (The
Alegreya Sans Project Authors), Amiri (The Amiri Project Authors) and Gulzar (The Gulzar Project Authors).
Modified: Markazi Text (The Markazi Text Project Authors), Reem Kufi (The Reem Kufi Project Authors;
Reserved Font Name "Josefin Sans") and Readex Pro (The Readex Pro Project Authors; Reserved Font Name
"RevReading Lexend"). Fixed weights were taken from the variable fonts and cut down to Latin letters;
they keep their own names, which are not Reserved Font Names. The full licence texts are in
`app/src/main/assets/licenses/fonts-OFL.txt`, and the app credits all seven on its Privacy page.

## Project map

```
app/src/main/java/com/ramadanrise/app/
  core/      pure Kotlin, unit tested: prayer times, Ramadan calendar, phases, alarm planner and
             daily limit, Ramadan tracker, prayer log (DayBook) and qaza, badges and certificates,
             duas, Hijri dates, calculators, cities, content (English + Urdu)
  data/      Repo: settings and logs in SharedPreferences, as plain StateFlows; Groups: Firebase
             (anonymous Auth + Firestore) or the demo backend, local group list, sync
  alarm/     Scheduler (AlarmManager), receivers, notifications, check-ins with action buttons,
             Vivo/Oppo/Xiaomi battery helpers
  ads/       AdMob banner and interstitial with frequency limits, UMP consent
  ui/        Compose screens: Onboarding, Today, Prayers, Duas, Journey, More (notifications,
             certificates, share preview), Timetable, tools, Settings
  widget/    home-screen widget
  share/     share cards, 9:16 stories, certificates, share targets (Instagram, WhatsApp, gallery)
app/src/test/  core tests, notification-button tests and screenshot tests (Robolectric), store icon export
docs/        store listing, Play Console answers, privacy policy, launch plan
firebase/    firestore.rules: the security rules to paste into the Firebase console
store/       ready-to-upload Play graphics
tools/       make_store_assets.py
```
