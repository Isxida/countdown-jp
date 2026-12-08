package jp.cdj;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpTest {
    @Test
    void prefersCloudflareVisitorAddress() {
        var req = new MockHttpServletRequest();
        req.setRemoteAddr("172.64.0.1");
        assertEquals("172.64.0.1", App.clientIp(req));
        req.addHeader("CF-Connecting-IP", "203.0.113.7");
        assertEquals("203.0.113.7", App.clientIp(req));
    }
}
