# Getting BreakingNews.lk as Two Direct Download Links (`.apk` & `.exe`)

## Option 1 (Recommended — Free & Permanent): GitHub Releases
1. Click the **GitHub** button in AI Studio to push this project to your own GitHub repository.
2. In GitHub, open the **Actions** tab → select **Build & Publish BreakingNews.lk (.exe & .apk)** → wait ~3–4 minutes for both jobs to finish (it also runs automatically on every push).
3. Your two permanent, **no-login** public download links are immediately live:
   - **Android Phone (`.apk`):**
     `https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest/download/BreakingNews.lk.apk`
   - **Windows PC Portable (`.exe`):**
     `https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest/download/BreakingNews.lk-Portable.exe`
   - *(Bonus Setup Installer with shortcuts:)*
     `https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest/download/BreakingNews.lk-Setup.exe`

### Optional: Publish the Branded Web Download Page
In GitHub → **Settings → Pages → Source**, choose **GitHub Actions**. Once enabled, the workflow publishes `docs/index.html` at:
`https://YOUR_USERNAME.github.io/YOUR_REPO/`
It automatically detects your repo and displays two big **Download Android APK** and **Download Windows EXE** buttons with live file sizes and Copy Link controls.

## Option 2: Self-Host on `breakingnews.lk`
1. Download `BreakingNews.lk.apk` and `BreakingNews.lk-Portable.exe` from your GitHub Release (or export the `.apk` from AI Studio).
2. Upload both files to your `breakingnews.lk` hosting (for example, under `/downloads/`).
3. Paste those two HTTPS links into **Settings → App Downloads** inside the Android app to test, copy, and share them anytime.

## Option 3: Instant Zero-Install Launch on Windows
Double-click **`desktop/Launch-BreakingNews.lk.bat`** on any Windows 10/11 PC to open `breakingnews.lk` immediately in a clean standalone app window.
