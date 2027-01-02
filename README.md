# 이행 시나리오 상황판 (cutover-control-center)

오픈(이행) 시나리오가 계획대로 진행되는지 여러 사람이 같은 화면으로 보는 웹 서비스입니다.

- 엑셀로 관리하는 이행 시나리오를 **복사·붙여넣기**로 등록합니다 (DRM 파일도 가능).
- 메신저에 올라온 진행 보고를 **복사·붙여넣기**하면 실제 시작·종료 시각과 상태가 반영됩니다.
- 사내 메신저 API 를 연결하면 진행 보고가 **자동으로** 반영됩니다 (붙여넣기와 같은 규칙).
- ALM(Application Lifecycle Management, WBS·프로그램 실적·결함 관리) 시스템의 결함과 잡 스케줄러(Job Scheduler)의 이행 대상 배치를 함께 모니터링합니다 (조회 부분은 인터페이스로 연결).

## 목차

- [빠른 시작](#빠른-시작)
- [화면](#화면)
- [기술 스택](#기술-스택)
- [구성도](#구성도)
- [프로젝트 구조](#프로젝트-구조)
- [빌드 · 실행](#빌드--실행)
- [설정](#설정)
- [사용법](#사용법)
- [메신저 · 결함 · 잡 스케줄러 배치 연결](#메신저--결함--잡-스케줄러-배치-연결)
- [REST API](#rest-api)
- [데이터 저장](#데이터-저장)
- [다른 멀티모듈 프로젝트에 넣기](#다른-멀티모듈-프로젝트에-넣기)
- [반입(폐쇄망으로 옮기기) 절차](#반입폐쇄망으로-옮기기-절차)
- [개발 가이드](#개발-가이드)
- [문제 해결](#문제-해결)
- [주의](#주의)

---

## 빠른 시작

필요한 것: **JDK 17 이상**. Gradle 은 wrapper(`gradlew`)가 받아옵니다.

```bash
git clone -b main https://github.com/sunrisehouse/cutover-control-center.git
cd cutover-control-center
./gradlew :cutover:bootRun --args='--defect.sample=true --batch.sample=true'
```

1. 브라우저에서 `http://localhost:8080/#admin` 을 엽니다.
2. ① 칸에 엑셀 시나리오를 붙여넣고 [시나리오 저장].
3. ② 칸에 메신저 진행 보고를 붙여넣고 [반영].
4. 상단 **상황판** 메뉴에서 결과를 봅니다. (`sample=true` 로 결함·배치 화면은 가짜 데이터가 나옵니다)

---

## 화면

| 메뉴 | 내용 |
|---|---|
| **상황판** | Level 1 → Level 2 → 작업까지 펼쳐 보는 막대 그래프(계획 vs 실제, 현재 시각 선) + 진행 중 작업 목록(Level 1·2 행도 작업으로 보고 진행률에도 포함, 보고로 시작된 작업 + 계획상 시작됐어야 하는데 보고 없는 "미착수" 작업). `전체 / 진행 중만` 선택 |
| **시나리오** | 시나리오 목록. ID·담당팀·보고자·확인자로 검색, 계획/실제 시작·종료, 소요, 차이(분), 상태별 건수 |
| **결함** | ALM 결함 목록. 1분마다 조회, 신규·미종료·처리예정 초과·상태별 건수 |
| **배치** | 잡 스케줄러 이행 대상 배치. 대기·실행중·정상·실패 건수, 실패 강조, 1분 자동 조회 |
| **전문** | Tmax 고정 길이 전문 조립 · 호출. 레이아웃대로 값 입력 → 자동 채움(문자 공백, 숫자 0) → 호출 → 응답을 레이아웃으로 잘라 보기 |
| **관리자** | ① 시나리오 등록(엑셀 붙여넣기) ② 진행상황 반영(채팅 붙여넣기) ③ 작업 상태 수정 · 일괄 완료(기준 시각까지 계획 종료인데 보고 없는 작업을 실제 시각 없이 완료 처리, 취소 가능) ④ 진행상황 초기화 · CSV 내보내기 |

여러 사람이 접속해도 같은 데이터를 봅니다. 화면은 5초마다 변경을 확인해 갱신합니다.

---

## 기술 스택

| 구분 | 사용 |
|---|---|
| 언어 · 런타임 | Java 17 (`options.release = 17`) |
| 서버 | Spring Boot 3.5.13 (Web, JDBC, Scheduling) |
| DB | H2 2.x 파일 모드 (이 서비스), 외부 DB 는 JDBC 로 추가 (ALM · 잡 스케줄러) |
| 빌드 | Gradle 8.8 (wrapper), 멀티모듈 |
| 화면 | HTML · CSS · JavaScript 파일 하나 (`index.html`, 외부 라이브러리 없음, 엑셀(.xlsx)도 직접 해석) |

---

## 구성도

```mermaid
flowchart LR
  subgraph 브라우저["브라우저 (index.html)"]
    UI[상황판 · 시나리오 · 결함 · 배치 · 관리자]
    P[채팅 해석기<br/>parseChat]
  end
  subgraph 서버["Spring Boot (cutover)"]
    B[BoardController<br/>시나리오 · 진행 이력]
    CM[ChatMonitor]
    DM[DefectMonitor]
    BC[BatchController]
  end
  H2[(H2 파일<br/>data/cutover.mv.db)]
  MSG[[사내 메신저 API<br/>ChatSource]]
  DT[[ALM<br/>DefectSource]]
  JS[[잡 스케줄러<br/>BatchSource]]

  UI -- 엑셀 · 채팅 붙여넣기 --> P --> B --> H2
  MSG -- 10초 --> CM -- 새 메시지 --> P
  DT -- 1분 --> DM --> UI
  JS -- 조회 시 --> BC --> UI
  B -- 5초마다 변경 확인 --> UI
```

- 채팅 해석은 **브라우저 한 곳**(`parseChat`)에서만 합니다. 붙여넣기와 메신저 자동 반영이 같은 규칙을 씁니다.
- 서버는 시나리오(JSON 한 덩어리)와 진행 이력(이벤트)을 저장하고, 상태(진행·완료·지연·선행위반 등)는 화면이 이벤트로부터 계산합니다.
- 외부 시스템(메신저 · ALM · 잡 스케줄러)은 인터페이스 뒤에 있어서, 구현 클래스만 바꾸면 됩니다.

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
      │  ├─ defect/  DefectSource(인터페이스), Defect, DefectMonitor, 예시·샘플 구현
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

브라우저에서 `http://서버주소:8080/` 으로 접속합니다. 다른 PC에서 접속하려면 서버 방화벽에서 8080 포트를 열어야 합니다.

- 포트 변경: `--server.port=9090`
- 데이터: 실행 폴더의 `data/cutover.mv.db` (H2 파일). 이 파일만 복사하면 백업입니다.
- 화면 미리보기용 가짜 데이터: `--defect.sample=true --batch.sample=true`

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
| `server.servlet.context-path` | (빈 값 = 루트) | 접속 경로. `/cutover` 처럼 주면 주소가 `http://서버:8080/cutover/` 로 바뀜 |
| `spring.datasource.url` | `jdbc:h2:file:./data/cutover` | 이 서비스 DB |
| `datasource.alm.*`, `datasource.scheduler.*` | H2 메모리 (임시값) | ALM · 잡 스케줄러 DB |
| `chat.poll-ms` | 10000 | 메신저 조회 주기(ms) |
| `chat.sample-file` | (없음) | 메신저 API 없이 시험할 파일 (`HH:mm\|보낸사람\|메시지` 한 줄씩) |
| `defect.poll-ms` | 60000 | 결함 조회 주기(ms) |
| `defect.example` / `batch.example` | false | 예시 구현체(SQL 조회) 사용 여부 |
| `defect.test-round` | 최종이행 사전수행 | 예시 결함 조회의 테스트차수 조건 |
| `cutover.scan-packages` | (없음) | 다른 모듈의 구현 클래스를 찾을 패키지 (쉼표로 여러 개) |
| `cutover.import-dir` | `./import` | 관리자 화면 '서버 폴더에서 불러오기'로 읽을 파일 폴더 (xlsx·xlsm·txt·tsv·csv) |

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
  scan-packages: com.example.defect, com.example.batch
```

JDBC 드라이버는 build.gradle 에 추가합니다 (예: `runtimeOnly 'com.oracle.database.jdbc:ojdbc11'`).

코드에서 각 DB 사용:

```java
@Qualifier("almJdbcTemplate") JdbcTemplate alm          // @Qualifier("almDataSource") DataSource
@Qualifier("schedulerJdbcTemplate") JdbcTemplate scheduler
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
- **시나리오 이름**을 넣고 저장합니다 (예: 사전이행 사전준비, 사전이행, 본이행 사전준비, 본이행). 같은 이름이면 그 시나리오를 교체하고(맞는 작업의 진행 이력은 유지), 새 이름이면 시나리오가 추가됩니다. 저장된 시나리오 목록에서 삭제할 수 있습니다. 저장 단계에서 **버전**(예: v1.3)을 적을 수 있고, 엑셀 제목 행이나 파일명에 버전이 있으면 자동으로 채웁니다. 같은 이름으로 저장하려 하면 이전 버전과 비교한 변경 내역(추가·삭제·계획 변경·내용 변경)이 먼저 나옵니다.
- 화면 맨 위 **시나리오 선택**에서 체크로 여러 개를 고르거나 '전체 시나리오'를 고릅니다. 상황판은 그래프 하나이고, 둘 이상이면 시나리오가 한 줄씩 나와 눌러서 Level 1 → Level 2 → 작업 순으로 펼칩니다. [모두 접기] [모두 펼치기]로 한 번에 접고 펼칩니다. 목록에는 '시나리오' 열이 붙습니다.
- **파일에서 읽기**: ① 서버 `import` 폴더(`cutover.import-dir`)에 파일을 두고 '서버 폴더에서 불러오기' — 서버에서 내려받기만 하므로 PC 보안 프로그램의 첨부 차단을 받지 않습니다. ② 내 PC 파일 선택 (DRM 없는 xlsx, 또는 엑셀에서 '텍스트(탭으로 분리)'로 저장한 txt·tsv, csv). 텍스트 파일은 UTF-8·EUC-KR 모두 읽습니다.
- 저장할 때 서버로 보내는 데이터는 4KB 이하 조각으로 나눠 보냅니다 (PC 보안 프로그램의 첨부 차단 회피). 그래도 막히면 주소에 `?chunk=2000`처럼 붙여 더 작게 보냅니다.

### 2. 진행상황 반영 (관리자 → ②)

채팅은 붙여넣거나 Mattermost 연동으로 자동 반영합니다. 같은 시나리오ID가 여러 시나리오에 있으면 위에서 고른 시나리오에(여럿을 골랐으면 그중 지금 시각에 가장 가까운 것), '전체 시나리오'면 지금 시각에 가장 가까운 시나리오에 반영합니다. 진행상황 초기화도 고른 시나리오들의 이력만 지웁니다('전체 시나리오'면 모두).

메신저 대화를 복사해 붙여넣고 [반영]을 누릅니다.

- 메시지에서 등록된 시나리오ID를 찾고, `【단계명】` 으로 Level 1 단계를 찾습니다.
- 상태: `작업요청`·`시작`·`착수` → 진행, `완료`·`종료` → 완료. 그 밖의 말(오류·지연 등)은 상태를 바꾸지 않고 '미처리'로 남습니다. 【】 안의 작업명은 상태 판단에서 제외합니다.
- 시작·종료 행 짝: 시나리오ID 끝 번호만 다르고(예: `…-T01-1`, `…-T01-2`) 작업 내용·담당팀이 같은 행은 한 작업으로 봅니다(표시 `…-T01-1~2`). `T04-1~8` 처럼 번호가 여럿이면 작업 내용이 같은 행끼리 엑셀 순서대로 두 행씩 짝을 짓습니다(MOTP 1·2, EVIS 3·4 …). 시작 보고는 -1, 완료 보고는 -2 행에 들어와도 한 작업의 실제 시작·종료가 됩니다.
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

### 5. 전문 조립 · 호출 (전문 메뉴)

1. **레이아웃 관리**에 전문 정의서의 `항목명 · 길이 · 타입 · 기본값` 열을 붙여넣고 이름(예: `ASIS 요청`)을 붙여 저장합니다. 길이 열이 숫자가 아닌 줄(머리글)은 건너뜁니다. 타입이 `숫자 / N / 9` 로 시작하면 숫자 항목입니다.
2. 위에서 요청 레이아웃을 고르고 값을 입력합니다. 문자는 왼쪽 정렬 + 공백, 숫자는 오른쪽 정렬 + 0 으로 길이를 채웁니다. 한글은 2byte 로 셉니다. 길이를 넘으면 빨간색으로 표시되고 잘려서 들어갑니다.
3. **조립된 전문**에서 눈금(10byte 단위)과 항목별 색으로 위치를 확인합니다. [복사]로 전문만 복사할 수 있습니다.
4. 서비스명을 넣고 [호출] → 응답 레이아웃을 고르면 응답을 항목별로 잘라 보여 줍니다.
5. 기존 전문은 [전문 붙여넣어 분해]로 값 칸에 채울 수 있고, 최근 호출의 [불러오기]로 다시 보낼 수 있습니다.

레이아웃과 호출 이력(최근 200건)은 서버 DB 에 저장돼 같이 씁니다. 입력 중인 값은 각자 브라우저에 남습니다.

**Tmax 연결**: `com.tptool.TpClient` 를 구현한 클래스 하나(@Component)를 회사 모듈에 만들고, `cutover.scan-packages` 에 그 패키지를 적습니다. WebT(CARRAY) 예시는 `TpClient` 의 javadoc 에 있습니다. WebT 의존성과 Tmax 주소·포트는 회사 쪽 `build.gradle` · `db.yml` 에만 둡니다.

```yaml
tp:
  host: (Tmax 주소)      # 구현 클래스에서 @Value("${tp.host}") 로 사용
  port: (포트)
  charset: MS949         # 전문 인코딩
  timeout-ms: 30000
```
`--tp.sample=true` 로 띄우면 받은 전문을 그대로 돌려주는 시험용으로 화면을 확인할 수 있습니다.

---

## 메신저 · 결함 · 잡 스케줄러 배치 연결

조회·주기·화면·건수·오류 표시는 모두 만들어져 있고, **조회 부분만 인터페이스 구현 클래스 하나로 연결**합니다. 구현이 없으면 화면에 "연동 안 됨"이 나옵니다.

| 기능 | 인터페이스 | 돌려줄 객체 | 예시 구현 |
|---|---|---|---|
| 메신저 진행 보고 | `com.cutover.chat.ChatSource` | `ChatMessage` | `SampleChatSource` (파일) |
| 결함 | `com.cutover.defect.DefectSource` | `Defect` | `ExampleJdbcDefectSource` |
| 배치 | `com.cutover.batch.BatchSource` | `BatchJob` | `ExampleJdbcBatchSource` |

### 방법 A — 다른 모듈의 조회 클래스 사용

```java
@Component
public class TrackerDefectSource implements DefectSource {
    private final DefectRepository repo;                 // 다른 모듈의 조회 클래스
    public TrackerDefectSource(DefectRepository repo) { this.repo = repo; }

    @Override
    public List<Defect> fetch() {
        return repo.selectDefectList().stream().map(r -> {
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

**Mattermost 채널 (구현 포함):** 업무망 메신저의 보고를 복사해 개발망 Mattermost 채널 하나에 올리면, 서버가 그 채널을 주기적으로 읽어 반영합니다. `db.yml`에 아래를 넣으면 켜집니다 (`db.yml.example` 참고).

```yaml
mattermost:
  url: https://mattermost.example.com
  token: (개인 액세스 토큰 또는 봇 토큰)
  team: myteam            # 채널 주소 .../myteam/channels/cutover-report
  channel: cutover-report
```

- 글 하나에 여러 보고를 한꺼번에 붙여넣어도 됩니다. 붙여넣기와 같은 규칙으로 읽고, 같은 보고가 다시 올라와도 중복은 건너뜁니다.
- 보고 시각은 메시지 안의 시각(예: 오전 10:31)을 씁니다. Mattermost에 올린 시각을 쓰려면 `use-post-time: true`.
- 지난번 이후 바뀐 글만 묻고(`since`), 삭제된 글·시스템 메시지는 무시합니다. 주기는 `chat.poll-ms`(기본 10초).
- 반영은 열려 있는 화면(아무 화면)이 처리하므로, 상황판을 하나는 띄워 두세요. 조회 오류는 관리자 ② 아래에 표시됩니다.

**다른 메신저:** `ChatSource`를 직접 구현합니다.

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

`ExampleJdbcDefectSource` / `ExampleJdbcBatchSource` 의 SQL 에서 테이블·컬럼명만 실제 이름으로 바꾸고(별칭 `AS id` 등은 유지), `db.yml` 에 DB 접속정보와 `defect.example: true` / `batch.example: true` 를 넣습니다.

### 필드

**Defect** (ALM 결함 목록 순서): `id` 결함번호 · `stage` 결함발생단계 · `project` 프로젝트구분 · `bizLv1` / `bizLv2` 업무LV1·2 · `menu` 대메뉴 · `title` 결함제목 · `checkTarget` 점검대상여부 · `status` 결함상태 · `screenChecker` 화면점검담당자 · `occurredAt` / `dueAt` / `resolvedAt` 발생·처리예정·해결시점 · `fixer` 결함조치담당자 · `severity` 심각도 · `type` 결함유형 · `screenNo` 화면번호 · `testRound` 테스트차수

- 결함상태에 "종료"가 들어가거나 해결시점이 있으면 종료로 봅니다.
- 서버가 켜진 뒤 새로 나타난 결함은 30분간 "신규"로 표시합니다 (첫 조회 때 있던 것은 신규 아님).

**BatchJob**: `id` 작업ID · `name` 작업명 · `group` 그룹 · `status` 상태 원문 · `plannedAt` / `startAt` / `endAt` · `returnCode` · `server` · `scenarioId` · `message` · `extra` (이름→값, 그대로 열로 표시)

- 상태 원문으로 대기·실행중·정상·실패를 자동 판정합니다 (`비정상`·`오류`·`FAIL` → 실패, `실행`·`RUN` → 실행중, `정상`·`완료`·`종료` → 정상). 다르면 `b.result = BatchJob.Result.FAILED` 처럼 직접 지정합니다.
- 값이 하나도 없는 열은 화면에서 숨깁니다.

---

## REST API

모두 JSON 입니다. 화면이 쓰는 API 이고, 다른 시스템에서 호출해도 됩니다 (인증 없음).

| 메서드 · 경로 | 설명 |
|---|---|
| `GET /api/ver` | 변경 확인용 버전 `{ver, dver, cver, capplied}` (진행 이력 · 결함 · 메신저) |
| `GET /api/state` | 시나리오 + 진행 이력 전체 |
| `POST /api/scenario` | 시나리오 저장 `{"scenario":[...], "meta":{...}}` |
| `POST /api/events` | 진행 이력 추가 `[{k, s, t, txt, src}]` — 같은 (k, s, t) 는 건너뜀 |
| `POST /api/events/delete` | 진행 이력 삭제 `[id, ...]` |
| `POST /api/events/reset` | 진행 이력 전체 삭제 (시나리오는 유지) |
| `GET /api/chat?after=seq` | 메신저에서 받은 메시지 (기본: 아직 반영 안 된 것) + 연동 상태 |
| `POST /api/chat/applied` | 반영한 위치와 미처리 줄 `{upTo, bad:[...]}` |
| `POST /api/chat/refresh` | 메신저 즉시 조회 |
| `GET /api/defects` | 결함 마지막 조회 결과 |
| `POST /api/defects/refresh` | ALM 즉시 조회 |
| `GET /api/batches?refresh=true` | 잡 스케줄러 배치 (10초 캐시, `refresh=true` 면 새로 조회) |

진행 이력 필드: `k` 시나리오 키 · `s` 상태(`run` 진행, `done` 완료, `wait` 대기) · `t` 시각(epoch ms) · `txt` 원문 · `src` 출처(`chat`, `messenger`, `manual`).

---

## 데이터 저장

| 위치 | 내용 |
|---|---|
| H2 `kv` 테이블 | `data` 시나리오 JSON, `ver` 변경 버전, `chatResetAt` 마지막 진행상황 초기화 시각 |
| H2 `events` 테이블 | 진행 이력 (`UNIQUE(k, s, t)` 로 중복 방지) |
| 서버 메모리 | 메신저 수신 메시지, 결함 조회 결과, 배치 캐시 (재시작하면 다시 조회) |
| 브라우저 localStorage | 막대 그래프 보기(`전체 / 진행 중만`) 같은 개인 화면 설정 |

테이블은 `schema.sql` 로 시작할 때 만듭니다(이미 있으면 그대로). **백업은 서버를 끄고 `data/cutover.mv.db` 를 복사**하거나, 관리자 페이지의 CSV 내보내기를 씁니다.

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

받은 뒤(또는 zip 을 푼 뒤) `cutover` 폴더를 회사 프로젝트로 복사합니다. `db.yml`, 데이터, 빌드 결과물, 이클립스 설정 파일(`.project` 등)은 지우지 않습니다.

```
robocopy cutover-control-center\cutover D:\회사프로젝트\cutover /MIR /XF db.yml .project .classpath gradle.properties /XD build bin data import .settings .gradle
```

`springBootVersion` 처럼 회사에서만 쓰는 값은 `cutover` 폴더가 아니라 회사 프로젝트 **루트**의 `gradle.properties` 에 둡니다.

---

## 개발 가이드

**화면 디자인**: `index.html` 맨 위 `:root`의 CSS 변수(색·여백·모서리)로만 스타일을 정합니다. 현재는 밝은 테마입니다(구성은 Linear 계열, 색만 밝게).
디자인 규칙은 저장소의 Claude Code 스킬에 있습니다 — `.claude/skills/awesome-design-md/`(DESIGN.md 참고 자료: linear.app·sentry·vercel)와
`.claude/skills/design-taste-frontend/`(taste-skill 일부, MIT). 색을 바꿀 때는 JS 문자열에도 hex 대신 `var(--…)`를 쓰세요.

| 바꾸고 싶은 것 | 고칠 곳 |
|---|---|
| 화면 · 그래프 · 건수 | `cutover/src/main/resources/static/index.html` (HTML · CSS · JS 모두 이 파일) |
| 엑셀 열 인식 · 병합 셀 처리 | `index.html` 의 `buildScenario`, `readTsv`, `readXlsx` |
| 채팅 해석 규칙 (상태 단어, 시각) | `index.html` 의 `parseChat` |
| 상태 · 지연 · 선행 계산 | `index.html` 의 `derive` |
| 저장 · API | `BoardController`, `BoardRepository`, `schema.sql` |
| 외부 연동 | `chat/`, `defect/`, `batch/` 의 인터페이스 구현 |

- 실행: `./gradlew :cutover:bootRun` — 실행 위치가 `cutover/` 라서 `cutover/db.yml` 이 적용됩니다.
- 화면만 고칠 때는 서버를 재시작하지 않아도 브라우저 새로고침이면 되지만, jar 로 실행 중이면 다시 빌드해야 합니다.
- 자동 테스트는 아직 없습니다. 고친 뒤에는 샘플 실행(`--defect.sample=true --batch.sample=true --chat.sample-file=...`)으로 화면을 확인합니다.
- 브랜치: `main` 이 반입 기준입니다. 반입 파일은 `make-bundle` 로 `main` 에서 만듭니다.

---

## 문제 해결

| 증상 | 확인할 것 |
|---|---|
| "서버에 연결할 수 없습니다" | `index.html` 을 파일로 직접 열었는지 — 서버 주소(`http://서버:8080/`)로 접속해야 합니다 |
| 다른 PC 에서 접속 안 됨 | 서버 PC 방화벽에서 8080 포트 허용 |
| 빌드 시 라이브러리를 못 받음 | `NEXUS_URL` 설정(사용자 gradle.properties), Gradle 본체 다운로드 주소 |
| `Could not find ... spring-boot-gradle-plugin:3.5.13` | 사내 Nexus 에 그 버전이 없습니다. 같은 프로젝트의 다른 Spring Boot 모듈이 쓰는 버전(Nexus 에 있는 버전)을 루트 `gradle.properties` 에 `springBootVersion=3.x.x` 로 적습니다 (2.7.x ~ 3.x 동작). `cutover/build.gradle` 은 고치지 않아도 됩니다 |
| 엑셀 업로드가 안 됨 | DRM 파일입니다 — 엑셀에서 복사해 ① 칸에 붙여넣기 |
| 시작시간이 비거나 `00년 01월 00일` | 병합 셀입니다 — 윗행 일정을 이어받으므로 정상 |
| 채팅이 "미처리"로 빠짐 | 시나리오ID 가 등록돼 있는지, 상태 단어(시작·완료·오류 등)가 있는지 |
| 결함 · 배치 화면 "연동 안 됨" | 구현 클래스가 빈으로 등록됐는지, 다른 패키지면 `cutover.scan-packages` |
| 결함 · 배치 · 메신저 조회 오류 | 화면의 빨간 오류 문구, `db.yml` 접속정보, JDBC 드라이버 의존성 |
| `java ... ` 실행 시 포트 사용 중 | `--server.port=9090` 처럼 다른 포트 |

---

## 주의

- 이 저장소는 공개 저장소입니다. **회사명·내부 주소·실명·접속정보를 커밋하지 마세요.** 회사 정보는 `db.yml` 과 사용자 gradle.properties 에만 둡니다.
- 관리자 페이지에 로그인이 없습니다. 접속 가능한 사람은 누구나 시나리오 교체·초기화를 할 수 있습니다.
- 실제 메신저 복사 형식이 다르면 "미처리" 목록을 확인하고 파싱 규칙을 맞춰야 할 수 있습니다.
- 라이선스는 아직 정하지 않았습니다. 공개 저장소이므로 외부 사용을 허용하려면 `LICENSE` 파일을 추가하세요.
