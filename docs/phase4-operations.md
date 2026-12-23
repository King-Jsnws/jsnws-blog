# 阶段 4 运维改造说明（Actuator / CI / 定时任务）

本轮不改业务逻辑，只补充运维观测、CI 与定时任务开关。

## 一、Actuator

### 依赖与暴露范围

- `vates-server/pom.xml` 新增 `spring-boot-starter-actuator`。
- 仅暴露两个端点：

| 端点 | 用途 | 鉴权 |
| --- | --- | --- |
| `GET /actuator/health` | 负载均衡 / 容器 / 监控存活探针 | 匿名可访问，维护模式下仍放行 |
| `GET /actuator/info` | 应用名、描述、版本 | 匿名可访问，维护模式下仍放行 |

配置见 `application.yml`：

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      show-details: never
  info:
    env:
      enabled: true

info:
  app:
    name: Vates-Server
    description: Vates 个人博客后端
    version: 1.0.0
```

说明：

- `show-details: never` 表示健康检查只返回 `UP/DOWN`，不向公网暴露数据库、磁盘等组件明细。
- `health` 默认包含 `db` 健康指示器；数据库不可用时整体为 `DOWN`，可用于判断实例是否可接流量。
- `/actuator/env`、`/actuator/beans`、`/actuator/configprops` 等未暴露，即使有人猜测路径也会被 Spring 拒绝。
- 两个探针路径已登记到 `AuthRules` 的公开白名单和维护模式放行清单，否则会被默认拒绝策略拦截。
- 探针与业务共用 `server.port`（默认 8081），没有单独开放 management 端口。

验证命令：

```bash
curl -s http://localhost:8081/actuator/health
curl -s http://localhost:8081/actuator/info
```

## 二、GitHub Actions CI

新增 `.github/workflows/ci.yml`，在 `push` / `pull_request` 到 `master` 时触发：

| Job | 环境 | 命令 |
| --- | --- | --- |
| `Backend (JDK 17)` | Temurin JDK 17 + Maven 缓存 | `mvn -B -ntp test`（工作目录 `vates-server`） |
| `Frontend (Node 20)` | Node 20 + npm 缓存 | `npm ci --no-audit --no-fund`、`npm run build`（工作目录 `vates-ui-v3`） |

补充：

- 后端测试为纯 Mockito 单测，不依赖 MySQL、不依赖 `VATES_TOKEN_SECRET`，CI 无需额外服务。
- 前端 `build` 脚本已内置 `NODE_OPTIONS=--openssl-legacy-provider`，兼容 Vue CLI 4.5 / Webpack 4 在 Node 20 下的 OpenSSL 3 限制。
- 使用 `concurrency` 取消同一分支的重复运行；`permissions: contents: read` 最小化权限。
- 未配置自动部署，CI 只做编译与测试。

## 三、定时任务统一开关

### 开关矩阵

| 任务 | 总开关（本轮新增） | 任务级开关 | 运行时配置 |
| --- | --- | --- | --- |
| B 站追番同步 `AnimeSyncJob` | `vates.schedule.enabled` | `vates.bilibili.enabled` | 后台 B 站配置中的 `enabled`、UID；运行时会覆盖配置文件默认值 |
| 友链存活探测 `FriendMonitorJob.scheduledProbe` | `vates.schedule.enabled` | `vates.friend-probe.enabled` | 间隔、超时、失联阈值 |
| 友链 RSS 抓取 `FriendMonitorJob.scheduledRss` | `vates.schedule.enabled` | `vates.friend-rss.enabled` | 间隔、超时 |

- 总开关新增在 `application.yml`：`vates.schedule.enabled: ${VATES_SCHEDULE_ENABLED:true}`。
- 追番同步在 `AnimeSyncJob.start()` 判断总开关，关闭时不再排期。
- 友链两个 `@Scheduled` 方法在方法入口判断总开关，关闭时直接返回。
- 已有的任务级开关全部复用，没有新增第二套重复配置：
  - 追番：`vates.bilibili.enabled` 只是默认值，后台保存的 B 站配置会覆盖它；
  - 友链：`vates.friend-probe.enabled`、`vates.friend-rss.enabled`。
- 总开关只影响“定时调度”，后台手动触发 `/webInfo/runFriendProbe`、`/webInfo/syncAnime` 仍可执行；手动触发内部仍会遵守各自的业务开关（例如追番关闭时返回 skipped）。
- 开关是启动期属性，修改后需要重启实例生效。

### 多实例部署限制

当前没有分布式调度/选主，两个任务都是“每个实例各自执行”：

1. **重复执行**：N 个实例会同时跑 N 份追番同步、N 份友链探测和 N 份 RSS 抓取；数据库里会出现重复更新与重复外网请求。
2. **无故障转移**：只给一个实例开总开关时，该实例宕机后定时任务停止，不会自动切到其他实例。
3. **手动触发不跨实例**：`runNow` 的 `synchronized` 只锁当前 JVM，两个实例同时点手动同步仍可能并发。
4. **其他定时任务不受该总开关控制**：`OnlinePresenceService` 的在线清理、`CommenterCardService` 的卡片刷新仍会在每个实例执行；前者是幂等清理，后者会产生重复外网请求。
5. **健康检查是单实例视角**：`/actuator/health` 只代表当前实例与数据库连通性，负载均衡应逐实例探测。

推荐做法：

- 多实例部署时，只让一个实例设置 `VATES_SCHEDULE_ENABLED=true`，其余实例显式设为 `false`；
- 需要自动故障转移时，后续引入 ShedLock（数据库锁）或 Quartz/xxl-job 等集中调度，不建议在应用内自研选主；
- 数据库迁移、定时任务、后台手动触发都应避免多实例同时操作同一批数据。

## 四、本轮未做

- 未接入 Flyway，迁移建议见 `docs/flyway-adoption.md`。
- 未新增 Prometheus / Micrometer 指标端点，`health/info` 之外继续不对外暴露。
- 未改任何业务接口、返回结构或数据库结构。
