package com.bingo.user.service;

import com.bingo.user.entity.SysUser;

/**
 * 微信用户创建业务接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface WechatUserProvisioner {
    SysUser create(String openid);
}
