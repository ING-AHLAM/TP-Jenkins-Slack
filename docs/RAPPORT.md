# Rapport — TP Jenkins : Intégration Slack

**Étudiante :** Ahlam Chiekhane
**Branche :** `SlackPipeLine-AhlamChiekhane`
**Dépôt :** https://github.com/ING-AHLAM/TP-Jenkins-Slack

---

## 1. Introduction

L'objectif de ce TP est d'intégrer **Slack** à un pipeline d'intégration continue
**Jenkins** afin d'informer automatiquement les développeurs du résultat de chaque
construction. Le pipeline s'exécute dans un agent Docker Maven, construit une petite
application Java, publie les tests et les artefacts, puis envoie une notification
structurée (couleur, champs, lien) dans un canal Slack via un *Incoming Webhook*.

## 2. Environnement technique

| Composant | Détail |
|---|---|
| Machine hôte | Windows 11 + Docker Desktop |
| Jenkins | Conteneur `myjenkins` — `jenkins/jenkins:2.528.2-jdk21`, port `8080` |
| Plugins ajoutés | *Slack Notification* (`slack 795.v4b_9705b_e6d47`) |
| Agent de build | Image Docker `maven:3.9.9-eclipse-temurin-21` (Java 21, Maven 3.9.9, git, curl) |
| Projet | `ma.ensi:tp-jenkins-slack:1.0.0` — Java 21, JUnit 5.10.2 |
| Messagerie | Slack — Incoming Webhook stocké dans le credential Jenkins `slack-webhook-url` |

## 3. Démarche

### 3.1 Préparation de Slack

1. Création d'une application Slack « Jenkins CI ».
2. Activation du composant **Incoming Webhooks**.
3. Génération d'un webhook associé au canal `#jenkins-ci`.
4. Stockage de l'URL dans Jenkins comme credential de type *Secret text* (`slack-webhook-url`).

### 3.2 Préparation du projet

Le dépôt contient une application Maven minimale (`App.java`) avec 5 tests unitaires
JUnit 5 (`AppTest.java`) et un `pom.xml` configurant Java 21, Surefire et le plugin JAR
avec `Main-Class`.

### 3.3 Le Jenkinsfile

Le pipeline est découpé en 4 étapes et utilise un bloc `post` :

| Étape | Commande / action | Résultat |
|---|---|---|
| **Checkout** | `checkout scm` + affichage du dernier commit | Code de la branche `SlackPipeLine-AhlamChiekhane` |
| **Build** | `mvn -B -ntp clean compile` | Classes compilées dans `target/classes` |
| **Test** | `mvn -B -ntp test` + `junit` | 5 tests verts, rapport publié |
| **Package** | `mvn -B -ntp package -DskipTests`, `archiveArtifacts`, `java -jar` | JAR `target/tp-jenkins-slack.jar` archivé |

Le bloc `post` appelle la fonction `notifySlack(...)` :

- `success` → couleur `good` (vert)
- `failure` → couleur `danger` (rouge)
- `unstable` → couleur `warning` (orange)
- `aborted` → gris

La notification est construite en JSON (texte + pièce jointe avec champs *Projet*,
*Build*, *Branche*, *Durée* et lien *Ouvrir le build*) puis envoyée par `curl` vers
l'URL du webhook lue depuis le credential. Un `catchError` garantit qu'un problème
Slack ne fait pas échouer un build pourtant réussi.

## 4. Difficultés rencontrées et solutions

| Difficulté | Solution |
|---|---|
| Le plugin Slack récent (v795) fonctionne avec un **bot token** (`xoxb-…`) et non plus avec les webhooks historiques | Utilisation d'un **Incoming Webhook** appelé par `curl` depuis le pipeline, avec l'URL protégée dans un credential Jenkins |
| Le conteneur Jenkins n'avait pas le plugin Slack | Installation du plugin via l'API Jenkins (`/pluginManager/installNecessaryPlugins`) puis redémarrage |
| L'URL du webhook ne doit pas apparaître dans le code | `withCredentials([string(...)])` + masquage automatique dans les logs |
| Le port du conteneur Jenkins a changé après redémarrage | Vérification avec `docker ps` et mise à jour de l'URL Jenkins (`http://localhost:8080/`) |

## 5. Résultats et captures

> Les captures ci-dessous sont également disponibles dans `docs/screenshots/`
> et intégrées dans le `README.md`.

### 5.1 Credential Slack dans Jenkins
![Credential](screenshots/01-credential-slack.png)

### 5.2 Stage View — pipeline réussi
![Stage View](screenshots/02-stage-view.png)

### 5.3 Console Output
![Console](screenshots/03-console-success.png)

### 5.4 Tests JUnit
![Tests](screenshots/04-tests-junit.png)

### 5.5 Notification Slack — succès
![Slack succès](screenshots/07-slack-success.png)

### 5.6 Le paramètre `SIMULATE_FAILURE` (capture `06-parametres.png`)

### 5.7 Notification Slack — succès
![Slack succès](screenshots/07-slack-success.png)

### 5.8 Notification Slack — échec
![Slack échec](screenshots/08-slack-failure.png)

### 5.9 Console du build en échec simulé
![Console échec](screenshots/09-console-failure.png)

## 6. Conclusion

Le pipeline répond aux exigences du TP : il compile et teste le projet sans erreur,
publie les artefacts et informe automatiquement l'équipe sur Slack du succès ou de
l'échec de chaque build. L'approche par *Incoming Webhook* + credential Jenkins est
simple, sécurisée et facilement transposable à d'autres projets.
