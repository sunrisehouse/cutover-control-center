package com.cutover.defect;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 예시 구현체 — 결함관리 DB 를 직접 조회해서 결함 화면에 보여줍니다.
 * 켜기: application.yml / db.yml 에 defect.example: true  (기본은 꺼짐)
 * 쓰는 법: SQL 의 테이블·컬럼명만 실제 결함관리 시스템에 맞게 바꾸면 됩니다 (별칭은 그대로 두세요).
 *
 * 다른 모듈의 조회 클래스를 그대로 쓰려면 아래처럼 바꾸면 됩니다 (이 경우 SQL 은 필요 없음).
 * <pre>{@code
 * @Component
 * public class TrackerDefectSource implements DefectSource {
 *     private final DefectRepository repo;                       // 다른 모듈의 조회 클래스
 *     public TrackerDefectSource(DefectRepository repo) { this.repo = repo; }
 *     public List<Defect> fetch() {
 *         return repo.selectDefectList().stream().map(r -> {
 *             Defect d = new Defect();
 *             d.id = r.getDefcNo();  d.title = r.getDefcTitle();  d.status = r.getDefcStat();
 *             return d;
 *         }).toList();
 *     }
 * }
 * }</pre>
 */
@Component
@ConditionalOnProperty(name = "defect.example", havingValue = "true")
public class ExampleJdbcDefectSource implements DefectSource {

    // TODO 실제 결함관리 시스템 테이블·컬럼명으로 교체 (결함 목록 화면과 같은 조건)
    private static final String SQL = """
            SELECT DEFC_NO          AS id,             -- 결함번호
                   OCCR_STEP_NM     AS stage,          -- 결함발생단계
                   PRJT_GBN_NM      AS project,        -- 프로젝트구분
                   BIZ_LV1_NM       AS biz_lv1,        -- 업무LV1
                   BIZ_LV2_NM       AS biz_lv2,        -- 업무LV2
                   MENU_NM          AS menu,           -- 대메뉴
                   DEFC_TITLE       AS title,          -- 결함제목
                   CHK_TRGT_YN      AS check_target,   -- 점검대상여부
                   DEFC_STAT_NM     AS status,         -- 결함상태
                   SVRT_NM          AS severity,       -- 심각도
                   DEFC_TYPE_NM     AS type,           -- 결함유형
                   TEST_ROUND_NM    AS test_round,     -- 테스트차수
                   SCRN_NO          AS screen_no,      -- 화면번호
                   SCRN_CHKR_NM     AS screen_checker, -- 화면점검담당자
                   ACT_CHRG_NM      AS fixer,          -- 결함조치담당자
                   OCCR_DTM         AS occurred_at,    -- 결함발생시점
                   PRCS_PLAN_DTM    AS due_at,         -- 결함처리예정시점
                   RSLV_DTM         AS resolved_at     -- 결함해결시점
              FROM TB_DEFECT
             WHERE TEST_ROUND_NM = ?
            """;

    private final JdbcTemplate jdbc;
    private final String testRound;

    public ExampleJdbcDefectSource(@Qualifier("defectJdbcTemplate") JdbcTemplate jdbc,
                                  @Value("${defect.test-round:최종이행 사전수행}") String testRound) {
        this.jdbc = jdbc;
        this.testRound = testRound;
    }

    @Override
    public List<Defect> fetch() {
        return jdbc.query(SQL, (rs, i) -> {
            Defect d = new Defect();
            d.id = rs.getString("id");
            d.stage = rs.getString("stage");
            d.project = rs.getString("project");
            d.bizLv1 = rs.getString("biz_lv1");
            d.bizLv2 = rs.getString("biz_lv2");
            d.menu = rs.getString("menu");
            d.title = rs.getString("title");
            d.checkTarget = rs.getString("check_target");
            d.status = rs.getString("status");
            d.severity = rs.getString("severity");
            d.type = rs.getString("type");
            d.testRound = rs.getString("test_round");
            d.screenNo = rs.getString("screen_no");
            d.screenChecker = rs.getString("screen_checker");
            d.fixer = rs.getString("fixer");
            d.occurredAt = time(rs, "occurred_at");
            d.dueAt = time(rs, "due_at");
            d.resolvedAt = time(rs, "resolved_at");
            return d;
        }, testRound);
    }

    /** DATE/TIMESTAMP column → LocalDateTime (null safe). If the column is text, parse it here instead. */
    static LocalDateTime time(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime();
    }
}
