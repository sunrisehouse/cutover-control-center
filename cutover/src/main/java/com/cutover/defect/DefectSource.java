package com.cutover.defect;

import java.util.List;

/**
 * Reads defects from the ALM (Application Lifecycle Management) system. Implement this once and register it as a Spring bean;
 * {@link DefectMonitor} calls {@link #fetch()} every minute (defect.poll-ms) and the
 * 결함 screen shows the result. Without an implementation the screen says "ALM 연동 안 됨".
 *
 * <pre>{@code
 * @Component
 * public class TrackerDefectSource implements DefectSource {
 *
 *     private final DefectRepository repo;   // your existing ALM query class
 *
 *     public TrackerDefectSource(DefectRepository repo) { this.repo = repo; }
 *
 *     @Override
 *     public List<Defect> fetch() {
 *         return repo.selectDefectList("최종이행 사전수행").stream().map(r -> {
 *             Defect d = new Defect();
 *             d.id = r.getDefcNo();             // 결함번호
 *             d.title = r.getDefcTitle();       // 결함제목
 *             d.status = r.getDefcStat();       // 결함상태
 *             d.bizLv1 = r.getBizLv1();         // 업무LV1
 *             d.screenChecker = r.getChkr();    // 화면점검담당자
 *             d.occurredAt = r.getOccrDt();     // 결함발생시점
 *             d.dueAt = r.getDueDt();           // 결함처리예정시점
 *             d.resolvedAt = r.getRslvDt();     // 결함해결시점
 *             return d;                         // other fields: see Defect
 *         }).toList();
 *     }
 * }
 * }</pre>
 *
 * Put the class under package com.cutover, or list its package in cutover.scan-packages (db.yml).
 * If it throws, the screen keeps the last list and shows the error message.
 */
public interface DefectSource {

    /** All defects to show (open and closed). Called from a single background thread. */
    List<Defect> fetch() throws Exception;
}
