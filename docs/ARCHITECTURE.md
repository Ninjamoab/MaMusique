# Architecture de MaMusique

## Principes

MaMusique est une application Android monomodule, hors-ligne, organisée en couches :

```text
UI Compose
   │ état immuable et événements
   ▼
AppViewModel
   ├── MusicRepository ── Room ── playlists / historique / métadonnées
   ├── SettingsRepository ── DataStore ── thème / audio / égaliseur
   └── PlayerConnection ── MediaController
                              │
                              ▼
                         MusicService
                              ├── ExoPlayer
                              ├── MediaSession
                              ├── notification / écran verrouillé
                              ├── égaliseur / fondu / minuterie
                              └── focus audio / gestion des erreurs
```

Le service et l'interface partagent le même processus et le même `AppContainer`, mais l'interface ne possède pas ExoPlayer. Fermer ou faire pivoter l'activité ne coupe donc pas la lecture.

## Arborescence

| Package | Responsabilité |
| --- | --- |
| `data/model` | Modèles immuables `Track`, `Playlist`, `AppSettings`, `PlayerUiState`. |
| `data/local` | Entités Room, DAO, base et mappers. |
| `data/repository` | Scan MediaStore, pochettes, préférences et opérations métier. |
| `player` | Service Media3, connexion contrôleur, mapping MediaItem, fondu, égaliseur et sommeil. |
| `ui` | ViewModel, navigation et état global de l'écran. |
| `ui/screens` | Bibliothèque, playlists, lecteur, réglages et permission. |
| `ui/components` | Composants Vibe réutilisables, pochettes, lignes de titres, listes paginées et mini-player. |
| `ui/theme` | Palette Vibe sombre/claire, formes, typographie Material 3 et couleurs dynamiques facultatives. |
| `util` | Formatage et génération déterministe du mix quotidien. |

## Bibliothèque et permissions

`MusicScanner` interroge `MediaStore.Audio.Media` sur le volume externe. Sur Android 10+, `MediaStore.VOLUME_EXTERNAL` couvre les volumes partagés internes et externes visibles par Android. Sur Android 8–9, `EXTERNAL_CONTENT_URI` est utilisé.

Le scan lit :

- identifiant et URI `content://` ;
- titre, artiste, album et numéro de piste ;
- durée, MIME type, taille et date d'ajout ;
- bitrate lorsque le fournisseur l'expose, sinon estimation `taille × 8 / durée` ;
- `RELATIVE_PATH` sur Android 10+, repli sur le chemin parent avant Android 10 ;
- genres via `MediaStore.Audio.Genres` et leurs membres.

Les métadonnées sont replacées dans Room dans une transaction. Les tables de playlists et d'historique n'ont pas de clé étrangère vers le cache des pistes : un rescan ne supprime donc pas les préférences utilisateur. Les titres supprimés du téléphone disparaissent simplement des vues jointes.

Un `ContentObserver` déclenche un nouveau scan après 750 ms sans changement. Un `Mutex` empêche deux scans simultanés.

| Version | Permission audio | Notification |
| --- | --- | --- |
| Android 8–12L | `READ_EXTERNAL_STORAGE` | Pas de permission runtime |
| Android 13–15 | `READ_MEDIA_AUDIO` | `POST_NOTIFICATIONS` demandée séparément dans le même dialogue système |

Le refus de notification ne bloque pas la bibliothèque. Le refus audio affiche un écran dédié avec accès aux réglages système.

## Room

Version 1 de `mamusique.db` :

- `tracks` : cache des métadonnées MediaStore ;
- `playlists` : identifiant, nom et dates ;
- `playlist_tracks` : clé primaire `(playlistId, trackId)`, position et date d'ajout ; suppression en cascade avec la playlist ;
- `play_history` : identifiant de piste, timestamp et durée écoutée, avec index sur piste et date.

Les flux Room alimentent directement les StateFlow du ViewModel. Les requêtes « plus joués » utilisent `COUNT(*)` et `MAX(playedAt)`. Le mix quotidien lit les compteurs des 30 derniers jours, puis utilise une graine dérivée de la date locale pour produire une sélection reproductible dans la même journée.

Les schémas Room exportés sont conservés dans `app/schemas` pour préparer les migrations futures.

## Lecture Media3

`MusicService` hérite de `MediaSessionService`. Il crée :

- un `ExoPlayer` avec attributs `USAGE_MEDIA` et `AUDIO_CONTENT_TYPE_MUSIC` ;
- la gestion automatique du focus audio ;
- `setHandleAudioBecomingNoisy(true)` pour les écouteurs ;
- un wake mode local pour continuer écran éteint ;
- une `MediaSession` avec `PendingIntent` vers `MainActivity`.

`PlayerConnection` utilise `MediaController.Builder.buildAsync()`. Il expose un `StateFlow<PlayerUiState>` et transforme les `MediaItem` en modèles UI. Les commandes sont envoyées à la session : play/pause, prochain/précédent, position, file, shuffle, repeat et vitesse.

Les métadonnées `MediaMetadata` contiennent titre, artiste, album, numéro de piste et URI de pochette pour la notification et l'écran verrouillé. Le service est exporté conformément à la documentation Media3 afin que les contrôleurs système puissent s'y connecter.

### Erreurs et interruptions

- `onPlayerError` passe à l'index suivant, prépare et lance ce titre ; à la fin de la file, il met en pause.
- La perte de focus audio est déléguée à ExoPlayer, qui pause ou baisse le volume selon le type de perte. Cela couvre les appels sans demander `READ_PHONE_STATE`.
- Le débranchement des écouteurs est géré par le mode « becoming noisy ».
- L'historique est enregistré dans le service lors des transitions, même si aucune activité n'est visible.

### Fondu

`CrossfadeController` échantillonne la position toutes les 50 ms lorsque l'effet est actif. Il réduit le volume pendant les dernières millisecondes, puis remonte le volume au changement de piste. Il s'agit d'un fondu de sortie/entrée sur un seul ExoPlayer, **pas d'un crossfade avec chevauchement de deux décodeurs**.

### Minuterie

`SleepTimerController` appartient au service. Une minuterie temporisée utilise un `Handler` ; le mode fin de titre intercepte `DISCONTINUITY_REASON_AUTO_TRANSITION`, remet la position sur l'ancien titre et met en pause. L'interface possède seulement un miroir du compte à rebours.

### Égaliseur

`EqualizerController` attache `android.media.audiofx.Equalizer` à l'`audioSessionId` d'ExoPlayer. Les cinq valeurs UI en dB sont converties en millibels et bornées à `bandLevelRange`. Les presets et niveaux sont persistés dans DataStore et réappliqués au démarrage du service. Un moteur audio qui expose moins de cinq bandes ne reçoit que les bandes disponibles.

## Performance

- `LazyColumn` et clés stables pour les listes.
- Chargement initial de 100 lignes, puis +100 à l'approche de la fin.
- Recherche en mémoire sur les métadonnées déjà chargées.
- Pochettes décodées sur `Dispatchers.IO`, sous-échantillonnées et limitées par un `LruCache` à environ un huitième du tas (borné entre 1 et 32 Mio).
- Scans et transactions Room hors du thread principal.
- Position du lecteur rafraîchie deux fois par seconde, sans recomposition de toute la bibliothèque.

Ces choix ciblent les bibliothèques de 5 000 titres et plus, mais un benchmark sur l'appareil reste nécessaire pour valider la fluidité réelle.

## Confidentialité

Le manifeste retire `android.permission.INTERNET` et `android.permission.ACCESS_NETWORK_STATE`, y compris celle ajoutée transitivement par Media3. Il n'y a ni client réseau, ni compte, ni analytics, ni publicité. L'affichage des pochettes utilise uniquement le chargeur local `MediaMetadataRetriever`/MediaStore, jamais une URL distante.
