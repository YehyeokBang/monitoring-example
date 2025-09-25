# ==============================================================================
# Custom Nginx Image: 역할 및 필요성
# ==============================================================================
# 이 Dockerfile은 분산 추적 시스템에 통합하기 위해 OpenTelemetry 모듈이 포함된
# 커스텀 Nginx 이미지를 빌드합니다.
#
# 왜 커스텀 이미지가 필요한가?
# 1. OpenTelemetry 모듈 추가: 공식 Nginx 이미지에는 요청을 추적하기 위한
#    `nginx-module-otel`이 포함되어 있지 않습니다. 이 모듈을 직접 설치해야만
#    Nginx를 통과하는 요청을 Trace의 일부로 만들 수 있습니다.
# 2. 커스텀 설정 적용: 모듈을 활성화하고 Trace 데이터를 OTel Collector로 보내도록
#    설정한 `nginx.conf` 파일을 이미지에 포함시켜야 합니다.
#
# 이 과정을 통해 Nginx는 단순한 웹 서버를 넘어, 전체 시스템의 요청 흐름을
# 관찰할 수 있는 중요한 구성 요소가 됩니다.
# ------------------------------------------------------------------------------

# 기본이 되는 Docker 이미지를 설정합니다. (Debian 12 Slim 버전)
FROM debian:bookworm-slim

# 패키지 설치 중 사용자에게 질문하는 대화형 프롬프트를 비활성화합니다.
ENV DEBIAN_FRONTEND=noninteractive

# 의존성 패키지(curl, gnupg2 등)를 설치합니다.
RUN apt-get update && apt-get install -y --no-install-recommends curl gnupg2 ca-certificates

# Nginx 공식 GPG 키를 추가하여, 다운로드할 패키지의 신뢰성을 확인합니다.
RUN curl -fsSL https://nginx.org/keys/nginx_signing.key | gpg --batch --yes --dearmor -o /usr/share/keyrings/nginx-archive-keyring.gpg

# 빌드 환경의 CPU 아키텍처(arm64, amd64 등)를 감지하여 nginx.list 파일을 동적으로 생성합니다.
# 이를 통해 어떤 PC 환경에서든 이식 가능한 빌드가 가능해집니다.
RUN ARCH=$(dpkg --print-architecture) && \
    echo "deb [arch=$ARCH signed-by=/usr/share/keyrings/nginx-archive-keyring.gpg] http://nginx.org/packages/mainline/debian/ bookworm nginx" > /etc/apt/sources.list.d/nginx.list

# Nginx와 OpenTelemetry 모듈(nginx-module-otel)을 설치합니다. (핵심 단계)
RUN apt-get update && \
    apt-get install -y --no-install-recommends nginx nginx-module-otel

# 직접 작성한 커스텀 Nginx 설정 파일(nginx.conf)을 이미지 안으로 복사합니다.
COPY nginx.conf /etc/nginx/nginx.conf

# Nginx의 access 로그와 error 로그를 Docker 컨테이너의 표준 출력/에러로 연결합니다.
# 이를 통해 `docker logs` 명령어로 로그를 쉽게 확인할 수 있습니다.
RUN ln -sf /dev/stdout /var/log/nginx/access.log && \
    ln -sf /dev/stderr /var/log/nginx/error.log

# 컨테이너의 80번 포트를 외부에 노출합니다.
EXPOSE 80

# 컨테이너가 시작될 때 Nginx를 포그라운드 모드('daemon off')로 실행합니다.
CMD ["nginx", "-g", "daemon off;"]
