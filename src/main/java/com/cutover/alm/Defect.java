package com.cutover.alm;

import java.time.LocalDateTime;

/**
 * One defect shown on the ALM monitoring screen.
 * Only id is required; leave any other field null if ALM does not have it.
 *
 * @param id         defect number (unique key, used to detect new defects)
 * @param title      defect title
 * @param status     status text as ALM shows it (e.g. "등록", "조치중", "완료")
 * @param severity   severity / grade text (e.g. "상", "중", "하")
 * @param assignee   person or team in charge
 * @param scenarioId related cutover scenario ID, if any (e.g. "SMain-MIG03-T01-1")
 * @param createdAt  registered time in ALM
 * @param closed     true when the defect is finished (counted as 처리완료, not 미처리)
 */
public record Defect(
        String id,
        String title,
        String status,
        String severity,
        String assignee,
        String scenarioId,
        LocalDateTime createdAt,
        boolean closed) {
}
