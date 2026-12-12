package com.cutover.batch;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/** Fake data for trying the 배치 screen: run with --batch.sample=true. Not used otherwise. */
@Component
@ConditionalOnProperty(name = "batch.sample", havingValue = "true")
public class SampleBatchSource implements BatchSource {

    private static BatchJob b(String id, String name, String group, String status, LocalDateTime plan, LocalDateTime start, LocalDateTime end, String rc, String msg) {
        BatchJob j = new BatchJob();
        j.id = id; j.name = name; j.group = group; j.status = status; j.plannedAt = plan; j.startAt = start; j.endAt = end;
        j.returnCode = rc; j.server = "batch01"; j.message = msg; j.extra.put("작업유형", "이행");
        return j;
    }

    @Override
    public List<BatchJob> fetch() {
        LocalDateTime t = LocalDateTime.now().withSecond(0).withNano(0);
        return List.of(
                b("MIG_ACCT_001", "계좌 원장 이행", "계좌", "정상종료", t.minusMinutes(60), t.minusMinutes(58), t.minusMinutes(31), "0", null),
                b("MIG_ACCT_002", "계좌 잔고 검증", "계좌", "실행중", t.minusMinutes(30), t.minusMinutes(29), null, null, null),
                b("MIG_STK_010", "국내주식 체결 이행", "주식", "비정상종료", t.minusMinutes(45), t.minusMinutes(44), t.minusMinutes(20), "12", "ORA-01653: unable to extend table"),
                b("MIG_STK_011", "해외주식 잔고 이행", "주식", "대기", t.plusMinutes(20), null, null, null, null),
                b("MIG_FUND_001", "펀드 기준가 이행", "펀드", "정상종료", t.minusMinutes(50), t.minusMinutes(49), t.minusMinutes(40), "0", null));
    }
}
