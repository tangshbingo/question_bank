package com.bingo.user.service;

import com.bingo.common.error.BusinessException;
import com.bingo.common.error.ErrorCode;
import com.bingo.config.AppProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;

/**
 * 通过微信 jscode2session 接口换取小程序 openid。
 * 为便于联调，请求参数和原始响应会写入日志；其中包含 AppSecret、code、openid、session_key 等敏感信息。
 */
@Component
public class WechatJscode2SessionClient {
    private static final Logger log = LoggerFactory.getLogger(WechatJscode2SessionClient.class);
    private static final String DEFAULT_BASE_URL = "https://api.weixin.qq.com";
    private final AppProperties.Wechat wechat;
    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public WechatJscode2SessionClient(AppProperties properties) {
        this(properties.wechat(), DEFAULT_BASE_URL);
    }

    WechatJscode2SessionClient(AppProperties.Wechat wechat, String baseUrl) {
        this.wechat = wechat;
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(wechat.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(wechat.readTimeout());
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public String exchangeOpenId(String code) {
        if (!StringUtils.hasText(wechat.appId()) || !StringUtils.hasText(wechat.appSecret())) {
            log.error("WeChat login configuration is incomplete");
            throw unavailable();
        }
        Jscode2SessionResponse response;
        try {
            log.info("WeChat jscode2session request params: appid={}, secret={}, js_code={}, grant_type={}",
                    wechat.appId(), wechat.appSecret(), code, "authorization_code");
            // 微信该接口通常返回 text/plain，不能交给 Jackson 消息转换器直接按 JSON 读取。
            String body = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/sns/jscode2session")
                            .queryParam("appid", wechat.appId())
                            .queryParam("secret", wechat.appSecret())
                            .queryParam("js_code", code)
                            .queryParam("grant_type", "authorization_code")
                            .build())
                    .retrieve()
                    .body(String.class);
            log.info("WeChat jscode2session response body: {}", body);
            response = body == null ? null : objectMapper.readValue(body, Jscode2SessionResponse.class);
        } catch (RestClientException | IllegalArgumentException | JsonProcessingException ex) {
            log.warn("WeChat jscode2session request failed: {}", ex.getClass().getSimpleName());
            // 异常信息可能包含带 AppSecret 的完整 URL，因此不记录原始异常。
            throw unavailable();
        }
        if (response == null) {
            throw unavailable();
        }
        int errcode = response.errcode() == null ? 0 : response.errcode();
        if (errcode != 0) {
            log.warn("WeChat jscode2session rejected request with errcode={}", errcode);
            if (errcode == 40029 || errcode == 40163) {
                throw new BusinessException(ErrorCode.WECHAT_CODE_INVALID, HttpStatus.UNAUTHORIZED,
                        "微信登录凭证无效或已使用，请重试");
            }
            if (errcode == 45011) {
                throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, HttpStatus.TOO_MANY_REQUESTS,
                        "微信登录请求过于频繁，请稍后重试");
            }
            throw unavailable();
        }
        if (!StringUtils.hasText(response.openid())) {
            throw unavailable();
        }
        return response.openid();
    }

    private BusinessException unavailable() {
        return new BusinessException(ErrorCode.WECHAT_UNAVAILABLE, HttpStatus.BAD_GATEWAY,
                "微信登录服务暂时不可用，请稍后重试");
    }

    /**
     * 只读取登录所需字段，响应中的 session_key 与 unionid 不进入应用模型。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Jscode2SessionResponse(
            @JsonProperty("openid") String openid,
            @JsonProperty("errcode") Integer errcode,
            @JsonProperty("errmsg") String errmsg) {
    }
}
