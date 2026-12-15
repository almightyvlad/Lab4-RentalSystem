
pipeline {
    agent any

    parameters {
        choice(
            name: 'APP_ENVIRONMENT',
            choices: ['dev', 'test'],
            description: 'Выберите окружение приложения'
        )
    }

    environment {
        PATH = "/opt/homebrew/bin:/usr/local/bin:$PATH"
        ADMIN_SECRET = credentials('admin-secret')
    }

    stages {
        stage('Prepare') {
            steps {
                script {
                    env.EFFECTIVE_ENVIRONMENT =
                        params.APP_ENVIRONMENT?.trim()
                            ? params.APP_ENVIRONMENT
                            : 'dev'

                    echo "Выбранное окружение: ${env.EFFECTIVE_ENVIRONMENT}"
                }
            }
        }

        stage('Build') {
            steps {
                sh 'mvn compile -Dapp.environment=$EFFECTIVE_ENVIRONMENT'
            }
        }

        stage('Static Analysis') {
            steps {
                sh 'mvn checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn test -Dapp.environment=$EFFECTIVE_ENVIRONMENT'
            }
        }

        stage('Package') {
            steps {
                sh 'mvn package -DskipTests -Dapp.environment=$EFFECTIVE_ENVIRONMENT'
            }
        }

        stage('Finish') {
            steps {
                echo "Pipeline успешно завершён! Environment: ${env.EFFECTIVE_ENVIRONMENT}"
                echo 'ADMIN_SECRET получен из Jenkins Credentials'
            }
        }
    }
}
