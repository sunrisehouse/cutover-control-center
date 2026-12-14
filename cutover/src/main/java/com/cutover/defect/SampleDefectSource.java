package com.cutover.defect;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Fake data for trying the 결함 screen: run with --defect.sample=true. Not used otherwise. */
@Component
@ConditionalOnProperty(name = "defect.sample", havingValue = "true")
public class SampleDefectSource implements DefectSource {

    private int calls;

    private static Defect d(String id, String lv1, String lv2, String menu, String title, String status, String sev,
                            String chk, String fixer, LocalDateTime occ, LocalDateTime due, LocalDateTime done) {
        Defect d = new Defect();
        d.id = id; d.stage = "1차점검"; d.project = "Core"; d.bizLv1 = lv1; d.bizLv2 = lv2; d.menu = menu; d.title = title;
        d.status = status; d.severity = sev; d.checkTarget = "Y"; d.testRound = "최종이행 사전수행";
        d.screenChecker = chk; d.fixer = fixer; d.occurredAt = occ; d.dueAt = due; d.resolvedAt = done;
        return d;
    }

    @Override
    public List<Defect> fetch() {
        LocalDateTime t = LocalDateTime.now().withNano(0);
        List<Defect> list = new ArrayList<>(List.of(
                d("DEFC-0000000001", "코어2", "계좌/잔액", "매매/잔고", "잔고 조회 화면 금액 불일치", "결함등록", "상", "홍길동", "이영희", t.minusMinutes(22), t.plusMinutes(8), null),
                d("DEFC-0000000002", "코어1", "국내주식", null, "공시정보 조회 화면 오류", "결함조치", "중", "김철수", "박민수", t.minusMinutes(29), t.minusMinutes(5), null),
                d("DEFC-0000000003", "채널", "MTS", "홈", "로그인 후 공지 팝업 미노출", "결함종료", "하", "강하늘", "최지훈", t.minusMinutes(80), t.minusMinutes(40), t.minusMinutes(45))));
        if (++calls > 1) list.add(d("DEFC-0000000004", "코어1", "해외주식", "주문", "해외주식 주문가능금액 오류", "결함등록", "상", "홍길동", null, t, t.plusMinutes(30), null));
        return list;
    }
}
