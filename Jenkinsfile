// CI của SMBP chạy trên Jenkins trong cluster K8s (repo infra: env.SMBP_INFRA_REPO, mặc định GitLab).
//
// Luồng: phát hiện module đổi -> (song song) quét secret, lint+build frontend, test backend + coverage
//        -> SonarQube + Quality Gate -> Trivy quét mã nguồn -> build + push image CHỈ app đổi
//        -> Trivy quét image -> ghi tag image mới vào repo infra -> Argo CD rolling update đúng app đó.
//
// Mỗi bản build chạy trong 1 pod tạm trên node role=tools; Docker-in-Docker phục vụ Testcontainers và build image.

// Lấy từ biến môi trường toàn cục của Jenkins (JCasC trong repo infra, platform/7-ci/jenkins/values.yaml),
// nên cùng pipeline chạy được trên EC2 (GitLab + ghcr.io) lẫn cụm local (Gitea + registry của k3d).
def INFRA_REPO = env.SMBP_INFRA_REPO ?: 'https://gitlab.com/hwymincoder/infras_smbp.git'
def REGISTRY   = env.SMBP_REGISTRY ?: 'ghcr.io/hwymincoder/smbp'
def REGISTRY_HOST = REGISTRY.tokenize('/')[0]

// Thư mục -> tên app (= tên Application trong Argo CD, = tên file apps/<tên>.yaml ở repo infra)
def APP_DIRS = [
  'infra/api-gateway'               : 'api-gateway',
  'services/user-service'           : 'user-service',
  'services/post-service'           : 'post-service',
  'services/friend-service'         : 'friend-service',
  'services/feed-service'           : 'feed-service',
  'services/comment-service'        : 'comment-service',
  'services/notification-service'   : 'notification-service',
  'services/interaction-service'    : 'interaction-service',
  'services/workflow-orchestrator'  : 'workflow-orchestrator',
  'frontend'                        : 'frontend',
]

pipeline {
  agent {
    kubernetes {
      yaml '''
apiVersion: v1
kind: Pod
spec:
  nodeSelector:
    role: tools
  containers:
    - name: maven
      image: maven:3.9-eclipse-temurin-21
      command: [sleep, infinity]
      env:
        - { name: DOCKER_HOST, value: "tcp://localhost:2375" }       # Testcontainers dùng dind
        - { name: TESTCONTAINERS_RYUK_DISABLED, value: "true" }
        - { name: MAVEN_OPTS, value: "-Xmx1g" }
      volumeMounts:
        - { name: maven-cache, mountPath: /root/.m2 }   # cache thư viện giữa các build (PVC jenkins-maven-cache)
      resources:
        requests: { cpu: 500m, memory: 1536Mi }
        limits: { memory: 2560Mi }
    - name: node
      image: node:24-alpine
      command: [sleep, infinity]
      resources:
        requests: { cpu: 200m, memory: 512Mi }
        limits: { memory: 1536Mi }
    - name: docker
      image: docker:27-cli
      command: [sleep, infinity]
      env:
        - { name: DOCKER_HOST, value: "tcp://localhost:2375" }
    - name: dind
      image: docker:27-dind
      args: ["--insecure-registry=smbp-registry:5000"]   # registry local của k3d (http); không ảnh hưởng ghcr.io
      securityContext: { privileged: true }
      env:
        - { name: DOCKER_TLS_CERTDIR, value: "" }
      resources:
        requests: { cpu: 200m, memory: 512Mi }
        limits: { memory: 1536Mi }
    - name: trivy
      image: aquasec/trivy:latest
      command: [sleep, infinity]
    - name: gitleaks
      image: zricethezav/gitleaks:latest
      command: [sleep, infinity]
    - name: git
      image: alpine/git:latest
      command: [sleep, infinity]
  volumes:
    - name: maven-cache
      persistentVolumeClaim: { claimName: jenkins-maven-cache }   # repo infra: platform/7-ci/jenkins-cache
'''
    }
  }

  options {
    timestamps()
    timeout(time: 60, unit: 'MINUTES')
    buildDiscarder(logRotator(numToKeepStr: '20'))
    disableConcurrentBuilds()
  }

  environment {
    // Nhánh được deploy (ghi tag vào repo infra). Nhánh khác chỉ chạy kiểm tra.
    DEPLOY_BRANCHES = 'main feat/k8s'   // feat/k8s: deploy thử lên K8s trước khi merge
  }

  stages {
    stage('Phát hiện thay đổi') {
      steps {
        script {
          def base = env.GIT_PREVIOUS_SUCCESSFUL_COMMIT ?: ''
          def files = base ? sh(script: "git diff --name-only ${base} HEAD", returnStdout: true).trim().split('\n') as List : []
          def all = !base || files.any { it.startsWith('library/') || it == 'pom.xml' || it.startsWith('devops/docker/') || it == 'Jenkinsfile' }
          def changed = APP_DIRS.findAll { dir, app -> all || files.any { it.startsWith(dir + '/') } }
          env.CHANGED_APPS  = changed.values().join(' ')
          env.CHANGED_JAVA  = changed.keySet().findAll { it != 'frontend' }.join(',')
          env.FRONTEND      = changed.containsKey('frontend') ? 'true' : 'false'
          echo "So với ${base ?: '(lần build đầu: build tất cả)'} -> app thay đổi: ${env.CHANGED_APPS ?: '(không có)'}"
        }
      }
    }

    stage('Kiểm tra') {
      parallel {
        stage('Quét secret (Gitleaks)') {
          steps {
            container('gitleaks') {
              sh 'gitleaks dir . --no-banner --redact --exit-code 1'
            }
          }
        }

        stage('Frontend: lint + build') {
          when { environment name: 'FRONTEND', value: 'true' }
          steps {
            container('node') {
              dir('frontend') {
                sh 'npm ci --no-audit --no-fund'
                sh 'npm run lint'
                sh 'npm run build'
              }
            }
          }
        }

        stage('Backend: test + coverage') {
          when { expression { env.CHANGED_JAVA } }
          steps {
            container('maven') {
              // JaCoCo gọi thẳng từ dòng lệnh, không cần sửa pom. -am: build kèm library mà service phụ thuộc.
              sh """
                mvn -B -ntp -pl ${env.CHANGED_JAVA} -am \
                  org.jacoco:jacoco-maven-plugin:0.8.13:prepare-agent \
                  verify \
                  org.jacoco:jacoco-maven-plugin:0.8.13:report
              """
            }
          }
          post {
            always {
              junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml, **/target/failsafe-reports/*.xml'
              recordCoverage tools: [[parser: 'JACOCO', pattern: '**/target/site/jacoco/jacoco.xml']], sourceCodeRetention: 'NEVER',
                sourceDirectories: [[path: 'infra/api-gateway/src/main/java'],[path: 'infra/config-server/src/main/java'],[path: 'infra/eureka-server/src/main/java'],[path: 'library/hwymin-common/src/main/java'],[path: 'library/hwymin-core/src/main/java'],[path: 'library/hwymin-messaging/src/main/java'],[path: 'services/comment-service/src/main/java'],[path: 'services/feed-service/src/main/java'],[path: 'services/friend-service/src/main/java'],[path: 'services/interaction-service/src/main/java'],[path: 'services/notification-service/src/main/java'],[path: 'services/post-service/src/main/java'],[path: 'services/user-service/src/main/java'],[path: 'services/workflow-orchestrator/src/main/java']]   // để báo cáo coverage tìm được file nguồn của từng module
            }
          }
        }
      }
    }

    stage('SonarQube') {
      when { expression { env.CHANGED_JAVA } }
      steps {
        container('maven') {
          withSonarQubeEnv('SonarQube') {
            // Luôn phân tích CẢ dự án từ pom gốc: mỗi lần phân tích SonarQube thay toàn bộ ảnh chụp, phân tích riêng
            // module đổi sẽ làm các module khác "biến mất". -pl/-am cũng làm plugin báo "no top level project".
            // test-compile: đủ class (cả test) cho Sonar; test đã chạy ở bước trước, coverage lấy từ jacoco.xml.
            sh """
              mvn -B -ntp -DskipTests test-compile \
                org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar \
                -Dsonar.projectKey=smbp -Dsonar.projectName=SMBP \
                -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
            """
          }
        }
        // Chặn pipeline nếu không đạt Quality Gate (SonarQube gọi webhook về Jenkins, xem README repo infra).
        timeout(time: 10, unit: 'MINUTES') {
          waitForQualityGate abortPipeline: true
        }
      }
    }

    stage('Trivy: quét mã nguồn') {
      steps {
        container('trivy') {
          // Báo cáo lỗ hổng thư viện + cấu hình sai (Dockerfile, YAML). Chưa chặn build: chặn ở bước quét image.
          // --offline-scan: không gọi Maven Central để tra pom cha (gọi nhiều bị chặn HTTP 429, làm hỏng build #5).
          sh 'trivy fs --scanners vuln,misconfig,secret --severity HIGH,CRITICAL --exit-code 0 --no-progress --offline-scan .'
        }
      }
    }

    stage('Build + push image') {
      when {
        allOf {
          expression { env.CHANGED_APPS }
          expression { env.DEPLOY_BRANCHES.split(' ').contains(env.BRANCH_NAME) }
        }
      }
      steps {
        script {
          if (env.CHANGED_JAVA) {
            container('maven') {
              // Đóng gói lại để chắc có *-exec.jar cho Dockerfile (test đã chạy ở bước trước).
              sh "mvn -B -ntp -pl ${env.CHANGED_JAVA} -am -DskipTests package"
            }
          }
        }
        container('docker') {
          withCredentials([usernamePassword(credentialsId: 'ghcr', usernameVariable: 'GH_USER', passwordVariable: 'GH_TOKEN')]) {
            sh '''
              apk add --no-cache bash >/dev/null
              # Chỉ đăng nhập khi đẩy lên ghcr.io; registry local của k3d không cần đăng nhập.
              if [ "''' + REGISTRY_HOST + '''" = "ghcr.io" ]; then
                echo "$GH_TOKEN" | docker login ghcr.io -u "$GH_USER" --password-stdin
              fi
              APPS="$CHANGED_APPS" bash devops/docker/build-images.sh ''' + REGISTRY + ''' "$GIT_COMMIT" --push
            '''
          }
        }
        container('trivy') {
          withCredentials([usernamePassword(credentialsId: 'ghcr', usernameVariable: 'TRIVY_USERNAME', passwordVariable: 'TRIVY_PASSWORD')]) {
            script {
              // Registry local chạy http, không đăng nhập: trivy cần --insecure và không gửi thông tin ghcr.io.
              def trivyOpts = REGISTRY_HOST == 'ghcr.io' ? '' : 'TRIVY_USERNAME= TRIVY_PASSWORD= TRIVY_INSECURE=true '
              // Chặn deploy nếu image có lỗ hổng CRITICAL đã có bản vá.
              env.CHANGED_APPS.split(' ').each { app ->
                def image = "${REGISTRY}-${app}:${env.GIT_COMMIT}"
                sh "${trivyOpts}trivy image --severity CRITICAL --ignore-unfixed --exit-code 1 --no-progress ${image}"
                // SBOM (CycloneDX): danh sách mọi thư viện trong image, lưu kèm bản build để tra cứu lỗ hổng sau này
                sh "${trivyOpts}trivy image --format cyclonedx --output sbom-${app}.cdx.json --no-progress ${image}"
              }
              archiveArtifacts artifacts: 'sbom-*.cdx.json', allowEmptyArchive: true
            }
          }
        }
      }
    }

    stage('Deploy (GitOps)') {
      when {
        allOf {
          expression { env.CHANGED_APPS }
          expression { env.DEPLOY_BRANCHES.split(' ').contains(env.BRANCH_NAME) }
        }
      }
      steps {
        container('git') {
          withCredentials([usernamePassword(credentialsId: 'gitlab', usernameVariable: 'GL_USER', passwordVariable: 'GL_TOKEN')]) {
            // Chỉ sửa image.tag của app đổi -> Argo CD rolling update đúng các app đó, app khác giữ nguyên.
            sh '''
              set -e
              rm -rf infra
              url=$(echo "''' + INFRA_REPO + '''" | sed "s#://#://$GL_USER:$GL_TOKEN@#")   # http(s)://user:token@host/...
              git clone --depth 1 "$url" infra
              cd infra
              for app in $CHANGED_APPS; do
                sed -i "s|^  tag: .*|  tag: \\"$GIT_COMMIT\\"|" "apps/$app.yaml"
              done
              git -c user.name="Jenkins" -c user.email="jenkins@smbp.local" commit -am "deploy($CHANGED_APPS): $(echo "$GIT_COMMIT" | cut -c1-7)" || { echo "Không có gì thay đổi"; exit 0; }
              for i in 1 2 3; do git push origin HEAD:main && exit 0; git pull --rebase origin main; done
              exit 1
            '''
          }
        }
      }
    }
  }

  post {
    success { echo "Xong. App đã deploy: ${env.CHANGED_APPS ?: '(không có)'}" }
    always  { cleanWs() }
  }
}
