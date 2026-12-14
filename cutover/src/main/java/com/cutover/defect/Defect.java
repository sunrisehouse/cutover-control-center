package com.cutover.defect;

import java.time.LocalDateTime;

/**
 * One defect (결함 목록 화면 row). Fill what you have; only id is required.
 * Fields are public so mapping is one line each:
 * <pre>{@code
 * Defect d = new Defect();
 * d.id = row.getDefcNo();          // 결함번호
 * d.title = row.getDefcTitle();    // 결함제목
 * d.status = row.getDefcStatNm();  // 결함상태: 결함등록 / 결함조치 / 재처리 / 결함종료
 * d.occurredAt = row.getOccrDt();  // 결함발생시점
 * }</pre>
 */
public class Defect {
    public String id;              // 결함번호 (unique, used to detect new defects)
    public String stage;           // 결함발생단계
    public String project;         // 프로젝트구분 (e.g. Core)
    public String bizLv1;          // 업무LV1
    public String bizLv2;          // 업무LV2
    public String menu;            // 대메뉴
    public String title;           // 결함제목
    public String checkTarget;     // 점검대상여부 (Y/N)
    public String status;          // 결함상태 (결함등록 / 결함조치 / 재처리 / 결함종료)
    public String severity;        // 심각도
    public String type;            // 결함유형
    public String testRound;       // 테스트차수
    public String screenNo;        // 화면번호
    public String screenChecker;   // 화면점검담당자
    public String fixer;           // 결함조치담당자
    public LocalDateTime occurredAt; // 결함발생시점
    public LocalDateTime dueAt;      // 결함처리예정시점
    public LocalDateTime resolvedAt; // 결함해결시점

    /** Finished: 결함종료 status or a resolved time. Override if your defect tracker uses other words. */
    public boolean isClosed() {
        return resolvedAt != null || (status != null && status.contains("종료"));
    }
}
