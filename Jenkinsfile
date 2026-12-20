// ============================================================================
//  TP Jenkins - Intégration Slack
//  Pipeline déclaratif : Checkout -> Build -> Test -> Package -> Notification
//
//  Prérequis Jenkins :
//    - Plugins : Docker Pipeline, JUnit, Timestamper, Slack Notification
//    - Slack (Manage Jenkins > System > Slack) :
//        * Credential : Secret text contenant le Bot User OAuth Token (xoxb-...)
//          de l'application Slack "Jenkins CI"
//        * Default channel / member id : devops
//    - L'application Slack doit être invitée dans le canal (/invite @Jenkins CI)
//      avec le scope bot "chat:write"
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
        SLACK_CHANNEL = 'devops'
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
 * Envoie une notification Slack via le plugin "Slack Notification" (étape slackSend).
 * Le Bot User OAuth Token et le canal par défaut sont lus dans la configuration
 * globale de Jenkins (Manage Jenkins > System > Slack) : aucun secret n'apparaît
 * dans ce Jenkinsfile.
 */
def notifySlack(String status, String color, String emoji) {
    // Une erreur de notification ne doit pas faire échouer un build réussi.
    catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE') {
        def branch = (env.GIT_BRANCH ?: 'inconnue').replaceFirst('^origin/', '')
        def duration = currentBuild.durationString.replace(' and counting', '')
        def message = """${emoji} *${status}* — ${env.JOB_NAME} #${env.BUILD_NUMBER}
            |Projet : ${env.JOB_NAME}  |  Build : #${env.BUILD_NUMBER}
            |Branche : ${branch}  |  Durée : ${duration}
            |<${env.BUILD_URL}|Ouvrir le build>""".stripMargin()
        slackSend(
            channel: env.SLACK_CHANNEL,
            color: color,
            message: message,
            failOnError: false
        )
    }
}
