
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
        DEPLOYED = 'false'
    }

    stages {
        stage('Prepare') {
            steps {
                script {
                    env.EFFECTIVE_ENVIRONMENT =
                        params.APP_ENVIRONMENT?.trim()
                            ? params.APP_ENVIRONMENT
                            : 'dev'

                    env.DEPLOYED = 'false'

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

                    echo "Checking deployment artifacts..."

                    test -f target/Lab2-1.0-SNAPSHOT.jar
                    test -f config/dev.properties
                    test -f config/test.properties

                    mkdir -p "$DEPLOY_DIR/config"
                    mkdir -p "$DEPLOY_DIR/backup"

                    if [ -f "$DEPLOY_DIR/application.jar" ]; then
                        echo "Saving previous application..."
                        cp "$DEPLOY_DIR/application.jar" \
                           "$DEPLOY_DIR/backup/previous-application.jar"
                    else
                        echo "No previous application found. First deployment."
                    fi

                    echo "Deploying new application..."

                    cp target/Lab2-1.0-SNAPSHOT.jar \
                       "$DEPLOY_DIR/application.jar"

                    cp config/dev.properties \
                       "$DEPLOY_DIR/config/dev.properties"

                    cp config/test.properties \
                       "$DEPLOY_DIR/config/test.properties"

                    echo "Checking deployed files..."

                    test -s "$DEPLOY_DIR/application.jar"
                    test -s "$DEPLOY_DIR/config/dev.properties"
                    test -s "$DEPLOY_DIR/config/test.properties"

                    echo "Deployment completed successfully."
                    ls -lh "$DEPLOY_DIR"
                '''

                script {
                    env.DEPLOYED = 'true'
                }
            }
        }

        stage('Run and Verify') {
            steps {
                catchError(
                    buildResult: 'FAILURE',
                    stageResult: 'FAILURE'
                ) {
                    sh '''
                        set -eu

                        CONFIG_PATH="$DEPLOY_DIR/config/$EFFECTIVE_ENVIRONMENT.properties"

                        echo "Starting application..."
                        echo "Environment: $EFFECTIVE_ENVIRONMENT"
                        echo "Configuration: $CONFIG_PATH"

                        java \
                            -Dapp.environment="$EFFECTIVE_ENVIRONMENT" \
                            -Dapp.config="$CONFIG_PATH" \
                            -cp "$DEPLOY_DIR/application.jar" \
                            org.example.DemoApplication

                        echo "Application verification completed successfully."
                    '''
                }
            }
        }

        stage('Rollback') {
            when {
                expression {
                    env.DEPLOYED == 'true' &&
                    currentBuild.currentResult == 'FAILURE'
                }
            }

            steps {
                sh '''
                    set -eu

                    BACKUP_JAR="$DEPLOY_DIR/backup/previous-application.jar"

                    echo "======================================"
                    echo "ROLLBACK STARTED"
                    echo "======================================"

                    if [ ! -f "$BACKUP_JAR" ]; then
                        echo "ERROR: No backup available."
                        exit 1
                    fi

                    echo "Restoring previous application..."

                    cp "$BACKUP_JAR" "$DEPLOY_DIR/application.jar"

                    echo "Verifying restored application..."

                    cmp -s "$BACKUP_JAR" "$DEPLOY_DIR/application.jar"

                    echo "Rollback completed successfully."
                    ls -lh "$DEPLOY_DIR/application.jar"
                '''
            }
        }

        stage('Finish') {
            when {
                expression {
                    currentBuild.currentResult == 'SUCCESS'
                }
            }

            steps {
                echo "Pipeline успешно завершён! Environment: ${env.EFFECTIVE_ENVIRONMENT}"
                echo 'ADMIN_SECRET получен из Jenkins Credentials'
            }
        }
    }
}
