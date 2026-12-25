package com.bingo.user.service.impl;

import com.bingo.user.service.WechatUserProvisioner;

import com.bingo.common.enums.Role;
import com.bingo.common.enums.UserStatus;
import com.bingo.user.entity.SysUser;
import com.bingo.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * 在独立事务中创建微信用户。若并发插入触发唯一约束，独立事务可以完整回滚，
 * 调用方随后重新查询获胜事务创建的用户。
 */
@Service
public class WechatUserProvisionerImpl implements WechatUserProvisioner {
    private final SysUserMapper userMapper;

    public WechatUserProvisionerImpl(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public SysUser create(String openid) {
        SysUser user = new SysUser();
        user.setUsername("wx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24));
        user.setPasswordHash(null);
        user.setWechatOpenid(openid);
        user.setNickname("微信用户");
        user.setRole(Role.USER);
        user.setStatus(UserStatus.ACTIVE);
        OffsetDateTime now = OffsetDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);
        return user;
    }
}

