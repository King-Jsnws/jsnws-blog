import { markRaw } from "vue";
import BilibiliSolidIcon from "../../components/common/BilibiliSolidIcon";

/**
 * 后台侧边栏菜单数据：侧栏渲染与顶栏面包屑共用这一份，避免两处维护同一棵树。
 *
 * roles：可访问该菜单的角色等级
 *   1 主理人 / 2 管理员 / 3 作者 / 4 普通用户 / 5 AI 站长
 * 分组顺序即侧栏展示顺序。
 */
export const ADMIN_NAV_GROUPS = [
  {
    title: "概览",
    items: [
      { icon: "DataBoard", path: "/welcome", title: "仪表盘", roles: [1, 2, 3, 5] },
      { icon: "Histogram", path: "/main", title: "数据统计", roles: [1] }
    ]
  },
  {
    title: "内容",
    items: [
      { icon: "Tickets", path: "/postList", title: "文章管理", roles: [1, 2, 3, 5] },
      { icon: "Document", path: "/changelogList", title: "更新日志", roles: [1] },
      // 分类与标签同页，入口角色取原两页并集
      { icon: "Collection", path: "/sortList", title: "分类管理", roles: [1, 2, 3, 5] },
      { icon: "Paperclip", path: "/resourceList", title: "资源管理", roles: [1, 2, 5] }
    ]
  },
  {
    title: "互动",
    items: [
      { icon: "Notebook", path: "/aboutPage", title: "关于页", roles: [1, 2] },
      { icon: "ChatDotRound", path: "/interaction", title: "互动管理", roles: [1, 2, 5] },
      // 聊天室：房间 / 消息 / 成员统一在一页维护，走 /webInfo/chatAdmin/**
      { icon: "ChatLineRound", path: "/admin/chat", title: "聊天室管理", roles: [1, 2, 5] },
      { icon: "Connection", path: "/friendList", title: "友链管理", roles: [1, 2] },
      { icon: "CreditCard", path: "/sponsorList", title: "赞助记录", roles: [1, 2] },
      { icon: "Monitor", path: "/deviceList", title: "我的设备", roles: [1, 2, 5] }
    ]
  },
  {
    title: "娱乐",
    items: [
      // 小电视图标与前台导航「哔哩哔哩」共用同一组件
      { icon: markRaw(BilibiliSolidIcon), path: "/animeList", title: "哔哩哔哩", roles: [1, 2, 5] },
      { icon: "Headset", path: "/musicList", title: "音乐管理", roles: [1, 2, 5] },
      { icon: "Picture", path: "/photoList", title: "相片管理", roles: [1, 2, 5] }
    ]
  },
  {
    title: "系统",
    items: [
      { icon: "User", path: "/userList", title: "用户管理", roles: [1] },
      { icon: "Setting", path: "/webEdit", title: "网站设置", roles: [1] },
      { icon: "Message", path: "/emailConfig", title: "邮箱配置", roles: [1] },
      { icon: "Operation", path: "/configList", title: "配置管理", roles: [1] },
      { icon: "Menu", path: "/navManage", title: "导航管理", roles: [1] }
    ]
  }
];

/**
 * 子页面与菜单项的归属关系：编辑页、旧地址等也要点亮并归属到对应菜单。
 */
const PATH_ALIASES = {
  "/postEdit": "/postList",
  "/labelList": "/sortList",
  "/commentList": "/interaction",
  "/treeHoleList": "/interaction",
  "/barrageList": "/interaction",
  "/wallList": "/interaction"
};

/** 把一个路由路径归一为侧栏里的菜单路径 */
export function normalizeNavPath(path) {
  return PATH_ALIASES[path] || path;
}

/** 根据路由路径找到所属分组与菜单项（顶栏面包屑用） */
export function resolveNavEntry(path) {
  const target = normalizeNavPath(path);
  for (let i = 0; i < ADMIN_NAV_GROUPS.length; i += 1) {
    const group = ADMIN_NAV_GROUPS[i];
    const item = group.items.find(it => it.path === target);
    if (item) {
      return { group: group.title, item: item };
    }
  }
  return null;
}
