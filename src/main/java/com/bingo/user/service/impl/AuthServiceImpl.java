package com.bingo.user.service.impl;

import com.bingo.user.service.AuthService;
import com.bingo.user.service.UserService;
import com.bingo.user.service.WechatJscode2SessionClient;
import com.bingo.user.service.WechatUserProvisioner;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bingo.common.enums.Role;
import com.bingo.common.enums.UserStatus;
import com.bingo.common.error.BusinessException;
import com.bingo.config.AppProperties;
import com.bingo.security.JwtService;
import com.bingo.user.dto.AuthDtos;
import com.bingo.user.entity.SysUser;
import com.bingo.user.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * 用户注册、密码或微信登录、刷新令牌和退出登录。
 * 刷新令牌只保存于 Redis，刷新时立即删除旧值并签发新令牌，实现一次性轮换。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Service
public class AuthServiceImpl implements AuthService {
    /** Redis 刷新令牌键前缀，完整键为 auth:refresh:{token}。 */
    private static final String REFRESH_PREFIX = "auth:refresh:";

    /** 认证服务运行日志记录器；禁止记录密码、访问令牌和刷新令牌明文。 */
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final StringRedisTemplate redis;
    private final AppProperties properties;
    private final WechatJscode2SessionClient wechatAuthGateway;
    private final WechatUserProvisioner wechatUserProvisioner;

    public AuthServiceImpl(SysUserMapper userMapper, PasswordEncoder passwordEncoder, JwtService jwtService,
                       StringRedisTemplate redis, AppProperties properties, WechatJscode2SessionClient wechatAuthGateway,
                       WechatUserProvisioner wechatUserProvisioner) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.redis = redis;
        this.properties = properties;
        this.wechatAuthGateway = wechatAuthGateway;
        this.wechatUserProvisioner = wechatUserProvisioner;
    }

    @Transactional
    @Override
    public AuthDtos.TokenResponse register(AuthDtos.RegisterRequest request) {
        String username = request.username().trim();
        // 先做可读的业务校验；并发注册时仍由数据库唯一索引兜底。
        if (userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username)) > 0) {
            throw BusinessException.conflict("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname() == null || request.nickname().isBlank() ? username : request.nickname().trim());
        user.setRole(Role.USER);
        user.setStatus(UserStatus.ACTIVE);
        OffsetDateTime now = OffsetDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            // 必须继续抛出运行时异常，让 @Transactional 事务回滚，不能吞掉数据库唯一键异常。
            throw BusinessException.conflict("用户名已存在");
        }
        log.info("User registered userId={} username={}", user.getId(), user.getUsername());
        return issue(user);
    }

    @Override

    public AuthDtos.TokenResponse login(AuthDtos.LoginRequest request) {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, request.username().trim()));
        // 微信用户没有密码，与不存在的用户名使用同一错误，避免暴露账号来源。
        if (user == null || !StringUtils.hasText(user.getPasswordHash())
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            // 失败日志只记录用户名，不记录用户提交的密码。
            log.warn("Password login failed username={}", request.username().trim());
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        if (user.getStatus() != UserStatus.ACTIVE) throw BusinessException.forbidden("账号已停用");
        log.info("User login succeeded userId={} username={} source=PASSWORD", user.getId(), user.getUsername());
        return issue(user);
    }

    /**
     * 微信用户首次登录自动建号，后续通过 openid 复用同一账号。
     * 本方法不开启外层事务，使并发唯一键冲突后的重新查询不受失败事务污染。
     */
    @Override
    public AuthDtos.TokenResponse wechatLogin(AuthDtos.WechatLoginRequest request) {
        String openid = wechatAuthGateway.exchangeOpenId(request.code().trim());
        SysUser user = findByOpenid(openid);
        boolean newUser = false;
        if (user == null) {
            for (int attempt = 0; attempt < 2 && user == null; attempt++) {
                try {
                    user = wechatUserProvisioner.create(openid);
                    newUser = true;
                } catch (DuplicateKeyException ex) {
                    // 并发首次登录可能由另一请求先创建同一 openid；随机用户名碰撞时则再试一次。
                    user = findByOpenid(openid);
                }
            }
        }
        if (user == null) throw BusinessException.conflict("微信账号创建冲突，请重试");
        if (user.getStatus() != UserStatus.ACTIVE) throw BusinessException.forbidden("账号已停用");
        log.info("Wechat login succeeded userId={}", user.getId());
        return issue(user, newUser);
    }

    @Override

    public AuthDtos.TokenResponse refresh(String refreshToken) {
        String key = REFRESH_PREFIX + refreshToken;
        String value = redis.opsForValue().get(key);
        if (value == null) throw BusinessException.unauthorized("刷新令牌无效或已过期");
        // 一次性消费旧刷新令牌，后续响应会签发并保存新的令牌，降低令牌重放风险。
        redis.delete(key);
        Long userId;
        try {
            userId = Long.valueOf(value.split("\\|", 2)[0]);
        } catch (RuntimeException ex) {
            throw BusinessException.unauthorized("刷新令牌无效");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != UserStatus.ACTIVE) throw BusinessException.unauthorized("账号不可用");
        log.debug("Access token refreshed userId={}", user.getId());
        return issue(user);
    }

    @Override

    public void logout(String refreshToken) {
        redis.delete(REFRESH_PREFIX + refreshToken);
        log.debug("Refresh token revoked");
    }

    private SysUser findByOpenid(String openid) {
        return userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getWechatOpenid, openid));
    }

    /**
     * 生成短期访问令牌和一次性刷新令牌，并返回当前用户快照。
     */
    private AuthDtos.TokenResponse issue(SysUser user) {
        return issue(user, false);
    }

    private AuthDtos.TokenResponse issue(SysUser user, boolean newUser) {
        String access = jwtService.createAccessToken(user.getId(), user.getUsername(), user.getRole().name());
        String refresh = UUID.randomUUID().toString().replace("-", "");
        Duration ttl = Duration.ofDays(properties.jwt().refreshTokenDays());
        redis.opsForValue().set(REFRESH_PREFIX + refresh, user.getId() + "|" + user.getRole().name(), ttl);
        return new AuthDtos.TokenResponse(access, refresh, jwtService.accessTokenSeconds(), UserService.view(user), newUser);
    }
}




