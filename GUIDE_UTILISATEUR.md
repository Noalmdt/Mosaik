# Guide utilisateur — Mosaïk

> Version de travail : 2026-11-30. Ce guide décrit l'application **telle que codée**, y compris les fonctions dont la validation sur téléphone est encore en attente. Aucune donnée n'est envoyée sur Internet pour la galerie, la reconnaissance faciale, l'analyse locale, la sauvegarde ou la migration.

## 1. Principes généraux

- **Tout reste sur l'appareil.** Mosaïk fonctionne sans compte, sans publicité et sans télémétrie.
- **Aucune suppression silencieuse.** Le coffre, la corbeille, la migration et l'analyse demandent toujours une action explicite.
- **Aucune suggestion imposée.** Les résultats de l'analyse locale sont des informations : l'application ne supprime ni ne modifie jamais un média à votre place.
- **Données séparées.** Les visages, les photos déjà analysées et les résultats de l'analyse locale sont stockés dans trois fichiers chiffrés distincts du coffre et de la galerie.

## 2. Première ouverture

1. Accordez l'accès aux photos et aux vidéos. Sur Android 13 et plus, deux autorisations distinctes sont demandées : images et vidéos.
2. Sur Android 9 et moins, l'accès au stockage est demandé ; l'écriture n'est demandée que sur les versions très anciennes.
3. Les coordonnées GPS ne sont consultées que si vous ouvrez le panneau d'informations d'une photo et que vous autorisez « Position ». Aucune position en direct n'est utilisée.
4. La galerie se remplit à partir de MediaStore. Les fichiers ne sont pas déplacés.

## 3. Galerie et visionneuse

- Les médias sont regroupés par jour. Une vignette propre affiche le contenu ; le menu « ⋮ » donne accès aux actions.
- Un appui long sélectionne plusieurs médias : coffrer, mettre à la corbeille, partager ou exporter une copie. La suppression définitive n'est jamais groupée sans confirmation.
- Un appui simple ouvre la visionneuse plein écran : balayage entre les médias, zoom par pincement, déplacement, commandes masquables au toucher, compteur et retour.
- Le bouton d'informations affiche les métadonnées EXIF disponibles, y compris les dimensions du fichier et, si présentes, les coordonnées GPS.
- Le partage ouvre le choisir système : Mosaïk n'envoie rien automatiquement. L'export crée une **copie** dans un dossier choisi via SAF ; l'original n'est jamais écrasé.

### Lecture vidéo

- Appuyez sur une vidéo ou sur « Lire » dans la visionneuse : le lecteur local s'ouvre, sans application externe.
- Les commandes Media3 affichent la progression et la lecture/pause. Les boutons « −10 s » et « +10 s » déplacent la lecture.
- « 1× » fait défiler les vitesses 1×, 1,25×, 1,5×, 2× puis 0,75×.
- « 🔊 » coupe ou rétablit le son du lecteur ; le volume général du téléphone reste géré par les boutons matériels.
- « ⛶ » masque ou affiche les barres système du téléphone.
- La position est mémorisée : après une rotation ou un retour depuis une autre application, la lecture reprend au même endroit.
- Si le format n'est pas décodable, un message explicite s'affiche. Aucun format n'est annoncé comme pris en charge sans test réel sur l'appareil.

## 4. Organisation

- **Recherche** : par nom, date ou dossier.
- **Favoris** : marqués avec l'étoile dans la visionneuse, conservés localement.
- **Albums** : par dossier et vues automatiques (vidéos, images, récents, etc.) accessibles depuis le menu Albums.
- **Éditeur** : rotation, symétrie, recadrage, filtres, annuler/rétablir. L'enregistrement crée une copie ; l'original reste intact.

## 5. Coffre et corbeille

- Le coffre est protégé par un code PIN et, si disponible, la biométrie. Son écran est masqué à la capture d'écran (`FLAG_SECURE`) et se verrouille automatiquement après inactivité.
- Déplacer un média vers le coffre chiffre d'abord une copie, puis demande la confirmation système avant de retirer l'original de la galerie.
- Restaurer un média vérifie son empreinte SHA-256 avant de le réintégrer.
- La corbeille fonctionne de la même façon : déplacement confirmé, restauration vérifiée, suppression définitive uniquement après une confirmation explicite.

## 6. Personnes et analyse locale

- La page **Personnes** regroupe les visages détectés localement. Elle n'est **pas** protégée par le PIN du coffre.
- L'analyse automatique est **désactivée par défaut**. Elle ne démarre que si vous l'activez dans les réglages, à l'ouverture de la page.
- Vous pouvez lancer une analyse manuelle, arrêter un passage en cours et nommer ou fusionner des personnes.
- L'écran **Analyse locale** propose trois familles d'informations : qualité (flou, exposition, contraste, cadrage), doublons (copies exactes et similaires) et tags simples calculés à partir des métadonnées déjà présentes.
- Choisissez une limite de 25, 50 ou 100 médias par passage. Les résultats partiels sont conservés. « Garder » et « Ignorer le groupe » restent des choix manuels.
- Les données d'analyse sont chiffrées dans `analysis_data.enc`, séparément des visages. Les supprimer n'efface aucun média.

## 7. Sauvegarde et migration

- **Sauvegarde locale** : choisissez un dossier via SAF, un mot de passe (jamais stocké) et les catégories à inclure via cases à cocher. Le conteneur est chiffré ; un manifeste vérifie l'intégrité de chaque fichier. Un mauvais mot de passe est refusé.
- **Migration vers un autre téléphone** : QR code, code de jumelage puis connexion TLS locale. Les médias, favoris, albums et données chiffrées peuvent être fusionnés sur le nouvel appareil sans supprimer ceux de l'ancien.
- Les catégories « Albums » et données d'analyse locales ont des limites documentées dans `DECISIONS_TECHNIQUES.md` : se référer à ce fichier pour savoir ce qui est déjà inclus dans une sauvegarde.

## 8. Réglages et aspects pratiques

- Thèmes : Système, Clair ou Sombre.
- Langue de l'interface : français.
- Aucune clé de signature release n'est produite : seuls des APK debug sont distribués pour l'instant.

## 9. Dépannage

| Symptôme | Action |
| --- | --- |
| La galerie est vide | Vérifier les autorisations Photos/Vidéos dans les réglages Android. |
| « Accès au dossier d'export expiré ou refusé » | Rouvrir un dossier via SAF depuis l'action concernée. |
| « Format vidéo non pris en charge » | Essayer un autre fichier ; l'inventaire des codecs n'est pas une garantie de décodage. |
| Position GPS absente | C'est normal si la photo ne contient pas de coordonnées EXIF. |
| Page Personnes sans visages | Lancer une analyse manuelle ; l'analyse automatique est désactivée par défaut. |
| Coffre inaccessible | Utiliser le PIN ou la biométrie configurés ; aucune récupération hors de l'appareil n'est possible. |

## 10. Limites connues

- Validation matérielle en attente pour les dernières corrections : lecture vidéo réelle, accessibilité TalkBack, mesures de performance et stabilité sur plusieurs jours.
- Migration entre deux appareils et USB OTG non vérifiés faute de matériel.
- Recherche sémantique et souvenirs automatiques non implémentés.
- Le projet est public sur GitHub (`Noalmdt/Mosaik`) ; les travaux des sessions 30 à 35 ont été publiés le 2026-11-30. Voir `PROCHAINES_ETAPES.md` pour l'état exact.
