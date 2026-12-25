# question_bank

基于 Spring Boot 3、Java 17、MyBatis-Plus、PostgreSQL 和 Redis 的单体答题后端。项目提供首页、题库、练习、考试、考试结果、错题集、收藏夹和个人中心等核心接口。

## 环境要求

- JDK 17
- 无需预装 Maven，仓库自带 Maven Wrapper

当前 Windows 环境若默认 `JAVA_HOME` 指向 JDK 8，请先在当前 PowerShell 会话中切换：

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
```

## 配置模板

`application-example.yml` 提供完整配置项示例，仅包含环境变量占位符，不包含任何真实密码或密钥。实际配置请放入被 Git 忽略的 `.env` 或部署环境变量。

## 启动

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

默认服务地址为 `http://localhost:8080`：

- Swagger UI：`http://localhost:8080/swagger-ui.html`
- OpenAPI JSON：`http://localhost:8080/v3/api-docs`
- 健康检查：`http://localhost:8080/actuator/health`

`local` 配置可创建初始管理员：

- 用户名：由 `BOOTSTRAP_ADMIN_USERNAME` 提供
- 密码：由 `BOOTSTRAP_ADMIN_PASSWORD` 提供

所有密码、JWT 密钥和微信凭据都只放在被 Git 忽略的 `.env` 或部署环境变量中，禁止提交到仓库。

## 日志

项目使用 Log4j2，配置文件为 `src/main/resources/log4j2-spring.xml`，默认写入运行目录下的 `logs`：

- `question_bank.log`：全部 INFO 及以上日志，按天和 50MB 滚动压缩。
- `question_bank-error.log`：仅 ERROR 日志，按天和 20MB 滚动压缩。
- 控制台：本地开发实时输出。

可通过 `LOG_DIR` 环境变量修改日志目录。日志不记录密码、访问令牌、刷新令牌或请求体。`local` profile 将 `com.bingo` 调整为 DEBUG，生产环境默认为 INFO。

## 核心接口

所有接口以 `/api/v1` 开头并使用统一响应结构：

```json
{
  "code": "OK",
  "message": "success",
  "data": {},
  "timestamp": "2026-01-01T00:00:00Z"
}
```

| 领域 | 路径 |
| --- | --- |
| 认证 | `/auth/register`、`/auth/login`、`/auth/wechat/login`、`/auth/refresh`、`/auth/logout` |
| 首页与个人中心 | `/home`、`/users/me`、`/study/summary`、`/answers/history` |
| 题库与题目 | `/banks`、`/categories`、`/questions` |
| 练习 | `/practice/sessions` |
| 考试 | `/exam-papers`、`/exam-records` |
| 收藏与错题 | `/collections`、`/wrong-questions` |
| 后台维护 | `/admin/banks`、`/admin/categories`、`/admin/questions`、`/admin/exam-papers`、`/admin/users` |

除注册、登录和公开只读目录外，接口需携带 `Authorization: Bearer <accessToken>`。后台接口要求 `ADMIN` 角色。

## 业务规则

- 题型支持 `SINGLE`、`MULTIPLE`、`JUDGE`；答案使用选项键数组，例如 `["A","C"]`。
- 练习提交单题后立即返回判定、正确答案和解析。
- 固定试卷使用管理员配置的题目；随机试卷在开考时按题型、难度和数量抽取并固化到本次考试。
- 多选必须完全匹配才得分，不设部分分；未作答按错误处理。
- 服务端负责考试截止时间和超时交卷，交卷接口幂等。
- 错题连续答对两次自动标记为已掌握，再次答错会重置状态。
- 已发布题目的题干、选项、答案和解析不可修改，可归档后复制为新的草稿题。

## 构建与测试

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
.\mvnw.cmd clean test
.\mvnw.cmd package
```

## 微信登录与用户资料

- 小程序调用 `wx.login` 获取一次性 code，后端通过 `jscode2session` 换取 `openid`；首次登录自动创建用户，后续按 `openid` 登录。
- 后端配置 `WECHAT_APP_ID`、`WECHAT_APP_SECRET`，两者仅通过环境变量注入。`session_key` 和 `unionid` 不保存、不返回、不记录日志。
- 微信当前不会通过登录接口返回真实头像或昵称。头像和昵称均为选填，小程序由用户主动使用 `chooseAvatar` 和昵称输入框完成授权；资料通过 `/api/v1/users/me` 和 `/api/v1/users/me/avatar` 保存，不采集地址。
- 头像默认保存在 `AVATAR_UPLOAD_DIR`（开发环境为 `./uploads/avatars`），通过 `/uploads/avatars/**` 访问。生产环境应挂载持久化磁盘或替换为对象存储。
