package com.cutover.batch;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 예시 구현체 — 잡 스케줄러 DB 를 직접 조회해서 배치 화면에 보여줍니다.
 * 켜기: application.yml / db.yml 에 batch.example: true  (기본은 꺼짐)
 * 쓰는 법: SQL 의 테이블·컬럼명만 실제 잡 스케줄러에 맞게 바꾸면 됩니다 (별칭은 그대로 두세요).
 *
 * 다른 모듈의 조회 클래스를 그대로 쓰려면 아래처럼 바꾸면 됩니다 (이 경우 SQL 은 필요 없음).
 * <pre>{@code
 * @Component
 * public class SchedulerBatchSource implements BatchSource {
 *     private final SchedulerRepository sch;                   // 다른 모듈의 조회 클래스
 *     public SchedulerBatchSource(SchedulerRepository sch) { this.sch = sch; }
 *     public List<BatchJob> fetch() {
 *         return sch.selectCutoverJobs().stream().map(r -> {
 *             BatchJob b = new BatchJob();
 *             b.id = r.getJobId();  b.name = r.getJobNm();  b.status = r.getStatNm();
 *             b.startAt = r.getStartDt();  b.endAt = r.getEndDt();
 *             return b;
 *         }).toList();
 *     }
 * }
 * }</pre>
 */
@Component
@ConditionalOnProperty(name = "batch.example", havingValue = "true")
public class ExampleSchedulerBatchSource implements BatchSource {

    // TODO 실제 잡 스케줄러 테이블·컬럼명으로 교체 (이행 대상 배치만 조회)
    private static final String SQL = """
            SELECT JOB_ID       AS id,           -- 작업ID
                   JOB_NM       AS name,         -- 작업명
                   GRP_NM       AS grp,          -- 그룹
                   STAT_NM      AS status,       -- 상태 (정상종료 / 비정상종료 / 실행중 / 대기 ...)
                   PLAN_DTM     AS planned_at,   -- 예정시각
                   START_DTM    AS start_at,     -- 시작시각
                   END_DTM      AS end_at,       -- 종료시각
                   RTN_CD       AS return_code,  -- 리턴코드
                   AGENT_NM     AS server,       -- 서버 / 에이전트
                   ERR_MSG      AS message       -- 오류 메시지
              FROM TB_JOB
             WHERE MIG_TRGT_YN = 'Y'
            """;

    private final JdbcTemplate jdbc;

    public ExampleSchedulerBatchSource(@Qualifier("schedulerJdbcTemplate") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<BatchJob> fetch() {
        return jdbc.query(SQL, (rs, i) -> {
            BatchJob b = new BatchJob();
            b.id = rs.getString("id");
            b.name = rs.getString("name");
            b.group = rs.getString("grp");
            b.status = rs.getString("status");
            b.plannedAt = time(rs, "planned_at");
            b.startAt = time(rs, "start_at");
            b.endAt = time(rs, "end_at");
            b.returnCode = rs.getString("return_code");
            b.server = rs.getString("server");
            b.message = rs.getString("message");
            // 화면에 더 보여줄 컬럼이 있으면: b.extra.put("에이전트", rs.getString("agent"));
            return b;
        });
    }

    static LocalDateTime time(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime();
    }
}
