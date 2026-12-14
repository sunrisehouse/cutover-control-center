# 이행 시나리오 상황판 (cutover-control-center)

오픈(이행) 시나리오가 계획대로 진행되는지 여러 사람이 같은 화면으로 보는 웹 서비스입니다.

- 엑셀로 관리하는 이행 시나리오를 **복사·붙여넣기**로 등록합니다 (DRM 파일도 가능).
- 메신저에 올라온 진행 보고를 **복사·붙여넣기**하면 실제 시작·종료 시각과 상태가 반영됩니다.
- 사내 메신저 API 를 연결하면 진행 보고가 **자동으로** 반영됩니다 (붙여넣기와 같은 규칙).
- ALM 결함, 잡 스케줄러(Scheduler) 이행 대상 배치를 함께 모니터링합니다 (조회 부분은 인터페이스로 연결).

Spring Boot 3.5 · JDK 17 · Gradle 8.8 · H2(파일 DB) · 화면은 HTML 파일 하나(외부 라이브러리 없음).

---

## 화면

| 메뉴 | 내용 |
|---|---|
| **상황판** | Level 1·2 단계별 막대 그래프(계획 vs 실제, 현재 시각 선) + 진행 중 작업 목록. `전체 / 진행 중만` 선택 |
| **시나리오** | 시나리오 목록. ID·담당팀·보고자·확인자로 검색, 계획/실제 시작·종료, 소요, 차이(분), 상태별 건수 |
| **결함** | ALM 결함 목록. 1분마다 조회, 신규·미종료·처리예정 초과·상태별 건수 |
| **배치** | 잡 스케줄러 이행 대상 배치. 대기·실행중·정상·실패 건수, 실패 강조, 1분 자동 조회 |
| **관리자** | ① 시나리오 등록(엑셀 붙여넣기) ② 진행상황 반영(채팅 붙여넣기) ③ 작업 상태 수정 ④ 진행상황 초기화 · CSV 내보내기 |

여러 사람이 접속해도 같은 데이터를 봅니다. 화면은 5초마다 변경을 확인해 갱신합니다.

---

## 프로젝트 구조

```
cutover-control-center/            루트 (모듈 묶음)
├─ settings.gradle                 include 'cutover'
├─ build.gradle
├─ gradle.properties               NEXUS_URL (폐쇄망 빌드, 주석)
├─ gradlew, gradlew.bat, gradle/
├─ make-bundle.sh / .bat           반입 파일 만들기
└─ cutover/                        상황판 모듈 (Spring Boot 앱)
   ├─ build.gradle
   ├─ db.yml.example               DB 연결정보 견본 → db.yml 로 복사해서 사용
   └─ src/main/
      ├─ java/com/cutover/
      │  ├─ CutoverApplication.java
      │  ├─ BoardController.java, BoardRepository.java   시나리오 · 진행 이력 API
      │  ├─ DataSourceConfig.java                        DB 여러 개 (H2 / alm / scheduler)
      │  ├─ chat/    ChatSource(인터페이스), ChatMessage, ChatMonitor, 샘플 구현
      │  ├─ alm/     DefectSource(인터페이스), Defect, DefectMonitor, 예시·샘플 구현
      │  └─ batch/   BatchSource(인터페이스), BatchJob, BatchController, 예시·샘플 구현
      └─ resources/
         ├─ application.yml
         ├─ schema.sql
         └─ static/index.html      화면 전체
```

---

## 빌드 · 실행

```bash
./gradlew :cutover:bootJar                       # Windows: gradlew.bat :cutover:bootJar
java -jar cutover/build/libs/cutover-1.0.0.jar
```

브라우저에서 `http://서버주소:8080` 으로 접속합니다. 다른 PC에서 접속하려면 서버 방화벽에서 8080 포트를 열어야 합니다.

- 포트 변경: `--server.port=9090`
- 데이터: 실행 폴더의 `data/cutover.mv.db` (H2 파일). 이 파일만 복사하면 백업입니다.
- 화면 미리보기용 가짜 데이터: `--alm.sample=true --batch.sample=true`

### 폐쇄망 빌드

1. 사내 Nexus 주소를 **각자 PC의** `%USERPROFILE%\.gradle\gradle.properties` 에 넣습니다 (저장소에는 올리지 않음).
   ```
   NEXUS_URL=https://(사내 Nexus)/repository/maven-public/
   ```
   `NEXUS_URL` 이 있으면 라이브러리·Spring Boot 플러그인을 그 저장소에서만 받습니다.
2. Gradle 본체(8.8)는 다음 중 하나로 받습니다.
   - STS(Eclipse)에서 로컬 Gradle 설치를 사용하도록 설정
   - 회사 PC에서만 `gradle/wrapper/gradle-wrapper.properties` 의 `distributionUrl` 을 사내 주소로 변경 (커밋하지 않기)
   - 회사 멀티모듈 프로젝트에 넣어 빌드하면 그 프로젝트의 Gradle 설정을 사용

---

## 설정

### application.yml (jar 안의 기본값)

| 항목 | 기본값 | 설명 |
|---|---|---|
| `server.port` | 8080 | |
| `spring.datasource.url` | `jdbc:h2:file:./data/cutover` | 이 서비스 DB |
| `datasource.alm.*`, `datasource.scheduler.*` | H2 메모리 (임시값) | ALM · 잡 스케줄러 DB |
| `chat.poll-ms` | 10000 | 메신저 조회 주기(ms) |
| `chat.sample-file` | (없음) | 메신저 API 없이 시험할 파일 (`HH:mm\|보낸사람\|메시지` 한 줄씩) |
| `alm.poll-ms` | 60000 | 결함 조회 주기(ms) |
| `alm.example` / `batch.example` | false | 예시 구현체(SQL 조회) 사용 여부 |
| `alm.test-round` | 최종이행 사전수행 | 예시 결함 조회의 테스트차수 조건 |
| `cutover.scan-packages` | (없음) | 다른 모듈의 구현 클래스를 찾을 패키지 (쉼표로 여러 개) |

로그 파일이 필요하면 `logging.file.name: ./logs/cutover.log` 를 추가합니다.

### db.yml (운영 정보, 커밋하지 않음)

`cutover/db.yml.example` 을 실행 폴더에 `db.yml` 로 복사해서 고칩니다. 있으면 application.yml 값을 덮어씁니다. **다시 빌드할 필요 없이 파일만 바꾸고 재시작**하면 됩니다. `db.yml` 은 `.gitignore` 에 있습니다.

```yaml
datasource:
  alm:
    url: jdbc:oracle:thin:@host:1521/SERVICE
    username: user
    password: pass
    driver-class-name: oracle.jdbc.OracleDriver
  scheduler:
    url: ...
cutover:
  scan-packages: com.example.alm, com.example.batch
```

JDBC 드라이버는 build.gradle 에 추가합니다 (예: `runtimeOnly 'com.oracle.database.jdbc:ojdbc11'`).

코드에서 각 DB 사용:

```java
@Qualifier("almJdbcTemplate") JdbcTemplate alm          // @Qualifier("almDataSource") DataSource
@Qualifier("schedulerJdbcTemplate") JdbcTemplate sch
JdbcTemplate jdbc                                        // 이름 없이 주입하면 이 서비스 H2
```

---

## 사용법

### 1. 시나리오 등록 (관리자 → ①)

엑셀 시나리오 시트에서 **헤더 행부터** 범위를 복사해 붙여넣고, 미리보기를 확인한 뒤 저장합니다.

- 헤더 이름으로 열을 찾습니다: 시나리오ID, Level, 시작일자, 시작시간, 소요시간, 종료일자, 종료시간, 담당팀, 보고자, 확인자, 선행, 작업 내용.
- 헤더 없이 데이터만 복사해도 시나리오ID 열 위치를 기준으로 나머지 열을 맞춥니다.
- 병합 셀(복사 시 빈칸이나 `00년 01월 00일`로 나오는 칸)은 윗행 일정을 이어받습니다.
- Level 1(단계명, ID 없음)·Level 2 행은 시작/종료 표시 행 두 줄을 한 단계로 묶습니다.
- 종료일자가 시작보다 이르거나 2일 넘게 차이 나면 오타로 보고 시작+소요시간으로 계산합니다 (미리보기에 ⚠ 표시).
- **필터·정렬을 모두 풀고** 원래 순서대로 복사해야 합니다 (행 순서로 단계 소속을 정함).
- DRM 없는 파일은 엑셀 파일 업로드도 가능합니다.

### 2. 진행상황 반영 (관리자 → ②)

메신저 대화를 복사해 붙여넣고 [반영]을 누릅니다.

- 메시지에서 등록된 시나리오ID를 찾고, `【단계명】` 으로 Level 1 단계를 찾습니다.
- 상태: `작업요청`·`시작`·`착수` → 진행, `완료`·`종료` → 완료, `오류`·`실패`·`지연`·`중단`·`이슈` → 이슈. 【】 안의 작업명은 상태 판단에서 제외합니다.
- 시각은 메시지에 붙은 `오전 10:31` 같은 시각을 씁니다 (같은 줄 또는 다음 줄).
- 같은 ID가 여러 팀에 있으면 메시지 속 보고자·팀명으로 구분합니다.
- 같은 내용을 다시 붙여넣어도 중복으로 쌓이지 않습니다 (대화방 전체를 다시 붙여넣어도 됨).
- 등록되지 않은 ID나 대상을 정할 수 없는 메시지는 "미처리"로 보여줍니다.

### 3. 선행 조건

엑셀 `선행` 칸 의미: 앞 작업이 끝나야 시작할 수 있음.

- `O` → 계획상 이 작업 시작 전에 끝나는 작업 전부가 선행
- 시나리오ID 또는 Level 1 단계명 → 그 작업·단계만 선행
- `병행`, `-` → 선행 없음

선행이 끝나기 전에 시작 보고가 오면 **선행위반**으로 표시합니다.

### 4. 상태 수정 · 초기화 (관리자 → ③ ④)

잘못 반영된 이력은 ③에서 작업을 찾아 상태를 바꾸거나 이력을 지웁니다. ④ [진행상황 처음으로 되돌리기]는 진행 이력만 모두 지우고 시나리오는 남깁니다 (먼저 CSV로 백업 권장).

---

## 메신저 · ALM 결함 · 잡 스케줄러 배치 연결

조회·주기·화면·건수·오류 표시는 모두 만들어져 있고, **조회 부분만 인터페이스 구현 클래스 하나로 연결**합니다. 구현이 없으면 화면에 "연동 안 됨"이 나옵니다.

| 기능 | 인터페이스 | 돌려줄 객체 | 예시 구현 |
|---|---|---|---|
| 메신저 진행 보고 | `com.cutover.chat.ChatSource` | `ChatMessage` | `SampleChatSource` (파일) |
| 결함 | `com.cutover.alm.DefectSource` | `Defect` | `ExampleAlmDefectSource` |
| 배치 | `com.cutover.batch.BatchSource` | `BatchJob` | `ExampleSchedulerBatchSource` |

### 방법 A — 다른 모듈의 조회 클래스 사용

```java
@Component
public class AlmDefectSource implements DefectSource {
    private final AlmRepository alm;                 // 다른 모듈의 조회 클래스
    public AlmDefectSource(AlmRepository alm) { this.alm = alm; }

    @Override
    public List<Defect> fetch() {
        return alm.selectDefectList().stream().map(r -> {
            Defect d = new Defect();
            d.id = r.getDefcNo();                    // 결함번호 (필수)
            d.title = r.getDefcTitle();
            d.status = r.getDefcStat();              // 결함등록 / 결함조치 / 재처리 / 결함종료
            d.occurredAt = r.getOccrDt();            // LocalDateTime
            return d;
        }).toList();
    }
}
```

- 클래스가 `com.cutover` 밖의 패키지에 있으면 `db.yml` 의 `cutover.scan-packages` 에 그 패키지를 적습니다.
- 모듈 의존성은 회사 쪽 루트 build.gradle 에 추가하면 `cutover/build.gradle` 을 고치지 않아도 됩니다.
  ```gradle
  project(':cutover') { dependencies { implementation project(':alm-core') } }
  ```

### 메신저 연결

```java
@Component
public class MessengerChatSource implements ChatSource {
    private final MessengerClient messenger;         // 다른 모듈의 메신저 API 클래스
    public MessengerChatSource(MessengerClient messenger) { this.messenger = messenger; }

    @Override
    public List<ChatMessage> fetch() {
        return messenger.getMessages("도상", LocalDate.now()).stream()
                .map(m -> new ChatMessage(m.getMsgId(), m.getSenderName(), m.getContent(), m.getSendDt()))
                .toList();
    }
}
```

- **ChatMessage**: `id` 메시지ID (중복 판단, 없으면 보낸사람+시각+내용) · `sender` 보낸사람 · `text` 내용(필수) · `sentAt` 보낸 시각(`LocalDateTime`, 실제 시작·종료 시각으로 사용) · `room` 방 이름(선택)
- 서버가 10초마다(`chat.poll-ms`) 조회해서 새 메시지만 모아 두고, 열려 있는 화면이 붙여넣기와 **같은 규칙**으로 반영합니다. 그날 메시지 전체를 매번 돌려줘도 됩니다 (같은 ID는 건너뜀).
- 화면이 하나도 열려 있지 않으면 쌓아 두었다가, 누군가 접속하면 그때 반영합니다. 시각은 `sentAt` 을 쓰므로 늦게 반영해도 실제 시각이 맞습니다.
- 관리자 페이지 2번 아래에 연동 상태(마지막 조회, 수신·반영 건수, 조회 오류)와 **메신저 미처리** 목록이 나옵니다.
- 진행상황 초기화 이전에 보낸 메시지는 다시 반영하지 않습니다 (서버를 재시작해도 유지).
- 시험: `--chat.sample-file=chat-sample.txt` 로 실행하면 파일의 줄(`10:31|홍길동|【SMain-...】 작업 시작 하겠습니다.`)을 조회할 때마다 한 줄씩 받은 것처럼 반영합니다.

### 방법 B — SQL 로 직접 조회 (예시 구현체)

`ExampleAlmDefectSource` / `ExampleSchedulerBatchSource` 의 SQL 에서 테이블·컬럼명만 실제 이름으로 바꾸고(별칭 `AS id` 등은 유지), `db.yml` 에 DB 접속정보와 `alm.example: true` / `batch.example: true` 를 넣습니다.

### 필드

**Defect** (ALM 결함목록 순서): `id` 결함번호 · `stage` 결함발생단계 · `project` 프로젝트구분 · `bizLv1` / `bizLv2` 업무LV1·2 · `menu` 대메뉴 · `title` 결함제목 · `checkTarget` 점검대상여부 · `status` 결함상태 · `screenChecker` 화면점검담당자 · `occurredAt` / `dueAt` / `resolvedAt` 발생·처리예정·해결시점 · `fixer` 결함조치담당자 · `severity` 심각도 · `type` 결함유형 · `screenNo` 화면번호 · `testRound` 테스트차수

- 결함상태에 "종료"가 들어가거나 해결시점이 있으면 종료로 봅니다.
- 서버가 켜진 뒤 새로 나타난 결함은 30분간 "신규"로 표시합니다 (첫 조회 때 있던 것은 신규 아님).

**BatchJob**: `id` 작업ID · `name` 작업명 · `group` 그룹 · `status` 상태 원문 · `plannedAt` / `startAt` / `endAt` · `returnCode` · `server` · `scenarioId` · `message` · `extra` (이름→값, 그대로 열로 표시)

- 상태 원문으로 대기·실행중·정상·실패를 자동 판정합니다 (`비정상`·`오류`·`FAIL` → 실패, `실행`·`RUN` → 실행중, `정상`·`완료`·`종료` → 정상). 다르면 `b.result = BatchJob.Result.FAILED` 처럼 직접 지정합니다.
- 값이 하나도 없는 열은 화면에서 숨깁니다.

---

## 다른 멀티모듈 프로젝트에 넣기

1. `cutover` 폴더를 그 프로젝트 루트 아래에 복사합니다.
2. 그 프로젝트 `settings.gradle` 에 `include 'cutover'` 를 추가합니다.
3. `gradlew :cutover:bootJar` 로 빌드합니다.

Spring Boot 플러그인은 모듈 build.gradle 안에서 `NEXUS_URL` 로 직접 받으므로 상위 프로젝트 설정을 바꿀 필요가 없습니다.

---

## 반입(폐쇄망으로 옮기기) 절차

회사 전용인 것은 `cutover` 폴더 밖에 둡니다. 그러면 반입할 때 `cutover` 폴더를 통째로 바꿔도 됩니다.

| 회사 전용 | 둘 곳 |
|---|---|
| ChatSource / DefectSource / BatchSource 구현 | 회사 모듈 (회사 패키지 그대로) |
| DB 접속정보, `cutover.scan-packages` | 실행 폴더의 `db.yml` |
| Nexus 주소 | `%USERPROFILE%\.gradle\gradle.properties` |
| 모듈 의존성 | 회사 쪽 루트 build.gradle 의 `project(':cutover') { ... }` |

### 밖에서: 반입 파일 만들기

```
make-bundle.bat          지난 반입 이후 변경분만   (Linux/Mac: ./make-bundle.sh)
make-bundle.bat --full   전체
```

`export\` 폴더에 두 파일이 생깁니다.

- `cutover-날짜.bundle` — git 이력 (처음엔 전체, 이후엔 지난 반입 이후 커밋만)
- `cutover-날짜.zip` — `cutover` 모듈 폴더만

지난 반입 시점은 태그 `last-export` 로 기억하고 원격(origin)에 push 합니다. 실행할 때 원격의 태그를 먼저 받아오므로 다른 PC나 새로 clone 한 저장소에서도 이어서 변경분만 만듭니다. 원격에 접속할 수 없으면 로컬 태그만 씁니다. 반입 쪽에서 중간 파일을 놓쳤으면 `--full` 로 다시 만듭니다.

### 안에서: 받기

git 을 쓸 수 있으면:

```
처음:     git clone -b main cutover-날짜.bundle cutover-control-center
다음부터: git fetch cutover-날짜.bundle main:outside
          git merge outside
```

받은 뒤(또는 zip 을 푼 뒤) `cutover` 폴더를 회사 프로젝트로 복사합니다. `db.yml` 과 빌드 결과물은 지우지 않습니다.

```
robocopy cutover-control-center\cutover D:\회사프로젝트\cutover /MIR /XF db.yml /XD build
```

---

## 주의

- 이 저장소는 공개 저장소입니다. **회사명·내부 주소·실명·접속정보를 커밋하지 마세요.** 회사 정보는 `db.yml` 과 사용자 gradle.properties 에만 둡니다.
- 관리자 페이지에 로그인이 없습니다. 접속 가능한 사람은 누구나 시나리오 교체·초기화를 할 수 있습니다.
- 실제 메신저 복사 형식이 다르면 "미처리" 목록을 확인하고 파싱 규칙을 맞춰야 할 수 있습니다.
