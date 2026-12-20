# Maison — une seule appli pour Smart Life, Tapo et CloudEdge

Appli Android open source qui regroupe :
- les **prises** et les **volets roulants** Smart Life, via l'API cloud officielle Tuya ;
- les **caméras** Tapo et CloudEdge, via [go2rtc](https://github.com/AlexxIT/go2rtc) installé sur un NAS Synology.

Elle fonctionne aussi depuis l'extérieur grâce à [Tailscale](https://tailscale.com).

➡️ **Guide d'installation : [docs/INSTALLATION.md](docs/INSTALLATION.md)**

## Organisation du dépôt
| Dossier | Contenu |
|---|---|
| `app/` | Appli Android (Kotlin, Jetpack Compose, Media3) |
| `core/` | Clients Tuya et go2rtc en Kotlin pur, avec leurs tests |
| `synology/` | `docker-compose.yml` et `go2rtc.yaml` pour Container Manager |
| `docs/` | Guide d'installation, design et plan |

## Construire
L'APK est construit automatiquement par GitHub Actions à chaque push (artefact `maison-apk`).
En local : `./gradlew :app:assembleDebug` (SDK Android requis), ou `SKIP_ANDROID=1 ./gradlew :core:test` pour les tests seuls.
