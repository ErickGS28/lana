// Pipeline de Lana. Se usa en DOS jobs de Jenkins, uno por ambiente:
//   lana-test : rama test  -> despliega https://DOMINIO/lana-test/
//   lana-prod : rama prod  -> despliega https://DOMINIO/lana/
// Flujo de ramas: develop --PR--> test --PR--> prod. En develop se hacen las pruebas unitarias (las mismas que
// corren aquí primero); en test, además, las pruebas de integración sobre el ambiente desplegado.
//
// Credentials de Jenkins (ninguna variable ni clave vive en el repositorio):
//   lana-env-test / lana-env-prod : Secret file con las variables del ambiente (.env.*.example)
//   mysql-root-password           : Secret text con la clave root del MySQL compartido
//   github-lana                   : acceso a GitHub (se configura en el job)
pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        timestamps()
    }

    triggers {
        githubPush() // webhook de GitHub: http://IP_EC2:8080/github-webhook/
        pollSCM('H/5 * * * *') // respaldo si el repo no tiene webhook: revisa la rama cada 5 minutos
    }

    environment {
        // El ambiente sale de la rama (multibranch) o, en un job normal, del nombre del job: lana-test o lana-prod.
        AMBIENTE = "${env.BRANCH_NAME ?: (env.JOB_NAME.endsWith('-prod') ? 'prod' : (env.JOB_NAME.endsWith('-test') ? 'test' : ''))}"
    }

    stages {
        stage('Validar rama') {
            steps {
                script {
                    if (!(env.AMBIENTE in ['test', 'prod'])) {
                        error "Este pipeline solo despliega los ambientes test y prod (nombra el job lana-test o lana-prod; actual: '${env.AMBIENTE}')"
                    }
                }
            }
        }

        stage('Pruebas unitarias backend') {
            steps {
                // El Dockerfile ejecuta "mvnw test" en la etapa "test". Si falla una prueba, falla el build.
                sh 'docker build --target test ./backend'
            }
        }

        stage('Pruebas frontend') {
            steps {
                sh 'docker build --target test ./frontend'
            }
        }

        stage('Preparar red y base de datos') {
            steps {
                withCredentials([
                    file(credentialsId: "lana-env-${env.AMBIENTE}", variable: 'ENV_FILE'),
                    string(credentialsId: 'mysql-root-password', variable: 'MYSQL_ROOT_PASSWORD')
                ]) {
                    // Comillas simples: el shell lee las variables, así Groovy nunca imprime secretos.
                    sh '''
                        set -a; . "$ENV_FILE"; set +a
                        sh scripts/preparar-red-y-bd.sh
                    '''
                }
            }
        }

        stage('Desplegar') {
            steps {
                withCredentials([file(credentialsId: "lana-env-${env.AMBIENTE}", variable: 'ENV_FILE')]) {
                    sh '''
                        docker compose -p lana-$AMBIENTE --env-file "$ENV_FILE" build
                        docker compose -p lana-$AMBIENTE --env-file "$ENV_FILE" up -d --remove-orphans
                    '''
                }
            }
        }

        stage('Pruebas de integración') {
            steps {
                withCredentials([file(credentialsId: "lana-env-${env.AMBIENTE}", variable: 'ENV_FILE')]) {
                    sh '''
                        set -a; . "$ENV_FILE"; set +a
                        docker run --rm --network lana-$AMBIENTE-net \
                            -e STAGE -e ADMIN_EMAIL -e ADMIN_PASSWORD \
                            -v "$WORKSPACE/scripts:/scripts:ro" \
                            --entrypoint sh curlimages/curl:8.10.1 /scripts/prueba-integracion.sh \
                        || { docker logs --tail 80 lana-$AMBIENTE-back; exit 1; }
                    '''
                }
            }
        }
    }

    post {
        always {
            // Limpia imágenes intermedias de las pruebas.
            sh 'docker image prune -f || true'
        }
        success { echo "Pipeline correcto en ${env.AMBIENTE}" }
        failure { echo "Pipeline fallido en ${env.AMBIENTE}" }
    }
}