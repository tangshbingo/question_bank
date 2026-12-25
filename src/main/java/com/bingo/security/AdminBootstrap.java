package com.bingo.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bingo.common.enums.Role;
import com.bingo.common.enums.UserStatus;
import com.bingo.config.AppProperties;
import com.bingo.user.entity.SysUser;
import com.bingo.user.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 按环境变量初始化首个管理员账号，已存在时保持幂等。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Component
public class AdminBootstrap implements ApplicationRunner {
    /**
     * 管理员初始化日志对象，仅在成功创建初始管理员时输出信息。
     */
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private final AppProperties properties;
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrap(AppProperties properties, SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppProperties.Bootstrap bootstrap = properties.bootstrap();
        // 生产环境默认关闭初始化；开启时密码必须由环境变量显式提供。
        if (!bootstrap.enabled()) return;
        if (bootstrap.adminPassword() == null || bootstrap.adminPassword().isBlank()) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_PASSWORD is required when admin bootstrap is enabled");
        }
        Long count = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, bootstrap.adminUsername()));
        // 以用户名作为幂等键，应用重复启动不会创建多个初始管理员。
        if (count > 0) return;
        SysUser user = new SysUser();
        user.setUsername(bootstrap.adminUsername());
        user.setPasswordHash(passwordEncoder.encode(bootstrap.adminPassword()));
        user.setNickname("系统管理员");
        user.setRole(Role.ADMIN);
        user.setStatus(UserStatus.ACTIVE);
        userMapper.insert(user);
        log.info("Bootstrap administrator '{}' created", bootstrap.adminUsername());
    }
}







