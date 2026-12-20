# Appli « Maison » unifiée — design

## Intention
Remplacer trois applis (Smart Life, Tapo, CloudEdge) par une seule appli Android
qui fonctionne aussi depuis l'extérieur de la maison. Tout doit être open source.

## Matériel de l'utilisateur
- Smart Life (Tuya) : prises + volets roulants.
- Tapo + CloudEdge : 3 caméras au total (modèle CloudEdge encore inconnu).
- NAS Synology DS723+ (Container Manager disponible).
- Téléphone Android.

## Objectifs
- Onglet **Prises** : état + marche/arrêt.
- Onglet **Volets** : monter / stop / descendre + position (si supportée).
- Onglet **Caméras** : mosaïque en direct des 3 caméras, plein écran au toucher.
- **Réglages** : identifiants Tuya + adresse/identifiants go2rtc, stockés chiffrés.
- Fonctionne hors de la maison.

## Non-objectifs (v1)
Enregistrements, alertes de mouvement, widgets, publication sur le Play Store.

## Anti-objectifs
- Dépendre d'API non officielles qui cassent à chaque mise à jour (cloud Tapo/CloudEdge).
- Ouvrir des ports sur la box.

## Approches considérées
1. Appli seule parlant aux clouds des fabricants — rejetée : Tapo fragile, CloudEdge impossible.
2. Appli « tableau de bord » qui ouvre les applis caméra officielles — rejetée : la vidéo reste ailleurs.
3. **Retenue** : appli + relais sur le Synology.
   - Prises/volets : API cloud officielle Tuya (marche même NAS éteint).
   - Caméras : **go2rtc** (open source, MIT) dans Container Manager, lit les caméras
     en RTSP/ONVIF sur le réseau local et les ressert en RTSP.
   - Accès extérieur : **Tailscale** (paquet Synology + appli Android), aucun port ouvert.
   - Surveillance Station écartée : licence payante au-delà de 2 caméras, non open source.

## Architecture
- `core/` : module Kotlin/JVM pur, testé : client Tuya (signature HMAC-SHA256 v2),
  modèles prises/volets, client go2rtc (liste des flux, URL RTSP).
- `app/` : appli Android Kotlin + Jetpack Compose + Media3 (ExoPlayer RTSP).
- `synology/` : `docker-compose.yml` + `go2rtc.yaml` modèle.
- `docs/` : guide d'installation en français (menus DSM et applis en français).
- CI GitHub Actions : construit l'APK téléchargeable.

## Décisions laissées au constructeur (prises par Claude)
- Mosaïque : flux basse définition (`<nom>_sd`), plein écran : flux HD (`<nom>`).
- Les caméras sont découvertes automatiquement via l'API go2rtc (`/api/streams`).
- CloudEdge sans RTSP : la tuile ouvre l'appli CloudEdge installée.
- go2rtc protégé par identifiant/mot de passe (API et RTSP).
