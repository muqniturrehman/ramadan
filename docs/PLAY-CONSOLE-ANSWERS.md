# Play Console answers for Ramadan Rise

These are the answers for **Policy and programs › App content** in Play Console, written for this app as built.
If you change the app (add analytics, sign-in, a server, another ad network), change these answers too.
Wrong answers here are one of the most common reasons apps get rejected or removed, so answer exactly what the app does.

---

## 1. Privacy policy

Host `docs/privacy-policy.html` (see LAUNCH-PLAN.md, step 3) and paste its public address.
Fill in your name and email in the file before you upload it.

## 2. App access

**All functionality in my app is available without any access restrictions.** (No login.)

## 3. Ads

**Yes, my app contains ads.** (Google AdMob banner and interstitial ads.)

## 4. Content rating (IARC questionnaire)

- Category: **Reference, News, or Educational**
- Violence, fear, sexuality, language, controlled substances, crude humour: **No** to all
- Gambling or simulated gambling: **No**
- Does the app let users interact or exchange content with each other? **No** (sharing uses Android's own share sheet; the app has no chat, profiles or user-generated content)
- Does the app share the user's location with other users? **No**
- Does the app let users buy digital goods? **No**
- Does the app contain religious content? It is fine to say yes if asked; it does not raise the rating.

Expected result: rated for everyone (for example PEGI 3 / ESRB Everyone).

## 5. Target audience and content

- Target age groups: **13–15, 16–17, 18 and over**. Do **not** tick any group under 13.
  Ticking under-13 groups puts the app under the Families policy, which limits which ads you can show.
- Could the app unintentionally appeal to children? **No** (dark, text-based design, no cartoon characters, no games).

## 6. News app

**No.**

## 7. Government app

**No.** Never present the timetable as an official government or Ruet-e-Hilal publication.

## 8. Financial features

**My app doesn't provide any financial features.** (The Zakat and Fitrana calculators only do arithmetic. They don't move money, lend, invest or hold accounts.)

## 9. Health

**My app does not have any health features.**

## 10. Advertising ID

**Yes**, the app uses advertising ID. Purposes: **Advertising or marketing**, **Analytics**, **Fraud prevention, security and compliance**.
(The Google Mobile Ads SDK adds the `AD_ID` permission automatically.)

## 11. Data safety

The app itself sends nothing anywhere. It has no server, no account and no analytics.
Everything listed below is collected by the **Google Mobile Ads SDK** (AdMob) and the **User Messaging Platform** consent SDK that come with the ads.

Before you submit, open Google's own page and check it still says the same, because Google updates it:
https://developers.google.com/admob/android/privacy/play-data-disclosure
(If that page and this file disagree, follow Google's page.)

**Does your app collect or share any of the required user data types?** Yes

**Is all of the user data collected by your app encrypted in transit?** Yes (the ads SDK uses HTTPS)

**Do you provide a way for users to request that their data is deleted?** No. The app has no account; on-device data is removed by uninstalling or clearing app data, and users control the ad ID in Android settings.

Declare these data types. For each one, tick both **Collected** and **Shared**, mark it **not ephemeral**, **required** (users can't turn it off inside the app), and choose the purposes **Advertising or marketing**, **Analytics** and **Fraud prevention, security and compliance**:

| Play category | Data type | Where it comes from |
|---|---|---|
| Location | Approximate location | IP address seen by the ads SDK |
| App activity | App interactions | Ad taps, app launches seen by the ads SDK |
| App info and performance | Crash logs, Diagnostics, Other app performance data | SDK diagnostics |
| Device or other IDs | Device or other IDs | Advertising ID, app set ID |

Declaring a little more than the minimum is safe. Declaring less than an SDK really collects breaks the User Data policy.

**What the app itself does with data (no Play declaration needed, but keep it true):**
- City, settings, goals, fasting and prayer log, qaza, dua counts and favourites, and the optional name for certificates: stored only on the phone, plus the user's own Android Auto Backup to their Google account. The developer cannot read that backup.
- Share images and certificates: drawn on the phone and sent only where the user chooses (the system share sheet, Instagram, WhatsApp), or saved to their gallery through MediaStore. That is user-initiated sharing, not collection, so the Data safety answers above do not change.
- Location: only when the user taps "Use my location". It's used on the phone to find the nearest city and never leaves the phone. That counts as processing on the device, not collection.

## 12. Permissions the app asks for (for your own reference)

| Permission | Why | Play declaration form? |
|---|---|---|
| `POST_NOTIFICATIONS` | Sehri alarm, Iftar alert, reminders | No |
| `SCHEDULE_EXACT_ALARM` | Sehri alarm at the exact minute; the user grants it in "Alarms & reminders" | No (only `USE_EXACT_ALARM` needs one, and this app does not use it) |
| `RECEIVE_BOOT_COMPLETED` | Re-set alarms after the phone restarts | No |
| `VIBRATE` | Alarm vibration | No |
| `SET_ALARM` | Optional backup alarm in the Clock app | No |
| `ACCESS_COARSE_LOCATION` | "Use my location" button, foreground only | No (no background location) |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Ads only | No |
| `AD_ID` (added by the ads SDK) | Ads | Advertising ID question above |

The app deliberately does **not** use `USE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, foreground services, background location or `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Each of those needs a special Play declaration and is often refused for this kind of app.

## 13. Ads placement rules the app follows (keep them if you change ads)

- Interstitials only when leaving the Zakat, Fitrana or Qibla pages. Never at app open, never over the alarm, never during the Iftar countdown.
- At most 3 interstitials a day, at least 4 minutes apart, none on the day the app is installed.
- Banners only on the Timetable page and the More tab.
- Never ask anyone to click ads, and never click your own live ads. Use test ads while you test (debug builds always use Google's test ad IDs).
