# Launch plan: Ramadan Rise (Ramadan 2027)

Written on Monday 21 December 2026 and updated on Thursday 24 December 2026. **Ramadan is expected to
start in Pakistan on Tuesday 9 February 2027** (moon sighting on the evening of 8 February). Eid is
expected on 10 or 11 March.

New personal Play developer accounts must run a **closed test with at least 12 testers, opted in for
14 days in a row**, before they can apply for production. Google then reviews the application and
the first release. That is roughly 4 weeks, and Ramadan is 7 weeks away. **The most important thing
this week is to get the closed test running with real testers.**

## Timeline

| When (approx.) | What | Step |
|---|---|---|
| **Thu 24 – Sun 27 Dec** | Test on your Vivo. Verify your Android device in the Play Console app. Create and back up the upload key. | 1, 2, 4 |
| **Thu 24 – Sun 27 Dec** | **Set up Firebase for groups** (about 15 minutes) so the closed-test bundle has groups and testers try them. | 3b |
| **Thu 24 – Sun 27 Dec** | Host the privacy policy. Set up the app in Play Console. Collect 15–20 testers' Gmail addresses. | 3, 4 |
| **Thu 24 – Sun 27 Dec** | **Create your AdMob account** and the two ad units (the account review usually takes up to a day, rarely up to two weeks). Don't put the IDs in the closed-test build. | 7 |
| **By Sun 27 Dec** | Upload the signed bundle to **Closed testing** and send it for review. Share the opt-in link as soon as it is approved. | 5 |
| ~28 Dec – ~12 Jan | 14-day closed test. Fix what testers report and upload updates. | 5 |
| ~12 Jan | 14 days done: **Apply for production**. | 6 |
| ~12 – 19 Jan | Google reviews the application (it says usually 7 days or less, but it can be longer). Build the production bundle with real AdMob IDs. | 6, 7 |
| ~19 – 26 Jan | Production release and its review. | 6 |
| As soon as it is live | Link AdMob to the Play listing and publish `app-ads.txt`. | 7 |
| Late Jan – early Feb | Update the Fitrana rates and Zakat nisab when they are announced, and release an update. | 8 |
| 9 Feb – ~10 Mar | Ramadan: watch crashes, reply to reviews, ship quick fixes. | 8 |
| After Eid | The app switches to Eid-week and Shawwal mode by itself. Plan the next update. | 9 |

These dates slip if review is slow, especially for a new account. If production approval only comes
in early February, still release: searches peak in the first days of Ramadan and again in the last
ten nights, and the app works again for Ramadan 2028 (expected around 29 January 2028).

---

## Step 1: Test on your phone

Follow the checklist in `README.md`, section 2, on the Vivo Y24, especially the **overnight Sehri
alarm** and the test after a **restart**. Send me anything that looks wrong, with a screenshot, and
I'll fix it before testers see it.

## Step 2: Package name and upload key

- Decide the package name now. It can never change after the first upload. See `README.md`,
  section 5.
- Create the upload key in Android Studio and **back it up in two places**. See `README.md`,
  section 5.
- Build the **signed** bundle (`app-release.aab`, versionCode 2 as set in `app/build.gradle.kts`). The first build can keep Google's
  test ads. See step 7 for why.

## Step 3: Host the privacy policy (free, GitHub Pages)

1. Open `docs/privacy-policy.html` in Notepad and replace every `YOUR_NAME` and `YOUR_EMAIL`.
   Use a support email you check, not a private one.
2. Create a free GitHub account. Make a new **public** repository named exactly
   `<your-username>.github.io`.
3. Upload `privacy-policy.html` to it. A small `index.html` that names the app and links to the
   policy is also useful.
4. Repository **Settings › Pages** › deploy from branch `main`, folder `/ (root)`. After a minute
   the policy is live at `https://<your-username>.github.io/privacy-policy.html`.
5. Use that address in Play Console (*App content › Privacy policy*). Use
   `https://<your-username>.github.io` as the **Website** in the store listing. AdMob later looks
   for `app-ads.txt` there (step 7).

Keep this page online for as long as the app is on Play.

## Step 3b: Turn on groups

The first release includes groups (decided 24 Dec 2026). They need a free Firebase project: follow
README section 4c, then build the bundle with `app/google-services.json` in place. A bundle built
without that file hides groups, so check that Groups shows in Journey before you upload.

- Put groups in the closed test, so testers try them during the 14 days: ask a few testers to start
  a group, join each other's with the code, and try leave, report and delete my group data.
- If a closed-test build without groups is already out, upload the groups build to the same track.
  Google's testing page doesn't say a new build restarts the 14 days; what it requires is 12 testers
  staying opted in the whole time, so keep an eye on that count.
- In Play Console, use the groups answers in `docs/PLAY-CONSOLE-ANSWERS.md` (sections 4, 11 and 14).
- While the test runs, check Firestore › Data › `reports` and Firestore › Usage once a day.

## Step 4: Set up the app in Play Console

1. Make sure your developer account verification is complete (identity, contact details, phone).
   Turn on 2-step verification for the Google account. Personal accounts must also **verify access to
   a real Android phone** with the Play Console app before they can publish: open the task on the
   Play Console home page, scan the QR code with the Vivo, sign in and tap Verify (Android 10 or
   newer, not rooted).
2. **Create app**: name "Ramadan Rise: Sehri & Iftar", default language English, App, Free.
3. **App content**: answer every section using `docs/PLAY-CONSOLE-ANSWERS.md`: privacy policy, app
   access, ads (Yes), content rating, target audience (13+ only), data safety, government apps,
   financial features, health and advertising ID.
4. **Store listing**: copy the texts from `docs/STORE-LISTING.md`. Upload `store/icon-512.png`,
   `store/feature-graphic-1024x500.png` and the phone screenshots from `store/screenshots/en/`.
   Add the Urdu listing with `store/screenshots/ur/` if you like.
5. **Store settings**: category Lifestyle, plus your contact email and website.

## Step 5: Closed test, 12+ testers for 14 days

1. *Testing › Closed testing › Create track*. Under **Testers**, create an email list with the
   Gmail addresses of **15–20 real people**: family, friends, classmates, colleagues. Aim above 12
   so you stay above the minimum if someone leaves.
2. *Create release* › upload the signed `app-release.aab` › release notes from
   `docs/STORE-LISTING.md` › **Send for review**.
3. When it is approved, copy the **opt-in link** (*Testers › How testers join*) and send it to your
   testers. Each tester must open the link, tap **Become a tester**, then install the app from Play.
   The 14 days count from when 12 people have opted in.
4. Ask testers to keep the app installed, open it now and then, and send you feedback on WhatsApp.
   The production application asks what feedback you got and what you changed.
5. Fix what they report. Upload updates to the same track, raising `versionCode` each time.
6. Use real people only. Do not buy "tester" packages: Google asks how you recruited testers and
   how engaged they were.

## Step 6: Apply for production, then release

1. After 14 days, open *Dashboard › Apply for production* and answer honestly: how you found testers,
   what they reported and what you fixed.
2. When access is granted, build the production bundle **with your real AdMob IDs** (step 7) and a
   higher `versionCode`. Upload it to *Production* (*Create release*). Choose the countries:
   Pakistan, plus any others you want.
3. Production review for a new app can take several days. Watch the Play Console inbox and email.

## Step 7: AdMob (real ads)

1. Now, while you set up the closed test, create your AdMob account (free). Google reviews new
   accounts, usually within a day but rarely up to two weeks, so don't leave it for January. Enter
   your payment details when it asks: the account is only verified after that. AdMob allows **one
   account per person**: if you already have an AdMob account, use it rather than opening a second
   one. Add the app as Android, answering "not yet listed", and create one **Banner** and one
   **Interstitial** ad unit.
2. **Closed test builds keep Google's test ads.** Testers are usually friends and family who may tap
   ads "to help", and invalid clicks get AdMob accounts closed. Tell testers that a "Test Ad" banner
   is expected.
3. For the production build, put the real IDs in `C:\Users\<you>\.gradle\gradle.properties` (see
   `README.md`, section 4). Release builds use them; test builds never do.
4. When the app is live, in AdMob:
   - **Link the app** to its Play listing (in the app's settings in AdMob). AdMob reviews the app
     before ads serve fully, so ads may be limited for the first days.
   - Publish **app-ads.txt**: copy the line AdMob shows (it looks like
     `google.com, pub-XXXXXXXXXXXXXXXX, DIRECT, f08c47fec0942fa0`). Save it as `app-ads.txt` in your
     `<your-username>.github.io` repository so it opens at `https://<your-username>.github.io/app-ads.txt`.
     AdMob can take a day or more to check it.
   - Add your own phone under *Settings › Test devices* before you install the Play version.
5. Payments: AdMob pays once your balance passes its payment threshold (US$100 for most
   countries), after you verify your identity and address. Add your bank details under *Payments*.

## Step 8: During Ramadan

- **Fitrana and Zakat:** when the Council of Islamic Ideology announces the 2027 Fitrana rates, and
  the government announces the Zakat nisab, update them (`README.md`, section 6) and release an
  update the same day if you can. People look for these numbers in the first week of Ramadan.
- **Moon sighting (8 Feb evening):** if Pakistan's start differs from the expected date, users can
  correct it in *More › Ramadan dates* (Day earlier / Day later). The app also asks them after Maghrib
  whether the moon was sighted.
- **Every day:** open *Android vitals* in Play Console. Google's bad-behaviour thresholds are a
  **1.09%** user-perceived crash rate and a **0.47%** ANR rate. Above those, the app is shown less.
- **Reviews:** reply politely to every review, especially about alarms. Fix and ship quickly.
- Updates: raise `versionCode`, build, upload to Production. Small updates usually review faster.

## Step 9: After Eid

- The app moves to Eid-week mode and points users to the six Shawwal fasts. "Sehri/Iftar alerts
  outside Ramadan" keeps it useful for Monday and Thursday fasts.
- Check the target API requirement: Google raises it every year, with a deadline around 31 August.
- Next ideas, only if the numbers justify them: Ramadan 2028 content refresh, more cities, more
  Urdu content.

---

## Policy checklist: protect this account

- [ ] One original app, published honestly from an account verified in your own name.
- [ ] Never click your own live ads. Never ask anyone to click.
- [ ] Never buy installs, ratings or reviews. Never offer rewards for reviews or join
      review-exchange groups. The in-app *Rate* button only opens the Play page.
- [ ] Listing text and graphics match what the app does. No "#1", "Best" or similar words in the
      title or icon, and no other brands' names or logos.
- [ ] The Data safety form, privacy policy and ads declaration all say the app uses AdMob, and stay
      true after every update.
- [ ] Target audience stays 13+. Selecting children brings the Families policy, which needs
      different ad settings.
- [ ] No extra permissions. The app avoids full-screen intents, foreground services and battery
      exemption requests on purpose, because Play restricts them.
- [ ] Don't publish lots of near-identical apps. A few distinct, useful apps are safer.
- [ ] Read every Play Console inbox message and policy email and act before the deadline.

**About the earlier accounts:** Google's terms let it close any account that it links to an
account it terminated before, and it decides what counts as linked. Nothing in this plan tries to
hide such a link, and it should not be attempted: that breaks the terms and would cost this account
too. If you believe an earlier termination was a mistake, use Google's appeal process. The best
protection for this account is what this plan does: an original, honest, policy-compliant app with
real testers and real users.

## Sources (checked 21 Dec 2026; verify the live pages before you rely on them)

- Testing requirements for new personal developer accounts:
  <https://support.google.com/googleplay/android-developer/answer/14151465>
- Verifying access to an Android device (personal accounts):
  <https://support.google.com/googleplay/android-developer/answer/14316361>
- AdMob app readiness (ads are limited until the live app is linked and reviewed):
  <https://support.google.com/admob/answer/10564477>
- AdMob getting started and common sign-up problems:
  <https://support.google.com/admob/answer/15948559> and <https://support.google.com/admob/answer/9905175>
- Target API level requirements: <https://support.google.com/googleplay/android-developer/answer/11926878>
  and <https://developer.android.com/google/play/requirements/target-sdk>
- AdMob data disclosure for the Data safety form:
  <https://developers.google.com/admob/android/privacy/play-data-disclosure>
