# Clé de signature release — préparation locale

> Décision retenue : signer l'APK avec une clé locale créée et conservée par l'auteur, hors du dépôt. Aucune clé n'a encore été générée et aucun mot de passe n'est écrit dans ce dépôt.

## État

- Le dossier `release/` est prévu pour accueillir le keystore.
- `.gitignore` exclut déjà `*.jks`, `*.keystore`, `keystore.properties`, `signing.properties`, `secrets.properties` et `.env` : la clé ne peut donc pas être versionnée par erreur.
- Aucun secret, aucun média personnel et aucune donnée faciale réelle ne doivent être ajoutés au dépôt.

## Générer la clé

Depuis la racine du dépôt (`<chemin-du-projet>`), avec un JDK 17 configuré dans `JAVA_HOME` :

```powershell
& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair `
  -alias mosaik `
  -keyalg RSA `
  -keysize 2048 `
  -validity 10000 `
  -keystore release\mosaik-release.jks `
  -storetype JKS
```

`keytool` demandera :

1. le **mot de passe du keystore** (choisi par l'auteur, conservé hors du dépôt) ;
2. le mot de passe de la clé (le même peut être utilisé) ;
3. les informations d'identité (nom, organisation, ville, pays).

Vérification après génération :

```powershell
& "$env:JAVA_HOME\bin\keytool.exe" -list -v -keystore release\mosaik-release.jks -alias mosaik
```

## Ce qui reste à faire après la génération

1. Ajouter le bloc `signingConfigs` dans `app/build.gradle.kts` **sans écrire le mot de passe en clair** dans le fichier : le lire depuis une variable d'environnement ou un fichier local ignoré.
2. Compiler un APK signé : `.\gradlew.bat assembleRelease --no-daemon`.
3. Vérifier la signature avec `apksigner verify --verbose app\build\outputs\apk\release\app-release.apk` (outil dans `$env:ANDROID_HOME\build-tools\35.0.0`).
4. Ne publier le dépôt sur GitHub qu'après accord explicite, fourniture de l'adresse et des accès, et contrôle final de l'absence de secrets.

## Rappel

Le mot de passe de cette clé est distinct du mot de passe que l'utilisateur choisit pour ses sauvegardes locales (`MOSAIKB1` est l'en-tête du format de conteneur, pas un mot de passe).
Le mot de passe de sauvegarde n'est jamais stocké par l'application ; le mot de passe de signature reste entre les mains de l'auteur.
