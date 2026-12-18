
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
        DEPLOY_DIR = '/Users/vlad/JenkinsDeploy/MyApplication'
        BACKUP_JAR = '/Users/vlad/JenkinsDeploy/MyApplication/backup/previous-application.jar'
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

        stage('Deploy') {
            steps {
                sh '''
                    set -eu

                    test -f target/Lab2-1.0-SNAPSHOT.jar
                    test -f config/dev.properties
                    test -f config/test.properties

                    mkdir -p "$DEPLOY_DIR/config"
                    mkdir -p "$DEPLOY_DIR/backup"

                    if [ -f "$DEPLOY_DIR/application.jar" ]; then
                        echo "Saving previous application..."
                        cp "$DEPLOY_DIR/application.jar" "$BACKUP_JAR"
                    else
                        echo "No previous application found."
                    fi

                    echo "Deploying new application..."

                    cp target/Lab2-1.0-SNAPSHOT.jar "$DEPLOY_DIR/application.jar"

                    cp config/dev.properties "$DEPLOY_DIR/config/dev.properties"
                    cp config/test.properties "$DEPLOY_DIR/config/test.properties"

                    test -s "$DEPLOY_DIR/application.jar"

                    echo "Deployment completed successfully."
                '''
            }
        }

        stage('Run and Verify') {
            steps {
                sh '''
                    set -eu

                    CONFIG_PATH="$DEPLOY_DIR/config/$EFFECTIVE_ENVIRONMENT.properties"

                    echo "Starting application..."
                    echo "Environment: $EFFECTIVE_ENVIRONMENT"

                    java \
                        -Dapp.environment="$EFFECTIVE_ENVIRONMENT" \
                        -Dapp.config="$CONFIG_PATH" \
                        -cp "$DEPLOY_DIR/application.jar" \
                        org.example.DemoApplication

                    echo "Application verification completed successfully."
                '''
            }
        }

        stage('Finish') {
            steps {
                echo "Pipeline успешно завершён! Environment: ${env.EFFECTIVE_ENVIRONMENT}"
                echo 'ADMIN_SECRET получен из Jenkins Credentials'
            }
        }
    }

    post {
        failure {
            script {
                echo "Pipeline failed. Checking previous application..."

                if (fileExists(env.BACKUP_JAR)) {
                    sh '''
                        set -eu

                        echo "Restoring previous application..."

                        cp "$BACKUP_JAR" "$DEPLOY_DIR/application.jar"

                        cmp -s "$BACKUP_JAR" "$DEPLOY_DIR/application.jar"

                        echo "Rollback completed successfully."
                    '''
                } else {
                    echo "Rollback unavailable: previous application backup not found."
                }
            }
        }
    }
}
