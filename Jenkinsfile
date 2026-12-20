// ============================================================================
//  TP Jenkins - Intégration Slack
//  Pipeline déclaratif : Checkout -> Build -> Test -> Package -> Notification
//
//  Prérequis Jenkins :
//    - Plugin "Docker Pipeline" (agent docker)
//    - Plugin "JUnit" et "Timestamper"
//    - Un credential de type "Secret text" nommé "slack-webhook-url"
//      contenant l'URL du Slack Incoming Webhook
//      (https://hooks.slack.com/services/...)
// ============================================================================

pipeline {
    agent {
        docker {
            image 'maven:3.9.9-eclipse-temurin-21'
            args '-v $HOME/.m2:/root/.m2'
        }
    }

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '10'))
        disableConcurrentBuilds()
    }

    parameters {
        booleanParam(
            name: 'SIMULATE_FAILURE',
            defaultValue: false,
            description: 'Échoue volontairement à l\'étape Test pour démontrer la notification Slack d\'échec'
        )
    }

    environment {
        APP_NAME      = 'tp-jenkins-slack'
        SLACK_CRED_ID = 'slack-webhook-url'
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
                sh 'echo "Branche : ${GIT_BRANCH:-inconnue}"'
                sh 'git log -1 --pretty="format:Commit  : %h%nAuteur  : %an%nMessage : %s%nDate    : %ad" --date=iso || true'
                sh 'ls -la'
            }
        }

        stage('Build') {
            steps {
                sh 'mvn -B -ntp clean compile'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn -B -ntp test'
                script {
                    if (params.SIMULATE_FAILURE) {
                        error 'Échec simulé (SIMULATE_FAILURE=true) pour démontrer la notification Slack d\'échec'
                    }
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/TEST-*.xml'
                }
            }
        }

        stage('Package') {
            steps {
                sh 'mvn -B -ntp package -DskipTests'
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
                sh 'java -jar target/tp-jenkins-slack.jar'
            }
        }
    }

    post {
        success {
            script {
                notifySlack('SUCCESS', 'good', ':white_check_mark:')
            }
        }
        unstable {
            script {
                notifySlack('UNSTABLE', 'warning', ':warning:')
            }
        }
        failure {
            script {
                notifySlack('FAILURE', 'danger', ':x:')
            }
        }
        aborted {
            script {
                notifySlack('ABORTED', '#808080', ':stop_sign:')
            }
        }
        always {
            echo "Pipeline terminé — résultat : ${currentBuild.currentResult} (build #${env.BUILD_NUMBER})"
        }
    }
}

/**
 * Envoie un message Slack via un Incoming Webhook.
 * L'URL du webhook est lue depuis le credential Jenkins "slack-webhook-url"
 * afin qu'elle n'apparaisse jamais en clair dans le Jenkinsfile.
 */
def notifySlack(String status, String color, String emoji) {
    // Une erreur de notification ne doit pas faire échouer un build réussi.
    catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE') {
        withCredentials([string(credentialsId: env.SLACK_CRED_ID ?: 'slack-webhook-url', variable: 'SLACK_WEBHOOK_URL')]) {
            def branch = (env.GIT_BRANCH ?: 'inconnue').replaceFirst('^origin/', '')
            def duration = currentBuild.durationString.replace(' and counting', '')
            def payload = """{
  "text": "${emoji} *${status}* — ${env.JOB_NAME} #${env.BUILD_NUMBER}",
  "attachments": [
    {
      "color": "${color}",
      "fields": [
        { "title": "Projet",  "value": "${env.JOB_NAME}",              "short": true },
        { "title": "Build",   "value": "#${env.BUILD_NUMBER}",        "short": true },
        { "title": "Branche", "value": "${branch}",                   "short": true },
        { "title": "Durée",   "value": "${duration}", "short": true },
        { "title": "Jenkins", "value": "<${env.BUILD_URL}|Ouvrir le build>", "short": false }
      ]
    }
  ]
}"""
            writeFile file: 'slack-payload.json', text: payload
            sh '''
                set -e
                response=$(curl -sS --fail-with-body -X POST \
                    -H 'Content-Type: application/json' \
                    --data @slack-payload.json "$SLACK_WEBHOOK_URL")
                echo "Réponse Slack : $response"
            '''
        }
    }
}
