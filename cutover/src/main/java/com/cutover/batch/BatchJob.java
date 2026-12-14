package com.cutover.batch;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One cutover-target batch job from the job scheduler. Fill what you have; only id is required.
 * <pre>{@code
 * BatchJob b = new BatchJob();
 * b.id = r.getJobId();            // 작업ID
 * b.name = r.getJobNm();          // 작업명
 * b.status = r.getStatNm();       // 상태 text as the job scheduler shows it
 * b.startAt = r.getStartDt();     // 시작시각
 * b.endAt = r.getEndDt();         // 종료시각
 * b.extra.put("에이전트", r.getAgentNm());   // any other column you want on the screen
 * }</pre>
 */
public class BatchJob {

    /** Normalized state used for counts and colors. */
    public enum Result { WAIT, RUNNING, SUCCESS, FAILED, UNKNOWN }

    public String id;              // 작업ID
    public String name;            // 작업명
    public String group;           // 그룹 / 업무구분
    public String status;          // 상태 (원문)
    public Result result;          // leave null to guess from status text (see result())
    public LocalDateTime plannedAt; // 예정시각
    public LocalDateTime startAt;   // 시작시각
    public LocalDateTime endAt;     // 종료시각
    public String returnCode;      // 리턴코드
    public String server;          // 서버 / 에이전트
    public String scenarioId;      // 관련 이행 시나리오ID (있으면)
    public String message;         // 오류 메시지 등
    public Map<String, String> extra = new LinkedHashMap<>(); // 추가 컬럼 (이름 → 값), 화면에 그대로 표시

    /** result if set, otherwise guessed from status text. */
    public Result getResult() {
        if (result != null) return result;
        String s = status == null ? "" : status.toUpperCase();
        if (s.matches(".*(비정상|실패|오류|에러|ERROR|FAIL|ABEND).*")) return Result.FAILED;
        if (s.matches(".*(실행|수행중|진행|RUN).*")) return Result.RUNNING;
        if (s.matches(".*(정상|성공|완료|종료|SUCCESS|DONE|END|OK).*")) return Result.SUCCESS;
        if (s.matches(".*(대기|예약|WAIT|READY|HOLD).*")) return Result.WAIT;
        if (startAt == null) return Result.WAIT;
        return endAt == null ? Result.RUNNING : Result.UNKNOWN;
    }
}
