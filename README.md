<div align="center">
  <img src="docs/logo.png" alt="AdCraft AI Logo" width="96" height="96" />
  <h1>AdCraft AI</h1>
  <p>AI-powered marketing content studio for small businesses to generate Reel scripts, social captions, WhatsApp messages, and campaign strategies.</p>
</div>

---

## Screenshots

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/01-splash.png" width="200" alt="Splash Screen" /><br />
      <sub><b>1. Splash Screen</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/02-ai-studio.png" width="200" alt="AI Studio" /><br />
      <sub><b>2. AI Studio</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/03-strategy-chat.png" width="200" alt="AI Strategist Chat" /><br />
      <sub><b>3. AI Strategist Chat</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/04-saved-vault.png" width="200" alt="Saved Vault" /><br />
      <sub><b>4. Saved Vault</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/05-settings.png" width="200" alt="Settings & Privacy" /><br />
      <sub><b>5. Settings & Privacy</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/06-dark-mode.png" width="200" alt="Dark Mode" /><br />
      <sub><b>6. Dark Mode</b></sub>
    </td>
  </tr>
</table>

---

## Features

- **AI Studio:** Generate tailored **Reel Scripts**, **Social Media Captions**, and **WhatsApp Promotional Messages** in English, Urdu, or Bilingual mode with selectable tones (Friendly, Professional, Funny, Urgent).
- **AI Strategist Chat:** Interactive chat assistant for campaign ideas, marketing hooks, and product promotion planning.
- **Saved Vault:** Local archive of generated scripts and captions with instant search, copy, share, and delete actions.
- **Settings & Privacy:**
    - Business brand profile setup (logo, name, categories, city, WhatsApp, Instagram, target audience).
    - Light, Dark, and System theme switching.
    - **App Lock** powered by Android `BiometricPrompt` (Fingerprint / Face / Device PIN fallback) with 30-second background timeout.
    - **Block Screenshots** (`FLAG_SECURE`) and daily reminder notifications.

---

## Tech Stack

- **Platform & Language:** Native Android (Java, XML)
- **UI Components:** Material Design Components, AppCompat
- **AI Integration:** Google Gemini API
- **Local Storage:** SQLite (`DatabaseHelper`) & `SharedPreferences` (`BrandPrefManager`)
- **Security & Auth:** AndroidX Biometric (`BiometricPrompt`), Process Lifecycle Observer

---

## Setup & Run Instructions

1. **Clone the repository:**
   ```bash
   git clone [https://github.com/Ahsan-018/adcraft-ai.git](https://github.com/Ahsan-018/adcraft-ai.git)
   cd adcraft-ai

Open in Android Studio:
Open the project folder in Android Studio and let Gradle sync dependencies.

Configure Gemini API Key:
Copy local.properties.example to local.properties in the project root and add your API key:

Properties
sdk.dir=C\:\\Users\\YOUR_USERNAME\\AppData\\Local\\Android\\Sdk
GEMINI_API_KEY=your_gemini_api_key_here
Build & Run:
Connect an Android device (API 24+) or start an emulator and click Run (Shift + F10).

Project Structure
Plaintext
AdCraftAI/
├── app/
│   └── src/main/
│       ├── java/com/ahsan/adcraftai/
│       │   ├── activities/        # Splash, Main, BrandSetup (Settings), AppLock
│       │   ├── fragments/         # AI Studio, Strategist Chat, Saved Vault
│       │   ├── adapters/          # RecyclerView adapters for drafts & chat
│       │   ├── data/              # SQLite DatabaseHelper, BrandPrefManager, AppLockManager
│       │   └── network/           # Gemini API client & request handlers
│       ├── res/                   # XML layouts, adaptive launcher icons, themes, drawables
│       └── AndroidManifest.xml
├── docs/
│   ├── logo.png
│   └── screenshots/               # App UI previews for README
├── .gitignore
├── local.properties.example
└── README.md
Limitations & Future Work
API Key Security: In this client-side prototype, the Gemini API key is injected via local.properties at build time; moving API calls behind a lightweight backend proxy is planned for production deployment.

Cloud Sync: Adding optional cloud backup for Saved Vault drafts across multiple devices.

Author
Ahsan Mahmood — Computer Science Project


---

### Step 4: Screenshots aur README ko GitHub par Push karein
Ab Android Studio ke **Terminal** mein yeh 3 commands ek ke baad ek chalayein:

```bash
git add docs/ README.md
git commit -m "Docs: Add README and app screenshots"
git push