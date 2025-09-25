# 모니터링 예제 가이드

이 가이드를 통해 Spring Boot 애플리케이션의 성능을 분석하고 문제를 해결하는 관측 가능성(Observability)을 구축할 수 있습니다. 
모니터링 스택을 처음부터 설정하고, 실제 운영 환경에서 활용할 수 있는 대시보드를 만드는 과정을 단계별로 안내합니다.

이 가이드를 완료하면 다음을 할 수 있게 됩니다.

- **문제 조기 감지**: 장애나 성능 저하를 빠르게 발견해서 사용자에게 영향이 가기 전에 대응
- **원인 분석**: 문제가 생겼을 때, 어디서 왜 발생했는지 빠르게 파악
- **지속적 개선**: 데이터를 바탕으로 시스템을 점진적으로 튜닝

## 핵심 용어

- **모니터링**: 시스템 상태를 실시간으로 감시하고, 이상 징후를 탐지하는 활동
- **로그**: 시스템에서 발생하는 이벤트 기록
- **매트릭**: 시스템 성능을 수치로 표현한 데이터 (예: CPU 사용률, 메모리 사용량, 응답 시간 등)
- **트레이스**: 분산 시스템에서 요청이 어떻게 처리되는지 추적하는 데이터 (예: 요청의 시작부터 끝까지의 경로)
- **알림**: 특정 조건이 충족되었을 때 관리자에게 경고를 보내는 시스템
- **대시보드**: 실시간으로 시스템 상태를 시각적으로 표현하는 인터페이스

# 완성된 모니터링 화면

애플리케이션의 성능을 분석하고 문제를 해결하는 관측 가능성(Observability)을 갖출 수 있게 된다.

![dashboard.png](images/dashboard.png)

- 좌측 Service Graph에서는 서비스 간 호출 관계를 시각화하여, 어떤 서비스가 병목인지 쉽게 파악할 수 있다.
  - 예제에서는 nginx-proxy → monitoring-ex(Spring) → testdb(H2) 순으로 호출된다.
- 우측 개별 Trace에서는 특정 요청이 시스템을 어떻게 통과했는지 상세히 분석할 수 있다.

![dashboard2.png](images/dashboard2.png)

- CPU, 메모리, GC 등 다양한 애플리케이션 메트릭을 시각화하여, 시스템 상태를 한눈에 파악할 수 있다.

## 모니터링 아키텍처 이해하기

### 핵심 구성 요소

#### **Prometheus (메트릭 수집 및 저장)**
- **역할**: Spring Boot Actuator가 노출하는 메트릭을 주기적으로 수집하여 시계열 데이터로 저장
- **선택 이유**:
    - **Pull 방식의 간결함**: 모니터링 대상이 엔드포인트를 제공하면 Prometheus가 주기적으로 데이터를 가져오는 구조로 설정이 간단
    - **강력한 쿼리 언어(PromQL)**: 복잡한 조건의 알림 규칙을 쉽게 작성 가능
    - **클라우드 네이티브 표준**: 사실상의 업계 표준으로 Grafana와 완벽한 연동 지원

#### **Grafana (데이터 시각화)**
- **역할**: Prometheus와 Tempo의 데이터를 시각화하여 통합 모니터링 대시보드 제공
- **선택 이유**:
    - **다양한 데이터 소스 지원**: 메트릭, 로그, 트레이스를 하나의 대시보드에서 통합 조회 가능
    - **뛰어난 시각화와 커스터마이징**: 다양한 차트와 패널로 데이터를 효과적으로 표현
    - **풍부한 생태계**: 수천 개의 커뮤니티 대시보드와 플러그인 활용 가능

#### **OpenTelemetry (트레이싱 표준)**
- **역할**: 코드 수정 없이 애플리케이션의 분산 트레이스를 자동으로 생성
- **선택 이유**:
    - **벤더 중립적인 표준**: 특정 APM 솔루션에 종속되지 않음
    - **자동 계측**: Java Agent 연결만으로 Spring Web, JDBC 등 주요 라이브러리를 자동으로 계측
    - **미래 지향적**: CNCF의 졸업 프로젝트로 업계 표준으로 자리잡은 기술

#### **Tempo (트레이스 백엔드)**
- **역할**: OpenTelemetry로 수집된 트레이스 데이터를 저장하고 조회
- **선택 이유 (vs Jaeger)**:
    - **간단한 운영**: Jaeger는 Cassandra나 Elasticsearch 같은 복잡한 저장소가 필요하지만, Tempo는 오브젝트 스토리지만으로 운영 가능
    - **비용 효율성**: 인덱싱을 최소화하여 저장 비용이 저렴하고, S3 같은 오브젝트 스토리지 활용 가능
    - **Grafana 통합**: Grafana 생태계와 완벽한 통합으로 메트릭-로그-트레이스 연계 분석 가능

## 요구사항 및 설정 가이드

이 프로젝트와 동일한 모니터링 환경을 구성하기 위한 요구사항 및 단계별 가이드입니다.

### 1. 사전 준비물

- **Docker & Docker Compose**: 모든 모니터링 스택(Prometheus, Grafana, Tempo 등)을 컨테이너 환경에서 실행하기 위해 필요합니다.
- **Java 21**: 예제 애플리케이션을 실행하기 위한 환경입니다.
- **IDE**: IntelliJ IDEA 또는 VSCode 등 선호하는 개발 도구.

**기타 참고 사항**
- `infra` 디렉터리에 모니터링을 구성할 수 있는 파일(docker-compose.yml, 각종 config 등)이 존재합니다.
- `opentelemetry-javaagent.jar` 파일은 루트 디렉터리에 위치해 있습니다.
- `build.gradle`과 `application.yml` 파일에 필요한 설정이 포함되어 있습니다.
- H2 데이터베이스를 사용하므로 별도의 DB 설치는 필요 없습니다.
- Nginx가 리버스 프록시 용도로 포함되어 있습니다.

### 2. 애플리케이션 설정

Spring Boot Actuator는 Spring Boot에서 공식적으로 제공하는 표준 모니터링 라이브러리입니다. Actuator를 통해 JVM, HTTP, DB, 커스텀 메트릭 등 다양한 정보를 쉽게 노출하고 관리할 수 있습니다. 별도 설정 없이 의존성만 추가하면 바로 사용 가능하며, 다양한 상태, 매트릭을 지원합니다.

#### build.gradle 설정
`build.gradle` 파일에 다음 의존성을 추가하여 Actuator와 Prometheus 메트릭 노출 기능을 활성화합니다.

```groovy
dependencies {
    // Spring Boot Actuator for monitoring
    implementation 'org.springframework.boot:spring-boot-starter-actuator'

    // Micrometer Prometheus Registry for exposing metrics in Prometheus format
    runtimeOnly 'io.micrometer:micrometer-registry-prometheus'
}
```

#### application.yml 설정
`src/main/resources/application.yml` 파일에 다음 설정을 추가하여 Actuator의 `prometheus` 및 `health` 엔드포인트를 노출하고, 애플리케이션 이름을 지정합니다.

```yaml
management:
  endpoints:
    web:
      exposure:
        include: "prometheus,health" # prometheus 엔드포인트 노출
```

### 3. 모니터링 스택 실행 (Docker Compose)

프로젝트 루트의 `infra/docker-compose.yml` 파일을 사용하여 전체 모니터링 인프라를 한 번에 실행합니다.

```bash
# infra 폴더로 이동
cd infra

# Docker Compose를 사용하여 모든 컨테이너 실행
docker-compose up -d --build
```

이 명령어를 실행하면 Prometheus, Grafana, Tempo, OpenTelemetry Collector, Nginx 등 모든 필요한 서비스가 백그라운드에서 실행됩니다.

### 4. OpenTelemetry Java Agent로 애플리케이션 실행

OpenTelemetry Java Agent를 사용하여 트레이스 데이터를 수집하려면, 애플리케이션 실행 시 `-javaagent` 옵션을 추가해야 합니다.

IntelliJ Run Configuration에 VM 옵션에 아래 내용 추가하여 실행할 수 있습니다.

```bash
-javaagent:opentelemetry-javaagent.jar -Dotel.service.name=monitoring-ex-app -Dotel.traces.exporter=otlp      -Dotel.metrics.exporter=none -Dotel.logs.exporter=none -Dotel.exporter.otlp.endpoint=http://localhost:4318      -Dmanagement.opentelemetry.instrumentation.logging.enabled=false
```

또는 터미널에서 직접 아래 명령어로 애플리케이션을 실행할 수 있습니다.

```bash
java -javaagent:./opentelemetry-javaagent.jar \
     -Dotel.service.name=monitoring-ex \
     -Dotel.traces.exporter=otlp \
     -Dotel.exporter.otlp.endpoint=http://localhost:4318 \
     -jar build/libs/monitoring-ex-0.0.1-SNAPSHOT.jar
```

- `-javaagent`: Java Agent를 지정합니다.
- `-Dotel.service.name`: Grafana 등에서 표시될 서비스 이름을 지정합니다.
- `-Dotel.traces.exporter=otlp`: OTLP(OpenTelemetry Protocol)를 사용하여 트레이스를 내보냅니다.
- `-Dotel.exporter.otlp.endpoint`: 트레이스를 전송할 OTel Collector의 주소입니다.
    > 여기서 `http://localhost:4318`은 OTLP/HTTP 프로토콜을 사용하여 트레이스를 전송하는 OTel Collector의 엔드포인트입니다. OTLP/gRPC 프로토콜을 사용하는 경우 일반적으로 4317 포트를 사용하며, 본 프로젝트의 `infra/docker-compose.yml` 파일에 설정된 OTel Collector의 포트와 프로토콜을 확인하여 정확한 엔드포인트를 사용해야 합니다.

### 5. 웹 브라우저에서 `http://localhost:3000` 접속하여 Grafana 대시보드 확인

기본 아이디/비밀번호는 `admin/admin`입니다. 로그인 후, 비밀번호 변경을 요청할 수 있습니다.

### 6. Grafana에서 Prometheus, Tempo 데이터 소스 추가

- Prometheus: `http://prometheus:9090`
- Tempo: `http://tempo:3200`
- Tempo에서는 특히 아래 설정을 활성화 시켜야 합니다.
   ![tempoSetting.png](images/tempoSetting.png)

### 7. ApiTestController의 API 엔드포인트 호출

`http://localhost/api/members` 등

### 8. Grafana에서 메트릭, 트레이스 확인
 
- 메트릭: `Dashboards`에서 4701 (JVM Micrometer) 대시보드 가져와서 확인
- 트레이스: `Explore` 탭에서 Tempo 데이터 소스 선택 후 검색  
  ![img.png](images/grafanaExplore.png)
