# MaMusique

Lecteur Android de musique **100 % locale**, sans compte, sans publicité, sans serveur et sans télémétrie. MaMusique lit les fichiers audio présents sur le téléphone et sur la carte SD indexée par Android. L'APK final ne déclare ni `INTERNET` ni `ACCESS_NETWORK_STATE`.

## Fonctionnalités

- Scan automatique via `MediaStore`, avec observation des changements de la bibliothèque.
- Permission `READ_MEDIA_AUDIO` sur Android 13+ et `READ_EXTERNAL_STORAGE` sur Android 8–12L.
- Vues Titres, Artistes, Albums, Dossiers et Genres, avec recherche instantanée.
- Pochette extraite des tags avec `MediaMetadataRetriever`, repli sur la pochette MediaStore, cache mémoire et images sous-échantillonnées.
- Durée, bitrate estimé ou lu dans MediaStore et indication de qualité.
- Lecture Media3/ExoPlayer en arrière-plan avec `MediaSessionService`, notification et contrôles sur l'écran verrouillé.
- File d'attente, saut direct, aléatoire et répétition désactivée/file/titre.
- Mini-player avec balayage horizontal pour changer de titre.
- Vitesse de 0,50x à 2,00x et fondu de volume configurable de 0 à 10 secondes.
- Playlists Room : création, renommage, suppression, ajout et retrait de titres.
- Historique local, titres les plus joués et mix quotidien de 30 titres basé sur les 30 derniers jours.
- Égaliseur Android cinq bandes avec presets Rock, Pop, Jazz, Classique, Bass Boost, Voix et Électro.
- Minuterie d'arrêt 15/30/60 minutes ou à la fin du titre, gérée par le service.
- Material 3 avec système visuel Vibe : interface sombre violette, boutons arrondis, cartes bordées et typographie monospace pour les commandes.
- Thème sombre Vibe par défaut, thème clair/système et couleurs dynamiques Android 12+ facultatives, désactivées par défaut.
- Listes `LazyColumn` avec chargement progressif par groupes de 100 titres.
- Pause sur perte du focus audio (appel téléphonique) et sur débranchement des écouteurs.
- Passage au titre suivant lorsqu'un fichier est illisible, avec message d'erreur dans l'interface.

Formats pris en charge par la chaîne Media3 : MP3, FLAC, OGG/Vorbis, M4A/AAC, WAV et OPUS. Le décodage effectif dépend aussi des codecs du téléphone et de l'absence de protection DRM.

## Prérequis de compilation

- Android Studio Ladybug ou une version plus récente ;
- JDK 17 ;
- Android SDK Platform 35 et Build-Tools 35 ;
- aucun serveur, aucune clé API et aucun compte de développement pour une compilation debug.

Le projet utilise Kotlin 2.0.21, Jetpack Compose, Media3 1.5.1, Room 2.6.1, DataStore et Gradle 8.9. Les versions sont volontairement fixées dans `gradle/libs.versions.toml`.

## Compiler et installer sur un Oppo

### 1. Générer l'APK debug

Dans le dossier du projet :

```bash
./gradlew :app:assembleDebug
```

Sous Windows :

```powershell
gradlew.bat :app:assembleDebug
```

L'APK est généré ici :

```text
app/build/outputs/apk/debug/app-debug.apk
```

La variante debug porte l'identifiant `com.mamustique.debug` et est signée automatiquement avec le certificat debug d'Android Studio. Ne pas utiliser ce certificat pour une distribution publique.

### 2. Installer avec ADB

Sur le téléphone Oppo :

1. Ouvrir **Réglages → À propos de l'appareil**, puis toucher sept fois **Numéro de build** pour activer les options développeur. Le libellé peut varier selon ColorOS.
2. Dans **Réglages → Options pour les développeurs**, activer **Débogage USB**.
3. Connecter le téléphone à l'ordinateur et autoriser le débogage sur son écran.
4. Vérifier puis installer :

```bash
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Il est aussi possible de copier l'APK sur le téléphone et de l'ouvrir avec le gestionnaire de fichiers. Android demandera alors l'autorisation d'installer des applications depuis cette source.

### 3. Autoriser la musique

Au premier lancement :

- Android 13+ : autoriser **Musique et audio** (`READ_MEDIA_AUDIO`) ;
- Android 8 à 12L : autoriser **Stockage** (`READ_EXTERNAL_STORAGE`) ;
- autoriser les notifications pour afficher les contrôles persistants. Un refus des notifications ne bloque pas la lecture dans l'application.

Placer les fichiers dans **Musique**, dans un dossier audio partagé ou sur la carte SD, puis toucher l'icône d'actualisation dans **Bibliothèque**. Les fichiers doivent être indexés par MediaStore ; un dossier arbitraire non indexé n'est pas parcouru par SAF dans cette version.

## Générer un APK release signé

Créer une clé privée avec le JDK :

```bash
keytool -genkeypair -v \
  -keystore ma-musique-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias mamusique
```

Copier le modèle puis renseigner les valeurs réelles :

```bash
cp signing.properties.example signing.properties
```

```properties
storeFile=/chemin/absolu/ma-musique-release.jks
storePassword=VOTRE_MOT_DE_PASSE
keyAlias=mamusique
keyPassword=VOTRE_MOT_DE_PASSE
```

Compiler et vérifier :

```bash
./gradlew :app:assembleRelease
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

Sans `signing.properties`, Gradle produit `app-release-unsigned.apk`, qui n'est pas installable. Avec les quatre valeurs de signature, le fichier signé est `app-release.apk`.

`signing.properties`, les keystores et les APK sont exclus de Git. **Ne jamais committer les mots de passe ou la clé privée.** Conserver une copie sauvegardée du keystore : sa perte empêche de signer une mise à jour avec la même identité.

## Utilisation

- **Bibliothèque** : rechercher, changer de vue, lire une liste ou ouvrir le menu `⋮` d'un titre pour l'ajouter à une playlist.
- **Playlists** : gérer les playlists, consulter l'historique et les statistiques, lancer le **Mix quotidien**.
- **Lecteur** : pochette, progression, file, aléatoire, répétition, vitesse, égaliseur et minuterie.
- **Réglages** : thème, couleurs dynamiques, fondu, vitesse, égaliseur et nouveau scan.
- Dans le mini-player, balayer vers la gauche pour le titre suivant et vers la droite pour le précédent.

## Confidentialité et stockage

- Aucune permission `INTERNET` ou `ACCESS_NETWORK_STATE` dans l'APK final, aucun SDK publicitaire, aucun analyseur d'audience et aucun compte.
- Les métadonnées, playlists et écoutes sont dans `mamusique.db` (Room).
- Les préférences sont dans DataStore.
- Les sauvegardes cloud/transfert excluent la base et les préférences ; `allowBackup` est désactivé.
- La désinstallation de l'application efface ses playlists, son historique et ses réglages, mais jamais les fichiers musicaux.

## Cas particuliers et limites

| Situation | Comportement |
| --- | --- |
| Permission refusée | Écran explicite avec nouvelle demande ou ouverture des réglages Android. |
| Aucun fichier | État vide avec bouton de scan et explication. |
| Fichier corrompu | Erreur affichée et passage au titre suivant si possible. |
| Appel téléphonique | ExoPlayer demande le focus audio ; la lecture est pausée ou attenuée selon la politique système. Aucune permission téléphone n'est demandée. |
| Écouteurs débranchés | `setHandleAudioBecomingNoisy(true)` met la lecture en pause. |
| Carte SD | Les volumes externes indexés par MediaStore sont inclus ; l'indexation dépend d'Android/ColorOS. |
| Égaliseur | Les fréquences et la plage acceptées dépendent du moteur audio du téléphone. |
| Fondu enchaîné | Fondu de volume en fin puis en début de piste, pas un chevauchement de deux décodeurs. |

Le détail des flux et des choix techniques est dans [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). Une checklist de validation sur téléphone est disponible dans [docs/MANUAL_TEST.md](docs/MANUAL_TEST.md).

## Vérification

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

Les tests unitaires couvrent le générateur de mix, les formats de durée/bitrate/vitesse, les labels de qualité, la contrainte des cinq bandes et la palette Vibe sombre activée par défaut. Les tests instrumentés sur appareil restent nécessaires pour valider MediaStore, la notification, le focus audio, l'égaliseur et le rendu visuel sur le modèle Oppo utilisé.

Dernière validation de la version 1.1.0 avec JDK 17 et SDK 35 : **10 tests réussis**, `lintDebug` avec **0 erreur**, `assembleDebug` et `assembleRelease` réussis. L'APK debug `versionCode 2` a été vérifié avec `apksigner` et `aapt` : `minSdk 26`, `targetSdk 35`, signature debug valide et aucune permission `INTERNET`/`ACCESS_NETWORK_STATE`. Les 48 avertissements lint restants concernent les versions de dépendances épinglées, deux ressources de notification non utilisées et l'export requis par Media3 pour les contrôleurs système.
