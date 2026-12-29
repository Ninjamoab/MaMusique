# Checklist de validation sur téléphone

Ces tests nécessitent un appareil physique ou un émulateur avec fichiers audio. Ils ne sont pas remplacés par la compilation et les tests JVM.

## Installation et permissions

- [ ] Installer l'APK debug sur Android 8, 13 et 15 si possible.
- [ ] Refuser la permission audio : l'écran de permission reste utilisable.
- [ ] Accorder la permission depuis les réglages Android puis revenir : le scan démarre.
- [ ] Refuser les notifications : la lecture dans l'app fonctionne ; les accepter ensuite fait apparaître les contrôles.
- [ ] Scanner un dossier sans audio : l'état vide et le bouton de scan sont visibles.

## Bibliothèque

- [ ] Ajouter MP3, FLAC, OGG, M4A/AAC, WAV et OPUS dans Musique.
- [ ] Vérifier titres, artistes, albums, dossiers et genres.
- [ ] Vérifier pochettes ID3, pochettes absentes, durées et bitrates.
- [ ] Recherche par titre, artiste, album, genre et dossier.
- [ ] Ajouter des fichiers pendant que l'app est ouverte : l'observer met la bibliothèque à jour.
- [ ] Répéter sur une carte SD et sur le stockage interne.
- [ ] Avec une bibliothèque de 5 000 titres, faire défiler rapidement et vérifier le chargement progressif.

## Lecture

- [ ] Lire un titre, verrouiller l'écran et utiliser play/pause/suivant/précédent.
- [ ] Vérifier pochette et métadonnées dans la notification et sur l'écran verrouillé.
- [ ] Fermer l'activité par un balayage dans les applications récentes : la lecture doit continuer.
- [ ] Tester la file, le saut direct, l'aléatoire et les trois modes de répétition.
- [ ] Balayer le mini-player dans les deux sens.
- [ ] Tester toutes les vitesses et la persistance après redémarrage.
- [ ] Tester le fondu à 0, 3 et 10 secondes.
- [ ] Lire un fichier volontairement corrompu au milieu d'une file : le suivant doit démarrer.
- [ ] Recevoir un appel : la lecture doit se pause ou s'atténuer selon Android.
- [ ] Débrancher les écouteurs pendant la lecture : pause automatique.

## Playlists et statistiques

- [ ] Créer, renommer et supprimer une playlist.
- [ ] Ajouter le même titre deux fois : le second ajout est refusé sans doublon.
- [ ] Ajouter depuis chacune des vues de bibliothèque.
- [ ] Retirer un titre sans supprimer le fichier.
- [ ] Redémarrer le téléphone : playlists et historique sont conservés.
- [ ] Vérifier historique, classement des plus joués et effacement de l'historique.
- [ ] Lancer deux fois le mix le même jour : la sélection est reproductible.

## Égaliseur et sommeil

- [ ] Appliquer chaque preset et modifier une bande.
- [ ] Redémarrer le service : les réglages sont réappliqués.
- [ ] Tester sur le modèle Oppo cible les bandes réellement modifiables.
- [ ] Tester 15 minutes avec une valeur raccourcie en développement, puis 30/60 minutes sur appareil.
- [ ] Tester « fin du titre » : le titre suivant ne doit pas démarrer.
- [ ] Fermer l'interface après avoir armé la minuterie : le service doit toujours l'honorer.

## Thème et accessibilité

- [ ] Vérifier la palette Vibe sombre par défaut, puis les thèmes clair et système.
- [ ] Vérifier que les titres des en-têtes ne sont pas tronqués sur un petit écran.
- [ ] Faire défiler tout l'écran Lecteur, des contrôles jusqu'au dernier titre de la file.
- [ ] Couleurs dynamiques sur Android 12+ et repli sur Android 8–11.
- [ ] Rotation, changement de langue et grands affichages.
- [ ] TalkBack sur les boutons play/pause, suivant, précédent et menus des titres.
- [ ] Vérifier le contraste des textes secondaires et la taille des zones tactiles.
