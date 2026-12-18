package com.tptool;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 화면 시험용 (--tp.sample=true): 받은 전문을 그대로 돌려줌. */
@Component
@ConditionalOnProperty(name = "tp.sample", havingValue = "true")
public class SampleTpClient implements TpClient {
    @Override
    public byte[] call(String service, byte[] input) throws Exception {
        Thread.sleep(120);
        return input;
    }
}
