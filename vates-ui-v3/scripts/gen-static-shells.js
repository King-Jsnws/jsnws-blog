#!/usr/bin/env node
/**
 * 构建后为静态路由生成 HTML 壳。
 *
 * 做法：把 dist/index.html 复制到 dist/<route>/index.html，只替换 title、description
 * 与 og:title / og:description / og:url 三项，脚本、样式与结构原样保留，SPA 行为不变；
 * 爬虫请求 /about 时由 nginx 命中 dist/about/index.html，不执行 JS 也能拿到正确标题。
 *
 * 数据源与运行时共用 src/assets/data/page-meta.json：
 * - pages 里 shell !== false 的路径参与生成（后台页面、登录页、维护页不生成，避免被索引）；
 * - 根路径直接改写 dist/index.html 自身。
 *
 * 任一路由在 pages 中缺失时只跳过，不影响构建结果。
 */
const fs = require("fs");
const path = require("path");

const root = path.resolve(__dirname, "..");
const distDir = path.join(root, "dist");
const metaPath = path.join(root, "src/assets/data/page-meta.json");

if (!fs.existsSync(distDir)) {
  console.error("[shells] 找不到 dist 目录，跳过静态壳生成");
  process.exit(1);
}

const meta = JSON.parse(fs.readFileSync(metaPath, "utf8"));
const indexPath = path.join(distDir, "index.html");
if (!fs.existsSync(indexPath)) {
  console.error("[shells] 找不到 dist/index.html，跳过静态壳生成");
  process.exit(1);
}

function esc(value) {
  return String(value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function buildHtml(template, routePath, entry) {
  const title = routePath === "/" ? meta.site.title : entry.title + " · " + meta.site.title;
  const description = entry.description || meta.site.description;
  const url = meta.ogUrl + routePath;
  return template
    .replace(/<title>[\s\S]*?<\/title>/, "<title>" + esc(title) + "</title>")
    .replace(/(<meta name="description" content=")[^"]*(")/, "$1" + esc(description) + "$2")
    .replace(/(<meta property="og:title" content=")[^"]*(")/, "$1" + esc(title) + "$2")
    .replace(/(<meta property="og:description" content=")[^"]*(")/, "$1" + esc(description) + "$2")
    .replace(/(<meta property="og:url" content=")[^"]*(")/, "$1" + esc(url) + "$2");
}

const template = fs.readFileSync(indexPath, "utf8");
fs.writeFileSync(indexPath, buildHtml(template, "/", meta.pages["/"] || {}));

let count = 0;
Object.keys(meta.pages).forEach((routePath) => {
  const entry = meta.pages[routePath];
  if (routePath === "/" || !entry || entry.shell === false) {
    return;
  }
  const dir = path.join(distDir, routePath.replace(/^\//, ""));
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, "index.html"), buildHtml(template, routePath, entry));
  count++;
});

console.log("[shells] 已生成 " + count + " 个静态路由 HTML 壳，根 index.html 的标题与描述已同步");
