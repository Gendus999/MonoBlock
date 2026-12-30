# Inštalácia aplikácie (APK)

Tu nájdete najnovší inštalačný balíček pripravený na stiahnutie.

### Súbory na stiahnutie:
- **`MonoBlock.apk`** — Jediný a najnovší inštalačný súbor aplikácie MonoBlock pre Android zariadenia (obsahuje asistenta, oddelené high score, Coiny, Revive, animáciu konca hry a aktualizácie cez GitHub).
- **`version.json`** — Informácie o najnovšej verzii (`versionCode`, `versionName`, `apkUrl`, `notes`), ktoré aplikácia kontroluje pri kliknutí na tlačidlo aktualizácie v **Settings → APP UPDATES**.

### Aktualizácie cez GitHub:
- Aplikácia kontroluje súbor `https://raw.githubusercontent.com/Gendus999/MonoBlock/main/release/version.json` a pri novšom `versionCode` stiahne `release/MonoBlock.apk`.
- Pri každom novom release zvýšte `versionCode` (aj `versionName`) v `app/build.gradle.kts` aj v `release/version.json` a nahrajte aktualizované `release/MonoBlock.apk` a `release/version.json` na GitHub (`main`).

### Ako nainštalovať:
1. Stiahnite `MonoBlock.apk` priamo do svojho Android telefónu (alebo si stiahnite ZIP z GitHubu a preneste súbor do mobilu).
2. Kliknite na stiahnutý súbor `.apk`.
3. Ak vás systém vyzve, povoľte „Inštaláciu z neznámych zdrojov“ pre váš prehliadač alebo správcu súborov.
4. Potvrďte inštaláciu a spustite hru. Pri aktualizácii cez appku alebo novší rovnaký balíček zostanú vaše skóre, Coiny aj nastavenia zachované.

