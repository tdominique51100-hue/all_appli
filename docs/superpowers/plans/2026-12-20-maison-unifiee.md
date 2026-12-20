# Appli Maison unifiée — plan d'implémentation

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Appli Android unique pour prises/volets Smart Life et 3 caméras (via go2rtc sur Synology), utilisable de l'extérieur via Tailscale.

**Architecture:** Module `core` Kotlin/JVM pur (clients Tuya et go2rtc, testés en local) + module `app` Android Compose qui l'utilise. Relais vidéo go2rtc en Docker sur le DS723+. L'APK est construit par GitHub Actions (le SDK Android n'est pas joignable depuis l'environnement de dev).

**Tech Stack:** Kotlin 2.2, OkHttp 4.12, kotlinx.serialization, JUnit 5 + MockWebServer, AGP 8.11, Jetpack Compose (BOM 2025.06), Media3 1.7 (RTSP), security-crypto, go2rtc, Tailscale.

**Spec:** `docs/superpowers/specs/2026-12-20-maison-unifiee-design.md`

## Global Constraints
- Tout open source ; aucune API non officielle de Tapo/CloudEdge.
- Tuya : API cloud v2 signée HMAC-SHA256, data center configurable (EU par défaut `https://openapi.tuyaeu.com`).
- Prises : catégories `cz`, `pc`, `kg` ; code `switch_1` sinon `switch`.
- Volets : catégorie `cl` ; `control` = `open`/`stop`/`close`, `percent_control` 0–100, état `percent_state`.
- go2rtc : flux HD `<nom>`, flux mosaïque `<nom>_sd`, RTSP port 8554, API port 1984, protégé par identifiants.
- Textes de l'appli et docs en français ; menus DSM/Android en français.
- minSdk 26, compileSdk/targetSdk 35.

## Review Focus
- Jeton Tuya expiré → rafraîchi automatiquement avant l'appel (test `refreshes token when expired`).
- Réponse Tuya `success:false` → message d'erreur lisible, pas de crash (test `surfaces api error message`).
- Flux go2rtc sans variante `_sd` → la mosaïque retombe sur le flux HD (test `falls back to hd when no sd`).
- Mot de passe go2rtc avec caractères spéciaux → URL RTSP correctement encodée (test `encodes credentials in rtsp url`).
- NAS injoignable (hors Tailscale) → l'onglet Caméras affiche un message, prises/volets continuent de marcher (vérif manuelle).

---

### Task 1: Squelette Gradle + module core + signature Tuya
**Files:** `settings.gradle.kts`, `build.gradle.kts`, `gradle/wrapper/*`, `core/build.gradle.kts`, `core/src/main/kotlin/maison/core/tuya/TuyaSigner.kt`, test `core/src/test/kotlin/maison/core/tuya/TuyaSignerTest.kt`
**Produces:** `object TuyaSigner { fun stringToSign(method: String, body: String, pathWithQuery: String): String; fun sign(clientId: String, secret: String, accessToken: String?, t: Long, nonce: String, stringToSign: String): String }`
- [ ] Test : `stringToSign("GET","","/v1.0/token?grant_type=1")` == `"GET\ne3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855\n\n/v1.0/token?grant_type=1"` ; `sign` = HMAC-SHA256 hex MAJUSCULE de `clientId + (token?:"") + t + nonce + stringToSign`, vérifié contre un HMAC calculé indépendamment ; requête triée par clé.
- [ ] Implémenter, `SKIP_ANDROID=1 gradle :core:test` → PASS, commit.

### Task 2: Client Tuya (token, appareils, commandes)
**Files:** `core/src/main/kotlin/maison/core/tuya/{TuyaClient.kt,TuyaModels.kt}`, test `TuyaClientTest.kt` (MockWebServer)
**Produces:** `class TuyaClient(baseUrl, clientId, secret, uid, http, clock)` avec `suspend fun devices(): List<TuyaDevice>`, `suspend fun sendCommands(deviceId: String, commands: List<TuyaCommand>)` ; `data class TuyaDevice(id, name, category, online, status: Map<String, JsonElement>)` ; `sealed DeviceKind { Plug(switchCode, on), Shutter(position: Int?) , Other }` via `fun TuyaDevice.kind(): DeviceKind` ; `class TuyaException(msg)`.
- [ ] Tests : token récupéré puis réutilisé ; `refreshes token when expired` ; `surfaces api error message` ; liste via `/v1.0/users/{uid}/devices` ; commande POST `/v1.0/devices/{id}/commands` corps `{"commands":[{"code":"switch_1","value":true}]}` ; classification prise/volet.
- [ ] Implémenter, tests PASS, commit.

### Task 3: Client go2rtc
**Files:** `core/src/main/kotlin/maison/core/cam/Go2rtcClient.kt`, test `Go2rtcClientTest.kt`
**Produces:** `data class Camera(name: String, hdUrl: String, sdUrl: String)` ; `class Go2rtcClient(host, apiPort=1984, rtspPort=8554, user, password, http)` avec `suspend fun cameras(): List<Camera>` (GET `/api/streams`, basic auth, ignore les noms `_sd`).
- [ ] Tests : `falls back to hd when no sd` ; `encodes credentials in rtsp url` ; tri alphabétique ; 401 → exception lisible.
- [ ] Implémenter, tests PASS, commit.

### Task 4: Appli Android
**Files:** `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/maison/app/{MainActivity.kt,Settings.kt,HomeViewModel.kt,ui/*.kt}`, `app/debug.keystore`
- Réglages chiffrés (EncryptedSharedPreferences) : data center, client id, secret, UID, hôte NAS, utilisateur/mot de passe go2rtc.
- Onglets Prises / Volets / Caméras (barre du bas) + Réglages ; tirer pour rafraîchir ; erreurs en Snackbar.
- Caméras : grille, ExoPlayer RTSP (TCP) sur `sdUrl`, plein écran sur `hdUrl` ; bouton « Ouvrir CloudEdge » si l'appli est installée.
- [ ] Build CI vert, commit.

### Task 5: Synology + CI + guide
**Files:** `synology/docker-compose.yml`, `synology/go2rtc.yaml`, `.github/workflows/android.yml`, `docs/INSTALLATION.md`, `README.md`
- [ ] CI : tests core + `assembleDebug`, artefact `maison-apk`. Guide en français pas à pas (Tuya, Tapo RTSP, CloudEdge, Container Manager, Tailscale, installation APK).
- [ ] Push, CI vert.
