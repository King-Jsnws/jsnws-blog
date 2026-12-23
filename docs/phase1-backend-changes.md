# 阶段 1 后端变更清单（GET→POST 与 Map→DTO）

- 范围：仅 `vates-server` 后端；所有接口路径保持不变，统一返回格式 `{code,message,data}` 未变。
- 基线：`docs/api-role-baseline.csv` 已同步更新 HTTP 方法。
- 统计：写操作 GET → POST **29 个**；`@RequestBody Map` → DTO **34 个**（新增 `com.vates.server.dto` 包）。
- 说明：`/user/getCodeForForgetPassword`、`/user/getCodeForBind`（发送验证码）与 `/online/heartbeat`（仅内存在线状态）不属于写库操作，本轮保持 GET 不变。

## 1. HTTP 方法变更（GET → POST，路径不变）

### AdminUserController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /admin/user/changeUserStatus | changeUserStatus | userId, flag |
| /admin/user/updateUsername | updateUsername | userId, username |
| /admin/user/updateWebsite | updateWebsite | userId, website |
| /admin/user/changeUserType | changeUserType | userId, userType |

### AnimeController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /webInfo/syncAnime | syncAnime | 无 |
| /webInfo/deleteAnime | deleteAnime | id |

### ArticleController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /article/deleteArticle | deleteArticle | id |
| /admin/article/changeArticleStatus | changeArticleStatus | articleId, viewStatus/commentStatus/recommendStatus/isTop |

### ChangelogController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /admin/changelog/delete | delete | id |

### CommentController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /admin/comment/boss/deleteComment | bossDelete | id |
| /admin/comment/user/deleteComment | userDelete | id |

### DeviceController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /webInfo/deleteDevice | deleteDevice | id |

### FamilyController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /family/deleteFamily | deleteFamily | id |
| /family/changeLoveStatus | changeLoveStatus | id, flag |

### MusicController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /webInfo/deleteMusic | deleteMusic | id |

### ResourceController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /resource/changeResourceStatus | changeResourceStatus | id, flag |

### SponsorController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /admin/sponsor/delete | delete | id |

### SysConfigController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /sysConfig/deleteConfig | deleteConfig | id |

### UserController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /user/subscribe | subscribe | labelId, flag |

### WebInfoController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /webInfo/deleteResourcePath | deleteResourcePath | id |
| /webInfo/auditFriend | auditFriend | id, status |
| /webInfo/runFriendProbe | runFriendProbe | 无 |
| /webInfo/recommendFriend | recommendFriend | id, recommended, label |
| /webInfo/deleteFriend | deleteFriend | id |
| /webInfo/deleteSort | deleteSort | id |
| /webInfo/deleteLabel | deleteLabel | id |
| /webInfo/deleteTreeHole | deleteTreeHole | id |

### WeiYanController
| 接口路径 | 方法 | 参数（不变） |
| --- | --- | --- |
| /weiYan/deleteWeiYan | deleteWeiYan | id |
| /admin/treeHole/delete | deleteWallMessage | id |

## 2. Map 入参 → DTO 清单

JSON 字段名全部保持不变；类型由 `Object` 收紧为 `Long/Integer/Boolean/String`。`current/size` 为空时仍按原默认值处理。

| 接口路径 | 新 DTO | JSON 字段 |
| --- | --- | --- |
| /admin/user/list | AdminUserRequests.ListQuery | current, size, searchKey, userStatus, userType |
| /admin/user/create | AdminUserRequests.Create | username, nickname, password, userType |
| /admin/user/updateBossAccount | AdminUserRequests.UpdateBossAccount | username, oldPassword, newPassword, email（是否提交仍按原语义） |
| /article/listArticle、/article/listArticleBrief、/admin/article/boss/list、/admin/article/user/list | ArticleRequests.ListQuery | current, size, searchKey, sortId, labelId, userId, recommendStatus |
| /admin/changelog/list | PageRequests.SearchPageQuery | current, size, searchKey |
| /comment/listComment | CommentRequests.ListQuery | current, size, source, commentType, sortType, floorCommentId |
| /comment/saveComment | CommentRequests.Save | commentContent, source, commentType, floorCommentId, parentCommentId, parentUserId, nickname, email, website |
| /comment/likeComment | CommentRequests.Like | commentId |
| /comment/topComment | CommentRequests.Top | id, top |
| /admin/comment/boss/list、/admin/comment/user/list | CommentRequests.AdminQuery | current, size, source, commentType |
| /family/listFamily | FamilyRequests.ListQuery | current, size, status |
| /friendFeed/list | PageRequests.PageQuery | current, size（请求体仍可省略） |
| /resource/saveResource | ResourceRequests.Save | path, name, originalName, size, mimeType, type, storeType |
| /resource/listResource | ResourceRequests.ListQuery | current, size, resourceType |
| /admin/sponsor/list | PageRequests.SearchPageQuery | current, size, searchKey |
| /sysConfig/sendTestMail | SysConfigRequests.SendMail | to |
| /user/regist | UserRequests.Regist | username, password, code, account, email, nickname |
| /user/updateUserInfo | UserRequests.UpdateInfo | username, nickname, gender, introduction, website, avatar（未提交字段不改） |
| /webInfo/recordVisit | WebInfoRequests.RecordVisit | path, referrer |
| /webInfo/saveTreeHole | WebInfoRequests.SaveTreeHole | message, nickname, email, category, color |
| /webInfo/openLoveAlbum | WebInfoRequests.OpenAlbum | classify, password |
| /webInfo/listResourcePath、/webInfo/listAdminResourcePath、/webInfo/listFunny | WebInfoRequests.ResourcePathQuery | current, size, resourceType, classify, albumToken, status |
| /weiYan/listWeiYan | WeiYanRequests.ListQuery | current, size, userId |
| /weiYan/listNews | WeiYanRequests.NewsQuery | current, size, source |
| /weiYan/saveNews | WeiYanRequests.SaveNews | content, source, createTime |
| /admin/treeHole/boss/list | WeiYanRequests.AdminListQuery | current, size, searchKey |
| /admin/treeHole/list | WeiYanRequests.WallQuery | current, size, category, keyword |
| /weiYan/like | WeiYanRequests.Like | weiYanId |

新增 DTO 文件（`vates-server/src/main/java/com/vates/server/dto/`）：
`PageRequests`、`AdminUserRequests`、`ArticleRequests`、`CommentRequests`、`FamilyRequests`、`ResourceRequests`、`SysConfigRequests`、`UserRequests`、`WebInfoRequests`、`WeiYanRequests`。

## 3. 前端同步要点

1. 上述 29 个接口必须把请求方法从 GET 改为 POST，URL 与业务参数名不变。
2. `@RequestParam` 接口的参数仍按 query/form 提交；`@RequestBody` 接口仍提交 JSON，字段名不变。
3. 已停止支持的旧 GET 调用当前会命中全局异常处理，返回 `code=500 服务异常`（日志为 `HttpRequestMethodNotSupportedException`），不会自动兼容。
4. 数字/布尔字段改为强类型后，非法值会由 Jackson 直接拒绝，不再像旧实现那样静默回退默认值。

## 4. 验证记录

- 按模块分批修改，每批执行 `mvn -o -q -DskipTests compile`；全部合并后执行 `mvn -o package`：BUILD SUCCESS；单测 13 个全部通过（IpAddressSaveTest 5、UserControllerLoginTest 8）。
- 空库数据下启动应用（测试 `VATES_TOKEN_SECRET`，关闭 B 站同步与友链探测任务）：
  - POST `/article/listArticle`、`/admin/article/boss/list`、`/admin/user/list`（userType=1）→ `code=200`。
  - POST `/comment/saveComment`（游客留言）、`/comment/topComment` → `code=200`。
  - POST `/webInfo/saveTreeHole`、`/webInfo/listResourcePath`、`/webInfo/listFunny` → `code=200`。
  - POST `/admin/changelog/list`、`/family/listFamily`、`/resource/listResource`、`/admin/sponsor/list`、`/weiYan/listWeiYan` → `code=200`。
  - POST `/user/updateUserInfo`（仅提交 nickname）→ `code=200`，未提交字段未被清空。
  - 旧 GET `/webInfo/deleteTreeHole` → 不支持的请求方法；POST 同路径 → `code=200`。
- 应用日志无 SQL 异常。
