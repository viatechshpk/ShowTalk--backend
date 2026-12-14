pipeline {
    agent any

    tools {
        maven 'maven'
        jdk 'java-21'
    }

    environment {
        APP_DIR  = '/srv/showtalk'
        APP_PORT = '8180'
        CORS_ALLOWED_ORIGINS = 'http://localhost:[*],http://127.0.0.1:[*],https://dev-talkshow.via-tech.eu'
    }

    stages {
        stage('Build') {
            steps {
                sh 'mvn clean install -DskipTests'
            }
        }

        stage('Deploy') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'showtalk-db',
                        usernameVariable: 'DB_USER',
                        passwordVariable: 'DB_PASS')]) {
                    sh '''

                      # 1. Stop the previous instance
                      if [ -f "$APP_DIR/app.pid" ]; then
                        kill $(cat "$APP_DIR/app.pid") 2>/dev/null || true
                        sleep 5
                      fi

                      # 2. Copy the new jar
                      cp target/*.jar "$APP_DIR/app.jar"

                      # 3. Write .env (your yml imports ./.env relative to the working dir)
                      printf "POSTGRES_USER=%s\\nPOSTGRES_PASSWORD=%s\\n" "$DB_USER" "$DB_PASS" > "$APP_DIR/.env"
                      chmod 600 "$APP_DIR/.env"

                      # 4. Start from APP_DIR so ./.env and ./.local-keys resolve there
                      cd "$APP_DIR"
                      JENKINS_NODE_COOKIE=dontKillMe nohup java -jar app.jar \
                        --server.port=$APP_PORT > app.log 2>&1 &
                      echo $! > app.pid
                    '''
                }
            }
        }
    }
}