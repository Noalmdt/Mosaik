# Sécurité — Mosaïk

## Versions prises en charge

| Version | Statut |
| --- | --- |
| 0.1.x (développement) | Correctifs de sécurité appliqués sur la branche principale |
| Versions release signées | Aucune pour l'instant |

Le projet n'a pas encore de version stable publiée. Les APK debug ne doivent pas être distribués comme une version de production.

## Signaler une vulnérabilité

**Ne créez pas d'issue publique pour une vulnérabilité.**

Utilisez le formulaire privé **Security → Report a vulnerability** du dépôt GitHub. Ce formulaire doit être activé dans les paramètres du dépôt avant la publication ; s'il est indisponible, utilisez le moyen de contact privé indiqué sur le profil GitHub du mainteneur. Aucune adresse e-mail personnelle n'est publiée dans ce dépôt, et aucun signalement ne doit contenir de photo ni de donnée personnelle réelle.

Merci d'inclure :

- la version de Mosaïk et la version d'Android ;
- le modèle d'appareil ;
- les étapes de reproduction ;
- l'impact attendu (données concernées, périmètre) ;
- si possible, une preuve sans donnée personnelle réelle.

## Périmètre

Sont notamment concernés : le chiffrement du coffre et des index, la phrase secrète de la base SQLCipher, les permissions Android, le canal TLS de migration locale, le conteneur de sauvegarde et le traitement des visages.

Sont hors périmètre : les vulnérabilités du système d'exploitation non modifié, des applications tierces et des services en ligne non utilisés par Mosaïk.

## Réponse

Les signalements sont examinés au mieux des disponibilités du projet ; aucun délai de réponse contractuel n'est promis. Un correctif est privilégié avant toute communication publique détaillée. La politique de confidentialité est décrite dans [PRIVACY.md](PRIVACY.md).
