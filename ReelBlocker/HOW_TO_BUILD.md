# 🛡️ Reels Blocker APK - How to Build & Install (100% FREE)

## ⏱️ Total Time: ~10 minutes

---

## STEP 1 — Create GitHub Account (Free)
1. Go to **github.com**
2. Click **Sign up** — it's free
3. Confirm your email

---

## STEP 2 — Create New Repository
1. Click the **"+"** icon (top right on GitHub)
2. Select **"New repository"**
3. Name: `reels-blocker`
4. Set to **Public**
5. Click **"Create repository"**

---

## STEP 3 — Upload These Files
1. In your new repository, click **"uploading an existing file"**
2. Upload ALL the files from this ZIP, keeping the folder structure:
   ```
   ReelBlocker/
   ├── .github/workflows/build-apk.yml   ← IMPORTANT
   ├── app/
   │   ├── build.gradle
   │   ├── proguard-rules.pro
   │   └── src/main/
   │       ├── AndroidManifest.xml
   │       ├── java/com/reelblocker/
   │       │   ├── MainActivity.java
   │       │   ├── BlockerAccessibilityService.java
   │       │   └── BootReceiver.java
   │       └── res/
   │           ├── layout/ (activity_main.xml, overlay_block.xml)
   │           ├── values/ (strings.xml, styles.xml)
   │           ├── drawable/ (all XML drawables)
   │           └── xml/ (accessibility_service_config.xml)
   ├── build.gradle
   ├── settings.gradle
   └── gradle/wrapper/gradle-wrapper.properties
   ```
3. Commit message: `Initial commit`
4. Click **"Commit changes"**

---

## STEP 4 — Watch It Build Automatically! 🎉
1. Go to your repository
2. Click the **"Actions"** tab
3. You'll see **"Build APK"** running (takes ~3-5 minutes)
4. Wait for the green ✅ checkmark

---

## STEP 5 — Download Your APK
1. Click on the completed **"Build APK"** run
2. Scroll down to **"Artifacts"**
3. Click **"ReelsBlocker-Debug-APK"** to download
4. You'll get a ZIP — inside is your **APK file!**

---

## STEP 6 — Install on Your Phone
1. Send the APK to your phone (WhatsApp, email, USB, Google Drive)
2. On your phone, open the APK file
3. Android will ask: **"Allow from this source"** → tap Allow
4. Install it!

---

## STEP 7 — Enable the Blocker (ONE TIME ONLY)
1. Open **Reels Blocker** app
2. Tap **"Enable Service (Required)"**
3. In Accessibility Settings, find **"Reels & Shorts Blocker"**
4. Toggle it **ON**
5. Tap **Allow** on the permission dialog
6. Done! 🛡️

---

## ✅ What Gets Blocked
- TikTok (entire app)
- YouTube Shorts
- Instagram Reels
- Facebook Reels
- Snapchat Spotlight
- Pinterest Videos
- Reddit Videos
- LinkedIn Videos
- Twitter/X Videos

## ⚡ Features
- Full-screen block overlay with time stats
- Shows minutes saved & videos blocked
- 5-minute temporary bypass option
- ON/OFF toggle in the app
- Works even after phone restart

---

## ❓ Troubleshooting

**APK won't install?**
→ Go to Settings → Security → Enable "Install unknown apps"

**Blocker not working?**
→ Make sure Accessibility Service is enabled (Step 7)

**GitHub Actions failed?**
→ Check that ALL files were uploaded correctly, especially `.github/workflows/build-apk.yml`

---

Built to reclaim your time ❤️
