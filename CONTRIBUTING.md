# Contribuer à Mosaïk

Merci de votre intérêt. La langue principale du projet est le français.

## Avant de commencer

- Lire [README.md](README.md), [CONTEXTE_PROJET.md](CONTEXTE_PROJET.md) et [ETAT_ACTUEL.md](ETAT_ACTUEL.md) pour distinguer ce qui est prévu, codé, testé et validé.
- Respecter la règle du projet : ne jamais présenter comme terminée une fonctionnalité qui n'a pas été réellement exécutée et vérifiée.

## Environnement

- JDK 17, Android SDK API 35, Gradle wrapper fourni.
- Ne jamais versionner `local.properties`, de clé (`.jks`, `.keystore`), de mot de passe, de jeton, de média personnel ni de donnée faciale réelle. Le fichier `.gitignore` couvre déjà ces cas.
- La clé de signature release reste hors du dépôt ; voir `release\README.md`.

## Compiler et tester

```powershell
# Windows
.\gradlew.bat assembleDebug testDebugUnitTest --no-daemon
# Linux / macOS
./gradlew assembleDebug testDebugUnitTest --no-daemon
```

Ajouter un test JVM pour toute règle métier nouvelle ou corrigée. La suite doit rester verte ; le nombre courant de tests est indiqué dans `ETAT_ACTUEL.md`.

## Style

- Kotlin idiomatique, Jetpack Compose pour l'interface.
- Nommage et organisation en packages par couche (`data`, `domain`, `feature`, `navigation`, `ui`).
- Préserver le format des fichiers chiffrés existants (`face_data.enc` version 1) ; toute évolution doit rester rétrocompatible.
- Aucune nouvelle permission, aucun accès réseau externe, aucune télémétrie sans discussion préalable.

## Proposer une modification

1. Créer une issue ou commenter l'issue existante avant un changement important.
2. Travailler sur une branche dédiée, avec des commits clairs en français.
3. Mettre à jour les documents de suivi concernés, notamment `JOURNAL_DEVELOPPEMENT.md` et `ETAT_ACTUEL.md`.
4. Ouvrir une pull request en décrivant les tests réellement exécutés et les limites restantes.

## Signalements

- Bug ou demande de fonctionnalité : modèles dans `.github\ISSUE_TEMPLATE\`.
- Vulnérabilité : uniquement via le signalement privé décrit dans [SECURITY.md](SECURITY.md).

En participant, vous acceptez le [Code de conduite](CODE_OF_CONDUCT.md). Le code du projet est sous Apache License 2.0 ; voir [NOTICE](NOTICE) et [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
