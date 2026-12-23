# Flyway 接入建议（本轮不执行）

目标：把现有 `schema.sql` + 21 个手写增量脚本，平滑迁移到 Flyway 版本化管理；不改变当前数据库结构，不影响现有部署。

## 一、现状

| 文件 | 作用 |
| --- | --- |
| `vates-server/src/main/resources/schema.sql` | 当前完整结构（23 张表）+ 少量初始数据，`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE` |
| `vates-server/src/main/resources/reset-dev.sql` | 开发重置脚本（23 条 DROP），禁止用于生产 |
| `vates-server/src/main/resources/sql/*.sql` | 21 个历史增量脚本 |

21 个历史脚本分类：

| 类型 | 数量 | 文件 |
| --- | --- | --- |
| 建表 / 建表并初始化数据 | 6 | `changelog.sql`、`comment_like_20261130.sql`、`device_20261215.sql`、`friend_feed_item_20261130.sql`、`love_album_20261130.sql`、`wei_yan_like_20261130.sql` |
| 加列 / 加索引 / 调整字段 | 14 | `anime_bilibili_alter.sql`、`anime_season_type_alter.sql`、`article_comment_index_20261202.sql`、`article_slug_20261204.sql`、`commenter_card_20261211.sql`、`comment_guest_fields_20261211.sql`、`history_analytics_alter.sql`、`love_album_detail_20261130.sql`、`resource_path_size_20261130.sql`、`taxonomy_slug_20261205.sql`、`tree_hole_wall_20261211.sql`、`web_info_about_20261203.sql`、`web_info_logo_alter.sql`、`web_info_readme_panel_20261201.sql` |
| 数据订正 | 1 | `changelog_renumber_v1_20261124.sql` |

注意：

- 部分脚本通过 `information_schema` 判断后动态 `ALTER`，可重复执行；部分脚本是直接 `ALTER TABLE`，不可重复执行。
- `article_slug_20261204.sql`、`taxonomy_slug_20261205.sql` 含 `UPDATE` 数据回填；`changelog.sql` 含 51 条初始数据；这些不能简单当作纯 DDL 重放。
- `schema.sql` 已经包含这 21 个脚本的最终结果，**不能**在空库上先跑 `schema.sql` 再重放 21 个脚本。

## 二、Baseline 策略

### 目录规划

```text
src/main/resources/
├── db/
│   ├── migration/
│   │   ├── V1__baseline_schema.sql      # 由当前 schema.sql 提取的纯 DDL（23 张表）
│   │   └── V2__baseline_seed.sql        # 必要初始数据（web_info、sys_config 等），可选
│   └── legacy/                          # 21 个历史脚本原样归档，不参与扫描
│       ├── anime_bilibili_alter.sql
│       └── ...
├── schema.sql                           # 保留为“当前结构参考”，不再作为启动初始化
└── reset-dev.sql                        # 仅开发重置
```

要点：

1. `V1__baseline_schema.sql` 从 `schema.sql` 提取 `CREATE TABLE` 部分，去掉 `reset-dev.sql` 的 DROP，也尽量不要带生产默认账号数据。
2. `V2__baseline_seed.sql` 只放运行必需的数据（如 `web_info` id=1、`sys_config` 默认项），使用 `INSERT IGNORE`；站长账号建议由部署流程创建，不写死默认密码。
3. 21 个历史脚本移到 `db/legacy/` 归档；不要放进 `db/migration/`，否则空库会重复执行。
4. `schema.sql` 已移除 `CREATE DATABASE` / `USE`，与库名无关，V1 可直接由它提取 DDL；执行时必须先建库并显式指定目标库，例如 `mysql -u<用户名> -p <库名> < schema.sql`。
5. 版本号从 `V22` 开始（`baseline-version=21` 的下一个版本）。

### 存量生产库：baseline 到 21

存量库已经有完整结构，只需要让 Flyway 记录“21 个历史版本已应用”，不实际执行历史脚本：

```yaml
spring:
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
    baseline-version: 21
    baseline-description: "legacy 21 scripts as of 2026-12"
    validate-on-migrate: true
    out-of-order: false
    clean-disabled: true
    table: flyway_schema_history
  sql:
    init:
      mode: never
```

行为：

- 存量库非空且没有 `flyway_schema_history`：Flyway 写入一条 version=21 的 BASELINE 记录，不执行 V1/V2（它们低于 baseline）。
- 空库：Flyway 正常执行 V1（完整结构）、V2（初始数据），再执行 V22 及以后版本。
- 之后所有变更从 `V22__xxx.sql` 开始；V1/V2 只服务空库初始化。

### Baseline 前置检查

1. 停写/进入维护，`mysqldump` 全量备份。
2. 在预发环境用生产备份演练一遍，确认 baseline 不产生 DDL。
3. 核对生产结构与 `schema.sql` 一致：
   - `SHOW TABLES;` 应为 23 张业务表；
   - `SHOW COLUMNS FROM tree_hole LIKE 'nickname';`
   - `SHOW COLUMNS FROM changelog LIKE 'kind_label';`
   - `SHOW TABLES LIKE 'device';`
   - `SHOW COLUMNS FROM web_info LIKE 'gitee';`
4. 用 `mysqldump --no-data --skip-comments` 对比生产库与“空库显式指定库名执行 schema.sql”后的结构；有差异先人工补齐，再 baseline。
5. 确认 21 个历史脚本在生产的实际执行情况；若某条未执行，先单独补齐，不能直接把 baseline 设为 21 掩盖缺口。
6. baseline 完成后检查：

```sql
SELECT installed_rank, version, description, type, success
FROM flyway_schema_history
ORDER BY installed_rank;
```

应看到一条 `type=BASELINE, version=21, success=1` 的记录；业务表未被修改。

## 三、生产启用步骤

1. **加依赖**（本轮未加）：

```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-mysql</artifactId>
</dependency>
```

Spring Boot 2.7.18 默认管理 Flyway 8.5.13；若 `flyway-mysql` 未被子 POM 管理版本，显式写 `8.5.13`，必须与 `flyway-core` 一致。

2. **加配置**：使用上面的 `spring.flyway` 配置，并显式关闭 `spring.sql.init.mode`，避免有人把 `schema.sql` 配成启动脚本。
3. **只让一个实例执行迁移**：Flyway 自身有数据库锁，多实例同时启动通常只会有一个执行；仍建议把迁移放到独立的发布 Job/单实例启动阶段，应用实例只做校验。
4. **首次上线**：部署一个实例 → 观察日志出现 `Successfully baselined schema with version: 21` → 校验 `flyway_schema_history` → 再滚动其余实例。
5. **后续变更**：新增 `V22__add_xxx.sql`、`V23__fix_xxx.sql`，禁止修改已执行过的版本文件；禁止在生产执行 `flyway clean`。
6. **CI 后续增强**：用 Testcontainers 启动 MySQL 8，在 CI 中对空库执行 `flyway migrate`，验证 V1 + V2 + 后续脚本可完整建库。

## 四、风险与约束

- Flyway Community 不支持自动回滚（undo）；采用“向前修复”策略：出错时新增 `Vxx__fix.sql`，必要时用备份恢复。
- MySQL 8 的 DDL 会隐式提交，长 `ALTER TABLE` 可能锁表；大表变更需评估 online DDL / gh-ost，并放在低峰窗口。
- `baseline-version=21` 是“历史脚本数量”，不是数据库版本号；如果历史脚本数量或执行情况变化，必须同步调整并重新演练。
- 存量库结构必须先与 `schema.sql` 对齐；baseline 只负责登记版本，不会补列、补索引、补数据。
- 开发环境仍可继续使用 `reset-dev.sql` + `schema.sql` 快速重置；重置后如要接 Flyway，需要重新 baseline。
- 本轮只输出建议，未添加 Flyway 依赖、未改 `application.yml`、未移动任何 SQL 文件。
