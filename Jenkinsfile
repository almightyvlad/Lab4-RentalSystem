```groovy
pipeline {
    agent any

    parameters {
        choice(
            name: 'APP_ENVIRONMENT',
            choices: ['dev', 'test'],
            description: 'Выберите окружение приложения'
        )

        choice(
            name: 'RUN_MODE',
            choices: ['normal', 'rollback-demo'],
            description: 'Режим запуска Pipeline'
        )
    }

    environment {
        PATH = "/opt/homebrew/bin:/usr/local/bin:${env.PATH}"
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
                    echo "Режим запуска: ${params.RUN_MODE}"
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
                        echo "Previous application saved successfully."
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
                    LOG_FILE="$DEPLOY_DIR/application.log"

                    DEMO_FAIL=false

                    if [ "$RUN_MODE" = "rollback-demo" ]; then
                        DEMO_FAIL=true
                        echo "Rollback demonstration mode enabled."
                    fi

                    echo "Starting application..."
                    echo "Environment: $EFFECTIVE_ENVIRONMENT"
                    echo "Demo failure: $DEMO_FAIL"

                    APP_ENV="$EFFECTIVE_ENVIRONMENT" java \
                        -Dapp.environment="$EFFECTIVE_ENVIRONMENT" \
                        -Dapp.config="$CONFIG_PATH" \
                        -Ddemo.fail="$DEMO_FAIL" \
                        -cp "$DEPLOY_DIR/application.jar" \
                        org.example.Main \
                        > "$LOG_FILE" 2>&1 &

                    APP_PID=$!

                    APP_READY=false

                    for i in $(seq 1 30); do
                        if ! kill -0 "$APP_PID" 2>/dev/null; then
                            break
                        fi

                        if curl -fsS http://localhost:8081/metrics > /dev/null; then
                            APP_READY=true
                            break
                        fi

                        sleep 1
                    done

                    if [ "$APP_READY" = "true" ]; then
                        echo "Application started successfully."
                        echo "Metrics endpoint is available."

                        cat "$LOG_FILE"

                        kill "$APP_PID" 2>/dev/null || true
                        wait "$APP_PID" 2>/dev/null || true

                        echo "Application verification completed successfully."
                    else
                        echo "Application failed to start or verify."
                        cat "$LOG_FILE"

                        set +e
                        wait "$APP_PID"
                        APP_EXIT_CODE=$?
                        set -e

                        if [ "$APP_EXIT_CODE" -eq 0 ]; then
                            APP_EXIT_CODE=1
                        fi

                        exit "$APP_EXIT_CODE"
                    fi
                '''
            }

            post {
                failure {
                    script {
                        echo '''
==================================================
             ROLLBACK INITIATED
==================================================
Run and Verify stage failed.
Starting automatic restoration of previous version...
==================================================
                        '''

                        if (fileExists(env.BACKUP_JAR)) {
                            sh '''
                                set -eu

                                echo "STEP 1: Previous application backup found."
                                echo "STEP 2: Restoring previous application JAR..."

                                cp "$BACKUP_JAR" "$DEPLOY_DIR/application.jar"

                                echo "STEP 3: Verifying restored JAR..."

                                cmp -s "$BACKUP_JAR" "$DEPLOY_DIR/application.jar"

                                echo "STEP 4: Restoration verification passed."
                            '''

                            echo '''
==================================================
             ROLLBACK COMPLETED
==================================================
STATUS: SUCCESS
PREVIOUS JAR: RESTORED
INTEGRITY CHECK: PASSED
APPLICATION: PREVIOUS VERSION
==================================================
                            '''
                        } else {
                            error('ROLLBACK FAILED: Previous application backup not found!')
                        }
                    }
                }
            }
        }

        stage('Finish') {
            steps {
                echo "Pipeline успешно завершён!"
                echo "Environment: ${env.EFFECTIVE_ENVIRONMENT}"
                echo "Run mode: ${params.RUN_MODE}"
                echo 'ADMIN_SECRET получен из Jenkins Credentials'
            }
        }
    }
}
```