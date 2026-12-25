package com.bingo.user.service;

import com.bingo.common.error.BusinessException;
import com.bingo.common.error.ErrorCode;
import com.bingo.config.AppProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WechatJscode2SessionClientTest {
    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void exchangesCodeForOpenIdWithoutUsingSessionKey() throws IOException {
        startServer("""
                {"openid":"openid-test","session_key":"must-not-leak","errcode":0,"errmsg":"ok"}
                """);
        assertThat(client().exchangeOpenId("code-test")).isEqualTo("openid-test");
    }

    @Test
    void acceptsJsonBodyWhenWechatReturnsTextPlainContentType() throws IOException {
        startServer("{\"openid\":\"openid-text-plain\",\"errcode\":0}", "text/plain; charset=utf-8");
        assertThat(client().exchangeOpenId("code-text-plain")).isEqualTo("openid-text-plain");
    }

    @Test
    void acceptsJsonBodyWhenWechatOmitsContentType() throws IOException {
        startServer("{\"openid\":\"openid-no-content-type\",\"errcode\":0}", null);
        assertThat(client().exchangeOpenId("code-no-content-type")).isEqualTo("openid-no-content-type");
    }

    @Test
    void mapsUsedCodeToStableUnauthorizedError() throws IOException {
        startServer("{\"errcode\":40163,\"errmsg\":\"code been used\"}");
        assertThatThrownBy(() -> client().exchangeOpenId("used-code"))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.WECHAT_CODE_INVALID);
                    assertThat(ex.getStatus().value()).isEqualTo(401);
                });
    }

    @Test
    void mapsWechatRateLimitToTooManyRequests() throws IOException {
        startServer("{\"errcode\":45011,\"errmsg\":\"api minute-quota reach limit\"}");
        assertThatThrownBy(() -> client().exchangeOpenId("limited"))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.TOO_MANY_REQUESTS);
                    assertThat(ex.getStatus().value()).isEqualTo(429);
                });
    }

    @Test
    void mapsUnknownWechatFailureToBadGateway() throws IOException {
        startServer("{\"errcode\":-1,\"errmsg\":\"system error\"}");
        assertThatThrownBy(() -> client().exchangeOpenId("failed"))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.WECHAT_UNAVAILABLE);
                    assertThat(ex.getStatus().value()).isEqualTo(502);
                });
    }

    private WechatJscode2SessionClient client() {
        AppProperties.Wechat wechat = new AppProperties.Wechat("test-app", "test-secret",
                Duration.ofSeconds(1), Duration.ofSeconds(1));
        return new WechatJscode2SessionClient(wechat, "http://localhost:" + server.getAddress().getPort());
    }

    private void startServer(String body) throws IOException {
        startServer(body, "text/plain");
    }

    private void startServer(String body, String contentType) throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/sns/jscode2session", exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            if (contentType != null) exchange.getResponseHeaders().add("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }
}