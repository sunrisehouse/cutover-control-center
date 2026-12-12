package com.cutover.alm;

import java.util.List;

/**
 * Reads defects from ALM. Implement this once and register it as a Spring bean;
 * {@link DefectMonitor} calls {@link #fetch()} every minute (alm.poll-ms) and the
 * 결함 screen shows the result. Without an implementation the screen says "ALM 연동 안 됨".
 *
 * <pre>{@code
 * @Component
 * public class AlmDefectSource implements DefectSource {
 *
 *     private final AlmRepository alm;   // your existing ALM query class
 *
 *     public AlmDefectSource(AlmRepository alm) { this.alm = alm; }
 *
 *     @Override
 *     public List<Defect> fetch() {
 *         return alm.selectDefects().stream()
 *                 .map(r -> new Defect(r.getDefectNo(), r.getTitle(), r.getStatus(), r.getGrade(),
 *                         r.getOwner(), r.getScenarioId(), r.getRegDt(), "완료".equals(r.getStatus())))
 *                 .toList();
 *     }
 * }
 * }</pre>
 *
 * Put the class under package com.cutover (or a sub package) so Spring finds it.
 * If it throws, the screen keeps the last list and shows the error message.
 */
public interface DefectSource {

    /** All defects to show (open and closed). Called from a single background thread. */
    List<Defect> fetch() throws Exception;
}
