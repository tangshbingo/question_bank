-- 微信 openid 登录升级脚本：已有数据库执行一次；脚本可重复执行。

ALTER TABLE sys_user ALTER COLUMN password_hash DROP NOT NULL;
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS wechat_openid VARCHAR(128);
CREATE UNIQUE INDEX IF NOT EXISTS uq_sys_user_wechat_openid
    ON sys_user (wechat_openid)
    WHERE wechat_openid IS NOT NULL AND deleted = FALSE;

COMMENT ON COLUMN sys_user.password_hash IS 'BCrypt 密码哈希；微信用户可为空';
COMMENT ON COLUMN sys_user.wechat_openid IS '小程序微信 openid，仅用于服务端身份绑定';
