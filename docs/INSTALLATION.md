# Installation de l'appli Maison

Compte environ 1 h la première fois. Il y a 5 étapes :

1. Smart Life : obtenir les identifiants Tuya (prises et volets).
2. Caméras : préparer les caméras Tapo et CloudEdge.
3. Synology : installer go2rtc (le relais vidéo).
4. Tailscale : l'accès depuis l'extérieur.
5. Téléphone : installer et configurer l'appli.

> **Conseil :** dans l'interface de ta box, réserve une adresse IP fixe (bail DHCP statique) pour
> chaque caméra et pour le NAS. Sinon, les adresses peuvent changer et go2rtc ne retrouvera plus les caméras.

---

## 1. Smart Life : identifiants Tuya

L'appli utilise l'API officielle et gratuite de Tuya, l'entreprise qui fait tourner Smart Life.
Le site développeur est en anglais : les noms des boutons sont donc donnés en anglais.

1. Crée un compte sur **https://iot.tuya.com**. Tu peux utiliser la même adresse e-mail que Smart Life, mais ce n'est pas obligatoire.
2. Dans le menu de gauche, ouvre **Cloud > Development**, puis clique sur **Create Cloud Project** :
   - *Industry* : **Smart Home**
   - *Development Method* : **Smart Home**
   - *Data Center* : **Central Europe Data Center**. Note-le, il faudra choisir le même dans l'appli.
3. À l'écran des API, garde celles proposées par défaut. Vérifie que **IoT Core** et **Authorization Token Management** en font partie.
4. Dans l'onglet **Overview** du projet, recopie l'**Access ID/Client ID** et l'**Access Secret/Client Secret**.
5. Ouvre l'onglet **Devices**, puis **Link App Account** et **Add App Account**. Un QR code s'affiche.
   - Sur le téléphone, dans **Smart Life** : onglet **Moi**, puis l'icône de scan en haut à droite. Scanne le QR code et confirme.
6. Le compte lié apparaît dans la liste. Recopie son **UID** : c'est une longue suite de lettres et de chiffres.
7. **Important :** le service *IoT Core* gratuit doit être prolongé de temps en temps.
   Va dans **Cloud > Cloud Services > IoT Core** et clique sur **Extend Trial Period** quand Tuya te le demande par e-mail.
   Si l'appli affiche une erreur Tuya du jour au lendemain, c'est probablement ça.

## 2. Caméras

### Caméras Tapo
Pour chaque caméra Tapo, dans l'appli **Tapo** : touche la caméra, puis la roue dentée (**Paramètres**),
puis **Paramètres avancés** et **Compte de la caméra**. Crée un identifiant et un mot de passe.
Ce compte est propre à la caméra, ce n'est pas ton compte Tapo.

Dans le même menu, ou dans **Infos sur l'appareil**, note l'**adresse IP** de la caméra.

Les adresses à utiliser sont :
- HD : `rtsp://IDENTIFIANT:MOTDEPASSE@IP:554/stream1`
- légère : `rtsp://IDENTIFIANT:MOTDEPASSE@IP:554/stream2`

### Caméra CloudEdge
Les caméras CloudEdge n'acceptent pas toutes un accès extérieur à leur appli. Pour vérifier la tienne :
1. Dans l'appli **CloudEdge** : touche la caméra, puis **Paramètres**. Cherche une option **ONVIF** ou **RTSP**.
   Si elle existe, active-la et définis un mot de passe.
2. Une fois go2rtc installé (étape 3), ouvre `http://IP_DU_NAS:1984` sur un ordinateur de la maison.
   Va dans l'onglet **Add**, section **ONVIF** : go2rtc liste les caméras compatibles qu'il trouve sur le réseau.
3. Si la caméra n'apparaît pas et que l'appli CloudEdge ne propose ni ONVIF ni RTSP, elle ne peut pas être affichée dans Maison.
   L'onglet Caméras propose alors un bouton **Ouvrir l'appli CloudEdge**.

## 3. Synology : go2rtc

1. **Centre de paquets** : installe **Container Manager** s'il n'est pas déjà installé.
2. **File Station** : dans le dossier partagé `docker` (crée-le s'il n'existe pas), crée un dossier `go2rtc`.
3. Copie dedans les deux fichiers du dossier `synology/` de ce dépôt : `docker-compose.yml` et `go2rtc.yaml`.
4. Modifie `go2rtc.yaml` (clic droit, puis **Ouvrir avec l'Éditeur de texte**, ou modifie-le sur ton PC avant de le copier) :
   - choisis un mot de passe (deux fois, le même) à la place de `CHOISIS_UN_MOT_DE_PASSE` ;
   - remplace les adresses des caméras par les tiennes (étape 2) ;
   - renomme les caméras comme tu veux (`Salon`, `Entree`…), en gardant le suffixe `_sd` pour le flux léger.
5. **Container Manager > Projet > Créer** :
   - *Nom du projet* : `go2rtc`
   - *Chemin* : `/docker/go2rtc`
   - *Source* : **Utiliser docker-compose.yml existant**
   - Clique sur **Suivant** puis **Terminé**. Le conteneur démarre.
6. Vérifie depuis un ordinateur de la maison : ouvre `http://IP_DU_NAS:1984`, connecte-toi avec `maison` et ton mot de passe.
   Tes caméras doivent apparaître et s'afficher quand tu cliques sur **stream**.

> Si le pare-feu du DSM est activé (**Panneau de configuration > Sécurité > Pare-feu**),
> autorise les ports TCP **1984** et **8554**.

## 4. Tailscale : accès depuis l'extérieur

Tailscale crée un réseau privé chiffré entre le NAS et ton téléphone. Aucun port n'est à ouvrir sur la box.

1. **Centre de paquets** du Synology : cherche **Tailscale** et installe-le. Ouvre-le et connecte-toi : un compte gratuit suffit (Google, Microsoft…).
2. Sur le téléphone : installe **Tailscale** depuis le Play Store et connecte-toi avec **le même compte**.
3. Dans l'appli Tailscale du téléphone, le NAS apparaît avec une adresse en `100.x.y.z`. Note-la.
4. Laisse Tailscale activé sur le téléphone. Il consomme très peu, et il marche aussi à la maison.

## 5. Téléphone : l'appli Maison

### Installer l'APK
1. Sur GitHub, ouvre ce dépôt, puis l'onglet **Actions**. Ouvre la dernière exécution réussie (coche verte).
2. En bas de la page, dans **Artifacts**, télécharge **maison-apk**. C'est un fichier `.zip` qui contient `app-debug.apk`.
3. Sur le téléphone, ouvre le fichier `.apk`. Android demande d'autoriser l'installation :
   **Paramètres > Applications > Accès spécifiques > Installer des applis inconnues**. Autorise ton navigateur ou ton gestionnaire de fichiers.
4. Pour une mise à jour, refais la même chose : la nouvelle version s'installe par-dessus l'ancienne, sans perdre tes réglages.

### Configurer
Au premier lancement, l'onglet **Réglages** s'ouvre :
- **Data center** : le même qu'à l'étape 1 (*Europe centrale* par défaut).
- **Access ID**, **Access Secret**, **UID** : ceux de l'étape 1.
- **Adresse du NAS** : l'adresse Tailscale `100.x.y.z` de l'étape 4.
- **Utilisateur / mot de passe go2rtc** : `maison` et le mot de passe choisi à l'étape 3.

Appuie sur **Enregistrer**. Ces réglages restent chiffrés sur le téléphone.

## En cas de problème

| Symptôme | Piste |
|---|---|
| « Tuya : sign invalid » | Access ID ou Secret mal recopié, ou mauvais data center. |
| « Tuya : permission deny » | API *IoT Core* absente du projet, ou période d'essai expirée (étape 1.7). |
| Aucune prise ni aucun volet | Mauvais UID, ou compte Smart Life pas lié au projet. |
| « NAS injoignable » | Tailscale désactivé sur le téléphone, ou mauvaise adresse. |
| « go2rtc refuse l'identifiant » | Mot de passe différent de celui de `go2rtc.yaml`. |
| « Flux indisponible » sur une caméra | Vérifie son adresse dans `go2rtc.yaml` et teste-la dans `http://IP_DU_NAS:1984`. |
| Le curseur du volet est inversé | Certains moteurs comptent à l'envers : utilise les boutons Monter et Baisser. |
