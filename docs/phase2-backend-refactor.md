# 阶段 2 后端结构改造记录

范围：仅后端 `vates-server`。URL、HTTP 方法、`{code,message,data}` 返回结构、数据库结构均未改变。

## 一、WebInfoController 按域拆分

原 `WebInfoController`（1681 行、43 个接口、直接注入 12 个 Mapper）已删除，拆为 6 个 Controller + 6 个 Service：

| 域 | Controller（行数） | Service（行数） | 接口数 | 路径 |
| --- | --- | --- | --- | --- |
| 站点信息 / 访问统计 | `WebInfoSiteController`（103） | `SiteInfoService`（826） | 11 | `/webInfo/getWebInfo`、`updateWebInfo`、`getBossInfo`、`recordVisit`、`serverStatus`、`getRandomAvatar`、`getHistoryInfo`、`getVisitSummary`、`getAnalytics`、`getPushRhythm`、`/admin/webInfo/getAdminWebInfo` |
| 分类与标签 | `TaxonomyController`（75） | `TaxonomyService`（185） | 8 | `/webInfo/getSortInfo`、`listSortAndLabel`、`saveSort`、`updateSort`、`deleteSort`、`saveLabel`、`updateLabel`、`deleteLabel` |
| 树洞 / 留言墙 | `TreeHoleController`（47） | `TreeHoleService`（156） | 3 | `/webInfo/listTreeHole`、`saveTreeHole`、`deleteTreeHole` |
| 友链 | `FriendLinkController`（88） | `FriendLinkService`（145） | 9 | `/webInfo/saveFriend`、`listFriend`、`listAdminFriend`、`auditFriend`、`updateFriend`、`friendClick`、`runFriendProbe`、`recommendFriend`、`deleteFriend` |
| 资源路径 / 收藏夹 | `ResourcePathController`（73） | `ResourcePathService`（109） | 7 | `/webInfo/listCollect`、`listResourcePath`、`listAdminResourcePath`、`listFunny`、`saveResourcePath`、`updateResourcePath`、`deleteResourcePath` |
| 爱情相册 | `LoveAlbumController`（58） | `LoveAlbumService`（251） | 5 | `/webInfo/listAdminLovePhoto`、`getLoveAlbumBySlug`、`listLoveAlbumMeta`、`saveLoveAlbum`、`openLoveAlbum` |
| 合计 | 6 个（444 行） | 6 个（1672 行） | 43 | 与原 Controller 完全一致 |

分层约定：

- Controller 只做参数接收、`Result.ok(...)` 包装和当前登录人上下文取值；
- Service 承担业务规则、Mapper 调用与事务；不返回 `Result`；
- `TreeHoleService` 的 IP 由 Controller 通过 `ClientIpUtil.resolve(request)` 传入；`SiteInfoService.recordVisit` 因需要读取 User-Agent 保留 `HttpServletRequest` 参数；
- 新增公共工具：`common/ClientIpUtil`（代理头取真实 IP）、`common/UserDisplayNames`（昵称优先/账号兜底）。

`@Transactional` 从原 Controller 方法迁移到对应 Service 方法（`deleteSort`、`deleteLabel`），事务边界等效。

## 二、鉴权规则收敛

新增唯一配置入口：`common/AuthRules.java`（332 行）。

集中内容：

- 公开白名单 `PUBLIC_PATHS`
- 管理员白名单 `ADMIN_PATHS`
- 站长白名单 `BOSS_PATHS` + 额外站长接口 `BOSS_ONLY_EXTRA`（`/article/deleteArticle`）
- 作者白名单 `AUTHOR_PATHS`
- 维护模式放行清单 `MAINTENANCE_ALLOWED`
- `/admin/**` 角色矩阵：管理员前缀（comment/treeHole/sponsor）与作者/管理员共用的文章精确路径
- AI 站长权限：后台前缀、后台精确路径、非后台 API 白名单

`AuthInterceptor` 从 427 行降到 235 行，只保留 token 解析、角色解析、路径规范化、拒绝响应，所有路径判定改为调用 `AuthRules`。原 `AiStationPermissions` 已删除，`UserRole` 注释同步指向 `AuthRules`。

判定优先级（未变）：

1. `/admin/**`：站长全放行；管理员/作者按矩阵；AI 站长按 `canAiUseAdmin` 单独判定；
2. 公开白名单：正常放行；维护模式下仅放行 `MAINTENANCE_ALLOWED`；
3. 其余接口默认要求登录；AI 站长仅放行 `canAiUseApi`；
4. 再依次校验管理员、作者、站长三级白名单。

## 三、兼容性验证

- **映射集合**：脚本对比改造前 `WebInfoController` 与 6 个新 Controller 的 `(HTTP 方法, 路径)` 集合，43 条完全一致，无新增/遗漏。
- **返回结构**：抽查 15 个公开读接口（站点信息、分类、树洞、友链、相册分组、访问摘要、统计、推送节奏、服务状态、资源分页等），对比新旧服务的 `code/message` 与 `data` 字段结构，0 处差异。
- **鉴权固定请求集回归**：
  - 基线：阶段 1 产物 `/tmp/vates-old.jar`（8082，保留旧 `WebInfoController` 与旧鉴权实现）
  - 改造后：当前 `target/vates-server-1.0.0.jar`（8081）
  - 同一数据库、同一签名密钥；准备匿名 + 普通用户 + 作者 + 管理员 + 站长 + AI 站长 6 种身份
  - 请求集来自 `docs/api-role-baseline.csv` 全部 147 个接口，每个接口 6 种身份，共 **882 次请求**
  - 判定结果按「登录失效 / 权限不足 / 维护中 / 通过」分类；POST 统一发送不完整 JSON，确保鉴权在参数绑定前完成、业务方法不产生副作用
  - 结果：基线 575 通过 / 216 越权 / 91 未登录；改造后完全相同，**882 条逐条对比 0 差异**
- **运行日志**：改造后服务无 `Unknown column`、表不存在、`NullPointerException`、SQL 语法错误；43 个映射全部注册成功。

## 四、构建与测试

```bash
export JAVA_HOME=/home/trae/toolchain/jdk-17.0.21.1+2
cd vates-server
mvn -o -DskipTests compile   # 鉴权收敛后、6 个域全部落地后各执行一次，均通过
mvn -o test                  # 13 个单测全部通过
mvn -o package               # BUILD SUCCESS
```

单测：`IpAddressSaveTest` 5 个、`UserControllerLoginTest` 8 个。`IpAddressSaveTest` 的树洞用例改为直接装配 `TreeHoleController + TreeHoleService`（Mapper/站点服务 mock），断言不变。

## 五、说明与遗留

1. 运行验证使用本机 MariaDB 11.8（环境无 MySQL 8 实例）；未改表结构，生产 MySQL 8 不受影响。
2. 回归脚本与测试账号仅存在于本地 `/tmp` 与本地库，未写入仓库；生产库未触碰。
3. 回归时关闭了 B 站同步、友链定时探测、友链 RSS 与邮件开关；手动触发接口仍可调用。
4. 本次未改前端；所有 URL、HTTP 方法、参数名、返回结构保持阶段 1 状态，前端无需同步改动。
5. `docs/api-role-baseline.csv` 的路径与角色结论不变，本轮未修改该文件。
