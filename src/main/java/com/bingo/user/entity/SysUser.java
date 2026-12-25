package com.bingo.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.bingo.common.enums.Role;
import com.bingo.common.enums.UserStatus;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 系统用户实体，对应 sys_user 表。
 * 密码用户只保存 BCrypt 哈希；微信用户通过 openid 绑定且可以暂未设置密码。
 * deleted 为 MyBatis-Plus 逻辑删除字段。
 *
 * @author tangsh
 * @since 2026-12-24
 */
@Data
@TableName("sys_user")
public class SysUser {
    /** 用户主键，由 PostgreSQL identity 自动生成。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录用户名，未删除用户中唯一；微信用户使用不含 openid 的随机内部用户名。 */
    private String username;

    /** BCrypt 密码哈希；微信自动创建且尚未设置密码的用户可为空。 */
    private String passwordHash;

    /** 小程序微信 openid，仅用于服务端身份绑定，不向客户端返回。 */
    private String wechatOpenid;

    /** 用户显示昵称。 */
    private String nickname;

    /** 电子邮箱，可为空。 */
    private String email;

    /** 手机号，可为空。 */
    private String phone;

    /** 头像访问地址，可为空。 */
    private String avatarUrl;

    /** 系统角色：USER 普通用户，ADMIN 管理员。 */
    private Role role;

    /** 账号状态：ACTIVE 正常，DISABLED 停用。 */
    private UserStatus status;

    /** 创建时间。 */
    private OffsetDateTime createdAt;

    /** 最后更新时间。 */
    private OffsetDateTime updatedAt;

    /** 逻辑删除标记：false 有效，true 已删除。 */
    @TableLogic
    private Boolean deleted;
}