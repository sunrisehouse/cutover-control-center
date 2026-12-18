package com.tptool;

/**
 * Tmax(TP) 서비스 호출. 구현 클래스 하나(@Component)만 만들면 '전문' 화면의 [호출] 이 동작합니다.
 * 입력·출력은 고정 길이 전문의 바이트 그대로입니다 (인코딩은 tp.charset, 기본 MS949).
 *
 * <p>WebT(CARRAY) 예시 — 회사 모듈에 두고 build.gradle 에 WebT 의존성을 추가하세요.
 * 메서드 이름은 WebT 버전에 따라 다를 수 있으니 WebT 문서로 확인하세요.
 * <pre>{@code
 * @Component
 * public class WebtTpClient implements TpClient {
 *     @Value("${tp.host}") String host;
 *     @Value("${tp.port}") int port;
 *
 *     public byte[] call(String service, byte[] input) throws Exception {
 *         WebtConnection conn = new WebtConnection(host, port);
 *         try {
 *             WebtRemoteService svc = new WebtRemoteService(service, conn);
 *             WebtBuffer req = svc.createCarrayBuffer();
 *             req.setBytes(input);
 *             WebtBuffer res = svc.tpcall(req);
 *             return res.getBytes();
 *         } finally {
 *             conn.close();
 *         }
 *     }
 * }
 * }</pre>
 */
public interface TpClient {
    byte[] call(String service, byte[] input) throws Exception;
}
