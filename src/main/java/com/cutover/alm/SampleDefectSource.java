package com.cutover.alm;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Fake data for trying the 결함 screen: run with --alm.sample=true. Not used otherwise. */
@Component
@ConditionalOnProperty(name = "alm.sample", havingValue = "true")
public class SampleDefectSource implements DefectSource {

    private int calls;

    @Override
    public List<Defect> fetch() {
        LocalDateTime t = LocalDateTime.now();
        List<Defect> list = new ArrayList<>(List.of(
                new Defect("D-1001", "계좌 조회 화면 잔고 불일치", "조치중", "상", "개발팀 정T01", "SMain-ASIS02-T01-1", t.minusMinutes(50), false),
                new Defect("D-1002", "KEYMAP 데이터 건수 차이", "등록", "상", "데이터 전환 라", "SMain-MIG03-T01-2", t.minusMinutes(12), false),
                new Defect("D-1003", "로그인 후 공지 팝업 미노출", "완료", "하", "개발팀 정T02", null, t.minusMinutes(90), true)));
        if (++calls > 1) list.add(new Defect("D-1004", "FEP 전문 응답 지연", "등록", "중", "운영팀 을", null, t, false));
        return list;
    }
}
