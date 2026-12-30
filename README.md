# TP Jenkins — Intégration Slack

> Pipeline CI/CD Jenkins qui compile, teste et package une application Java/Maven,
> puis notifie le résultat de la construction dans un canal Slack.

- **Étudiante :** Ahlam Cheikhane
- **Branche :** `SlackPipeLine-AhlamCheikhane`
- **Dépôt :** https://github.com/ING-AHLAM/TP-Jenkins-Slack

---

## 1. Objectif du TP

Mettre en place une chaîne d'intégration continue avec Jenkins qui :

1. récupère le code source depuis GitHub (branche dédiée) ;
2. compile le projet Maven (`mvn clean compile`) ;
3. exécute les tests unitaires JUnit 5 (`mvn test`) et publie le rapport de tests ;
4. package l'application en JAR (`mvn package`) et l'archive comme artefact Jenkins ;
5. envoie une notification Slack (succès, échec, instable ou annulé) contenant
   le nom du job, le numéro de build, la branche, la durée et le lien vers le build.

---

## 2. Architecture

```text
┌──────────────────┐   git clone    ┌──────────────────────────────┐
│  GitHub           │ ─────────────▶ │  Jenkins (conteneur Docker)  │
│  SlackPipeLine-…  │                │  job : TP-Jenkins-Slack     │
└──────────────────┘                │  agent : maven:3.9.9-eclipse-│
                                    │          temurin-21 (Docker) │
                                    └──────────────┬───────────────┘
                                                   │ 1. compile
                                                   │ 2. test (JUnit)
                                                   │ 3. package (JAR)
                                                   │ 4. slackSend() → Slack Web API
                                                   ▼
                                    ┌──────────────────────────────┐
                                    │  Slack — canal #devops       │
                                    │  (application « Jenkins CI »)│
                                    └──────────────────────────────┘
```

### Arborescence du dépôt

```text
TP-Jenkins-Slack/
├── Jenkinsfile              # Pipeline déclaratif (Checkout, Build, Test, Package, Notify)
├── pom.xml                  # Projet Maven (Java 21, JUnit 5)
├── src/
│   ├── main/java/ma/ensi/slacktp/App.java
│   └── test/java/ma/ensi/slacktp/AppTest.java
├── docs/
│   ├── screenshots/         # Captures d'exécution du pipeline
│   └── RAPPORT.md           # Petit rapport du TP
├── .gitignore
└── README.md
```

---

## 3. Prérequis

| Outil | Version / remarque |
|---|---|
| Docker | Conteneur Jenkins `myjenkins` (`jenkins/jenkins:2.528.2-jdk21`) |
| Jenkins | 2.528.2 — plugins *Docker Pipeline*, *JUnit*, *Timestamper*, *Slack Notification* |
| Image agent | `maven:3.9.9-eclipse-temurin-21` |
| Compte Slack | Un workspace + une application Slack « Jenkins CI » (bot avec le scope `chat:write`) |

---

## 4. Configuration Slack

1. Créer une application Slack sur https://api.slack.com/apps → **Create New App** → *From scratch*
   (nom : `Jenkins CI`, workspace du TP).
2. **OAuth & Permissions** → *Bot Token Scopes* → ajouter `chat:write`.
3. **Install App** → *Install to Workspace* → autoriser → copier le **Bot User OAuth Token**
   (`xoxb-...`).
4. Dans Slack, inviter le bot dans le canal cible : `/invite @Jenkins CI`.
5. Dans Jenkins : **Manage Jenkins → Credentials → System → Global credentials → Add Credentials**
   - Kind : **Secret text**
   - Secret : le Bot User OAuth Token `xoxb-...`
   - ID / Description : `Slack`
6. Dans Jenkins : **Manage Jenkins → System → Slack**
   - Credential : sélectionner le credential créé à l'étape 5
   - Default channel / member id : `devops`
   - Workspace : sous-domaine du workspace (ex. `mon-workspace` pour `mon-workspace.slack.com`)

Le token reste stocké (chiffré) dans Jenkins : il n'apparaît jamais dans le Jenkinsfile
ni dans les logs. Le pipeline utilise l'étape `slackSend` du plugin *Slack Notification*,
qui lit cette configuration globale.

---

## 5. Pipeline Jenkins

```groovy
pipeline {
    agent { docker { image 'maven:3.9.9-eclipse-temurin-21' ; args '-v $HOME/.m2:/root/.m2' } }
    stages {
        stage('Checkout') { ... }
        stage('Build')    { sh 'mvn -B -ntp clean compile' }
        stage('Test')     { sh 'mvn -B -ntp test' ; junit 'target/surefire-reports/TEST-*.xml' }
        stage('Package')  { sh 'mvn -B -ntp package -DskipTests' ; archiveArtifacts 'target/*.jar' }
    }
    post {
        success { notifySlack('SUCCESS', 'good',    ':white_check_mark:') }
        failure { notifySlack('FAILURE', 'danger',  ':x:') }
        // unstable, aborted, always ...
    }
}

def notifySlack(String status, String color, String emoji) {
    catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE') {
        slackSend(channel: env.SLACK_CHANNEL, color: color, message: message, failOnError: false)
    }
}
```

Le détail complet se trouve dans le fichier [`Jenkinsfile`](./Jenkinsfile).

Le pipeline expose un paramètre booléen `SIMULATE_FAILURE` (désactivé par défaut) :
coché, il provoque un échec volontaire à l'étape **Test** afin de démontrer la
notification Slack rouge (`FAILURE`). C'est ce qui permet d'obtenir la capture 6.7
sans casser le code.

```bash
# Build normal (succès) — ou simplement "Build Now" dans l'interface Jenkins
curl -X POST "http://localhost:8080/job/TP-Jenkins-Slack/build?delay=0sec" \
     --user "<user>:<api-token>"

# Build avec échec simulé (notification Slack rouge)
curl -X POST "http://localhost:8080/job/TP-Jenkins-Slack/buildWithParameters?SIMULATE_FAILURE=true" \
     --user "<user>:<api-token>"
```

### Création du job Jenkins

1. **New Item** → nom `TP-Jenkins-Slack` → type **Multibranch Pipeline** (ou **Pipeline**).
2. Section **Branch Sources** → **Git** → URL du dépôt GitHub → branche `SlackPipeLine-AhlamCheikhane`.
3. **Build Configuration** → *by Jenkinsfile* (chemin `Jenkinsfile`).
4. Enregistrer puis lancer **Scan Multibranch Pipeline Now** / **Build Now**.

---

## 6. Captures d'exécution

### 6.1 Configuration Jenkins — credential Slack

![Credential Slack](docs/screenshots/01-credential-slack.png)

### 6.2 Vue d'ensemble du pipeline (Stage View)

![Stage View](docs/screenshots/02-stage-view.png)

### 6.3 Console Output — build réussi

![Console Output succès](docs/screenshots/03-console-success.png)

### 6.4 Rapport de tests JUnit

![Tests JUnit](docs/screenshots/04-tests-junit.png)

### 6.5 Artefact JAR archivé

![Artefacts](docs/screenshots/05-artifacts.png)

### 6.6 Le paramètre `SIMULATE_FAILURE`

![Paramètres du job](docs/screenshots/06-parametres.png)

### 6.7 Notification Slack — succès / échec

Les deux notifications ont bien été envoyées dans le canal Slack **#devops** par le bot
`jenkinsbot` (voir le journal de `slackSend` dans la console des builds #10 et #11) :

- build #10 (`SUCCESS`) → message couleur `good` (vert) ;
- build #11 (`FAILURE`, `SIMULATE_FAILURE=true`) → message couleur `danger` (rouge).

> Captures Slack à ajouter depuis l'espace de travail Slack (canal `#devops`) :
> `docs/screenshots/07-slack-success.png` et `docs/screenshots/08-slack-failure.png`.

### 6.9 Console Output — build en échec simulé

![Console Output échec](docs/screenshots/09-console-failure.png)

---

## 7. Résultat

Dernières exécutions sur la branche `SlackPipeLine-AhlamCheikhane` (commit `6c35945`) :

- **Build #10** : `SUCCESS` (5 min 5 s) — 5 tests JUnit 5 réussis, JAR archivé, notification Slack `good` envoyée dans `#devops`.
- **Build #11** : `FAILURE` volontaire (`SIMULATE_FAILURE=true`, 1 min 44 s) — notification Slack `danger` envoyée dans `#devops`.

| Étape | Statut |
|---|---|
| Checkout (branche `SlackPipeLine-AhlamCheikhane`) | ✅ |
| Build (`mvn clean compile`) | ✅ |
| Test (`mvn test` — 5 tests JUnit 5) | ✅ |
| Package (`target/tp-jenkins-slack.jar`) | ✅ |
| Notification Slack (succès + échec) | ✅ |

---

## 8. Auteur

**Ahlam Cheikhane** — ENSI · Module DevOps / CI-CD · 2025-2026
