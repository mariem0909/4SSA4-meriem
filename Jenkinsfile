// =====================================================================
//  Projet DevOps 4SSA4 - Meriem
//  Pipeline CI/CD (Jenkinsfile à la racine du dépôt Git) :
//    1. Checkout  2. Build  3. Tests  4. Docker Build  5. Docker Push
//    + options : SonarQube, Quality Gate, Déploiement Docker Compose, Test de fumée
//
//  Pré-requis dans Jenkins (voir README.md, section Jenkins) :
//   - credentials "dockerhub-credentials" (Username with password :
//     identifiant Docker Hub + access token). L'identifiant sert aussi à nommer
//     les images : rien à modifier dans ce fichier.
//   - (option SonarQube) serveur SonarQube nommé "SonarQube" dans Manage Jenkins > System
//   - l'utilisateur jenkins est dans le groupe docker
// =====================================================================

pipeline {
    agent any

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 60, unit: 'MINUTES')
        disableConcurrentBuilds()
    }

    // Déclenchement automatique à chaque push :
    //  - githubPush() : webhook GitHub (Jenkins doit être joignable, ex. via ngrok)
    //  - pollSCM      : secours, Jenkins vérifie GitHub toutes les 5 minutes
    triggers {
        githubPush()
        pollSCM('H/5 * * * *')
    }

    parameters {
        booleanParam(name: 'FRONTEND',     defaultValue: true,  description: 'Construire et pousser aussi l\'image Angular (frontend)')
        booleanParam(name: 'RUN_SONAR',    defaultValue: false, description: 'Analyse de la qualité du code avec SonarQube (serveur "SonarQube" à configurer)')
        booleanParam(name: 'QUALITY_GATE', defaultValue: false, description: 'Attendre le Quality Gate (nécessite le webhook SonarQube -> Jenkins)')
        booleanParam(name: 'DEPLOY',       defaultValue: false, description: 'Déployer MySQL + Spring + Angular avec Docker Compose sur la VM')
        string(name: 'NOTIFY_EMAIL', defaultValue: '', description: 'E-mail de notification (vide = pas de mail)')
    }

    environment {
        // Convention de nommage : nomprenom-classe-nomProjet (Docker impose les minuscules)
        IMAGE_NAME      = 'meriem-4ssa4-gestionprojets'
        IMAGE_TAG       = "${BUILD_NUMBER}"
        COMPOSE_PROJECT = 'gestionprojets'
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
                sh 'git log -1 --pretty=format:"Commit %h par %an : %s"'
            }
        }

        stage('Build') {
            steps {
                dir('backend') {
                    sh 'mvn -B -version'
                    sh 'mvn -B clean package -DskipTests'
                }
                archiveArtifacts artifacts: 'backend/target/backend.jar', fingerprint: true
            }
        }

        stage('Tests') {
            steps {
                dir('backend') {
                    sh 'mvn -B test'
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'backend/target/surefire-reports/*.xml'
                }
            }
        }

        stage('SonarQube') {
            when { expression { params.RUN_SONAR } }
            steps {
                dir('backend') {
                    withSonarQubeEnv('SonarQube') {
                        sh 'mvn -B sonar:sonar'
                    }
                }
            }
        }

        stage('Quality Gate') {
            when { expression { params.RUN_SONAR && params.QUALITY_GATE } }
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Docker Build') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-credentials',
                                                  usernameVariable: 'DH_USER',
                                                  passwordVariable: 'DH_TOKEN')]) {
                    sh '''
                        docker build --network=host -t "$DH_USER/$IMAGE_NAME:$IMAGE_TAG" -t "$DH_USER/$IMAGE_NAME:latest" backend
                    '''
                    script {
                        if (params.FRONTEND) {
                            sh '''
                                docker build --network=host -t "$DH_USER/$IMAGE_NAME-frontend:$IMAGE_TAG" -t "$DH_USER/$IMAGE_NAME-frontend:latest" frontend
                            '''
                        }
                    }
                }
                sh 'docker images | grep "$IMAGE_NAME"'
            }
        }

        stage('Docker Push') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-credentials',
                                                  usernameVariable: 'DH_USER',
                                                  passwordVariable: 'DH_TOKEN')]) {
                    // guillemets simples : le token n'est jamais interpolé par Groovy
                    sh '''
                        echo "$DH_TOKEN" | docker login -u "$DH_USER" --password-stdin
                        docker push "$DH_USER/$IMAGE_NAME:$IMAGE_TAG"
                        docker push "$DH_USER/$IMAGE_NAME:latest"
                    '''
                    script {
                        if (params.FRONTEND) {
                            sh '''
                                docker push "$DH_USER/$IMAGE_NAME-frontend:$IMAGE_TAG"
                                docker push "$DH_USER/$IMAGE_NAME-frontend:latest"
                            '''
                        }
                    }
                }
            }
            post {
                always { sh 'docker logout || true' }
            }
        }

        stage('Déploiement') {
            when { expression { params.DEPLOY && params.FRONTEND } }
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-credentials',
                                                  usernameVariable: 'DH_USER',
                                                  passwordVariable: 'DH_TOKEN')]) {
                    // DOCKERHUB_USER et IMAGE_TAG sont lus par docker-compose.yml
                    sh '''
                        export DOCKERHUB_USER="$DH_USER"
                        docker compose -p "$COMPOSE_PROJECT" up -d --no-build --remove-orphans
                        docker compose -p "$COMPOSE_PROJECT" ps
                    '''
                }
            }
        }

        stage('Test de fumée') {
            when { expression { params.DEPLOY && params.FRONTEND } }
            steps {
                // On attend que le backend réponde (max 3 minutes)
                sh '''
                    for i in $(seq 1 36); do
                      if curl -fs http://localhost:8089/actuator/health | grep -q '"status":"UP"'; then
                        echo "Backend UP"; break
                      fi
                      echo "Attente du backend... ($i/36)"; sleep 5
                      if [ "$i" = "36" ]; then echo "Backend KO"; exit 1; fi
                    done
                    curl -fs http://localhost:8089/entreprise/all && echo
                    curl -fs -o /dev/null -w "Frontend HTTP %{http_code}\\n" http://localhost:4200/
                    curl -fs -o /dev/null -w "API via Nginx HTTP %{http_code}\\n" http://localhost:4200/api/entreprise/all
                '''
            }
        }
    }

    post {
        success {
            echo "SUCCÈS - Images sur Docker Hub. Application : http://localhost:4200 | Grafana : http://localhost:3000 | SonarQube : http://localhost:9000"
            script { notifier('SUCCÈS') }
        }
        failure {
            echo 'ÉCHEC du pipeline - consulter la Console Output'
            script { notifier('ÉCHEC') }
        }
        always {
            // supprime les images intermédiaires inutilisées pour ne pas remplir le disque de la VM
            sh 'docker image prune -f || true'
        }
    }
}

// Notification par e-mail (amélioration possible de l'énoncé).
// Nécessite la configuration SMTP dans Manage Jenkins > System > E-mail Notification.
def notifier(String statut) {
    if (!params.NOTIFY_EMAIL?.trim()) {
        return
    }
    try {
        mail to: params.NOTIFY_EMAIL,
             subject: "[Jenkins] ${statut} - ${env.JOB_NAME} #${env.BUILD_NUMBER}",
             body: "Pipeline ${env.JOB_NAME} #${env.BUILD_NUMBER} : ${statut}\nDétails : ${env.BUILD_URL}"
    } catch (err) {
        echo "Notification e-mail non envoyée : ${err}"
    }
}
