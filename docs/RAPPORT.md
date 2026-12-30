# Rapport — TP Jenkins : Intégration Slack

**Étudiante :** Ahlam Cheikhane
**Branche :** `SlackPipeLine-AhlamCheikhane`
**Dépôt :** https://github.com/ING-AHLAM/TP-Jenkins-Slack

---

## 1. Introduction

L'objectif de ce TP est d'intégrer **Slack** à un pipeline d'intégration continue
**Jenkins** afin d'informer automatiquement les développeurs du résultat de chaque
construction. Le pipeline s'exécute dans un agent Docker Maven, construit une petite
application Java, publie les tests et les artefacts, puis envoie une notification
colorée (succès / échec / instable / annulé) dans un canal Slack grâce au plugin
**Slack Notification** (`slackSend`) et à une application Slack de type bot.

## 2. Environnement technique

| Composant | Détail |
|---|---|
| Machine hôte | Windows 11 + Docker Desktop |
| Jenkins | Conteneur `myjenkins` — `jenkins/jenkins:2.528.2-jdk21`, port `8080` |
| Plugins ajoutés | *Slack Notification* (`slack 795.v4b_9705b_e6d47`) |
| Agent de build | Image Docker `maven:3.9.9-eclipse-temurin-21` (Java 21, Maven 3.9.9, git, curl) |
| Projet | `ma.ensi:tp-jenkins-slack:1.0.0` — Java 21, JUnit 5.10.2 |
| Messagerie | Slack — application « Jenkins CI » (bot token `xoxb-…`, scope `chat:write`), canal `devops` |

## 3. Démarche

### 3.1 Préparation de Slack

1. Création d'une application Slack « Jenkins CI » (https://api.slack.com/apps).
2. Ajout du scope bot `chat:write` dans **OAuth & Permissions**.
3. Installation de l'application dans le workspace, puis copie du **Bot User OAuth Token** (`xoxb-…`).
4. Invitation du bot dans le canal cible : `/invite @Jenkins CI`.
5. Ajout du token dans Jenkins comme credential de type *Secret text* (description `Slack`).
6. Configuration globale dans **Manage Jenkins → System → Slack** : credential du bot,
   canal par défaut `devops`.

### 3.2 Préparation du projet

Le dépôt contient une application Maven minimale (`App.java`) avec 5 tests unitaires
JUnit 5 (`AppTest.java`) et un `pom.xml` configurant Java 21, Surefire et le plugin JAR
avec `Main-Class`.

### 3.3 Le Jenkinsfile

Le pipeline est découpé en 4 étapes et utilise un bloc `post` :

| Étape | Commande / action | Résultat |
|---|---|---|
| **Checkout** | `checkout scm` + affichage du dernier commit | Code de la branche `SlackPipeLine-AhlamCheikhane` |
| **Build** | `mvn -B -ntp clean compile` | Classes compilées dans `target/classes` |
| **Test** | `mvn -B -ntp test` + `junit` | 5 tests verts, rapport publié |
| **Package** | `mvn -B -ntp package -DskipTests`, `archiveArtifacts`, `java -jar` | JAR `target/tp-jenkins-slack.jar` archivé |

Le bloc `post` appelle la fonction `notifySlack(...)` :

- `success` → couleur `good` (vert)
- `failure` → couleur `danger` (rouge)
- `unstable` → couleur `warning` (orange)
- `aborted` → gris

La notification est envoyée avec l'étape `slackSend` du plugin, qui lit le token du bot
et le canal par défaut dans la configuration globale de Jenkins. Le message contient le
statut, le nom du job, le numéro de build, la branche, la durée et un lien vers le build.
Un `catchError` garantit qu'un problème Slack ne fait pas échouer un build pourtant réussi.

Un paramètre booléen `SIMULATE_FAILURE` permet de provoquer volontairement un échec à
l'étape **Test** pour démontrer la notification rouge sans modifier le code.

## 4. Difficultés rencontrées et solutions

| Difficulté | Solution |
|---|---|
| Le conteneur Jenkins n'avait pas le plugin Slack | Installation du plugin via l'API Jenkins (`/pluginManager/installNecessaryPlugins`) puis redémarrage du conteneur |
| Le plugin Slack 795 fonctionne avec un **bot token** (`xoxb-…`) et non avec un simple webhook | Création d'une application Slack avec le scope `chat:write`, invitation du bot dans le canal et configuration du token dans Jenkins |
| Le checkout Git depuis un dépôt local `file://` est bloqué par le plugin Git | Le job pointe directement sur le dépôt GitHub de la branche `SlackPipeLine-AhlamCheikhane` |
| Le port du conteneur Jenkins a changé après redémarrage | Vérification avec `docker ps` et mise à jour de l'URL Jenkins (`http://localhost:8080/`) |
| Un échec de notification ne doit pas masquer le résultat du build | `catchError` autour de `slackSend` + `failOnError: false` |

## 5. Résultats et captures

> Les captures ci-dessous sont également disponibles dans `docs/screenshots/`
> et intégrées dans le `README.md`.

### 5.1 Configuration Slack dans Jenkins (credential + configuration globale)
![Credential](screenshots/01-credential-slack.png)

### 5.2 Stage View — pipeline réussi
![Stage View](screenshots/02-stage-view.png)

### 5.3 Console Output — build réussi
![Console](screenshots/03-console-success.png)

### 5.4 Tests JUnit
![Tests](screenshots/04-tests-junit.png)

### 5.5 Artefact JAR archivé
![Artefacts](screenshots/05-artifacts.png)

### 5.6 Le paramètre `SIMULATE_FAILURE`
![Paramètres](screenshots/06-parametres.png)

### 5.7 Notifications Slack (succès et échec)
Les notifications ont été reçues dans le canal `#devops` (build #10 : message vert `good` ;
build #11 avec `SIMULATE_FAILURE=true` : message rouge `danger`).
Captures à ajouter depuis Slack : `docs/screenshots/07-slack-success.png` et
`docs/screenshots/08-slack-failure.png`.

### 5.9 Console du build en échec simulé
![Console échec](screenshots/09-console-failure.png)

## 6. Conclusion

Le pipeline répond aux exigences du TP : il compile et teste le projet sans erreur,
publie les artefacts et informe automatiquement l'équipe sur Slack du succès ou de
l'échec de chaque build. L'approche par application Slack (bot token) et plugin
*Slack Notification* est simple, sécurisée (le token reste dans Jenkins) et facilement
transposable à d'autres projets.
