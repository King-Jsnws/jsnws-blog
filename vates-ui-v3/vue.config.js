const CompressionPlugin = require('compression-webpack-plugin')
const webpack = require('webpack')

// 侧栏「站点信息 - 构建时间」展示真实打包时间
const buildDate = new Date()
const pad = value => String(value).padStart(2, '0')
const buildTime = `${buildDate.getFullYear()}年${buildDate.getMonth() + 1}月${buildDate.getDate()}日 ` +
  `${pad(buildDate.getHours())}:${pad(buildDate.getMinutes())}:${pad(buildDate.getSeconds())}`

// Vue CLI 4.5 构建配置
module.exports = {
  // Element Plus 与 Vue Router 4.5 的发布包内含可选链等较新语法，
  // 需要让 Babel 一并转译，否则 webpack 4 的解析器会报错
  transpileDependencies: [
    /element-plus/,
    'vue-router',
    'vue3-seamless-scroll',
    '@videojs-player/vue',
    'md-editor-v3',
    // md-editor-v3 依赖链里的包也用了 ?? 等新语法
    '@lucide/vue',
    /@vavt/
  ],
  lintOnSave: false,
  productionSourceMap: false,
  chainWebpack: config => {
    // 关闭路由级 prefetch：Vue CLI 默认会把所有异步路由 chunk 提前拉取，
    // 实测首屏额外产生 200+ 个请求、约 7MB 传输，与首屏关键资源抢占带宽。
    // 改为进入对应路由时按需加载。
    config.plugins.delete('prefetch')
    // md-editor-v3 的 style.css 用 `@import '@vavt/markdown-theme/...'` 引用主题，
    // 而 webpack 4 配套的 css-loader 会把不以 ~ 开头的 @import 当作相对路径，
    // 这里用 alias 把相对请求重定向到真实的 node_modules 包
    config.resolve.alias.set(
      './@vavt/markdown-theme',
      require('path').resolve(__dirname, 'node_modules/@vavt/markdown-theme')
    )
    // md-editor-v3 内置的 markdown-it 走 CJS，而 linkify-it 5 的 module 字段是 ESM，
    // webpack 4 优先取 module 字段后 require 互操作会拿到非构造函数，这里强制用 CJS 产物
    config.resolve.alias.set(
      'linkify-it',
      require.resolve('linkify-it', {
        paths: [require('path').resolve(__dirname, 'node_modules/md-editor-v3')]
      })
    )

    // CodeMirror 6 / Lezer 的包同时带 ESM(module) 与 CJS(main) 两份产物，
    // webpack 4 会在不同引用方式下各打包一份，导致 instanceof 校验失败、
    // 编辑器无法初始化。这里统一强制指向 CJS 产物，保证只有一个实例。
    const fs = require('fs')
    const path = require('path')
    const nodeModules = path.resolve(__dirname, 'node_modules')
    ;['@codemirror', '@lezer'].forEach(scope => {
      const scopeDir = path.join(nodeModules, scope)
      if (!fs.existsSync(scopeDir)) {
        return
      }
      fs.readdirSync(scopeDir).forEach(name => {
        const pkgFile = path.join(scopeDir, name, 'package.json')
        if (!fs.existsSync(pkgFile)) {
          return
        }
        const pkg = JSON.parse(fs.readFileSync(pkgFile, 'utf8'))
        const mainFile = pkg.main && path.resolve(scopeDir, name, pkg.main)
        if (mainFile && fs.existsSync(mainFile)) {
          config.resolve.alias.set(`${scope}/${name}`, mainFile)
        }
      })
    })

    // vendor 拆包：只拆「入口同步用到」的库，异步路由里的库继续留在各自的异步 chunk，
    // 避免把后台表格/编辑器/播放器重新合并进首屏。
    const ELEMENT_PLUS_TEST = /[\\/]node_modules[\\/](element-plus|@element-plus|@vueuse|lodash-unified|lodash|async-validator|dayjs|memoize-one|normalize-wheel-es|@ctrl|@sxzz|@popperjs)[\\/]/
    const ICONS_TEST = /[\\/]node_modules[\\/]@element-plus[\\/]icons-vue[\\/]/
    // 注意：编辑器（md-editor-v3 / CodeMirror）与 video.js 不单独命名成固定 chunk。
    // webpack 4 里给异步 cacheGroup 固定 name 会把不同路由的匹配模块合并进同一个块，
    // 结果文章页也会被迫下载整个编辑器块。交给 webpack 按动态 import 自动切分，
    // 这些库就只跟着使用它们的路由/组件走。
    config.optimization.splitChunks({
      chunks: 'all',
      minSize: 20000,
      maxInitialRequests: 8,
      maxAsyncRequests: 10,
      cacheGroups: {
        // 图标库单独成块（首屏导航、侧栏都在用，仍然同步加载，便于长期缓存）
        icons: {
          name: 'chunk-icons',
          test: ICONS_TEST,
          chunks: 'initial',
          priority: 50,
          enforce: true
        },
        // Element Plus 公共组件单独成块；后台专用组件不放这里（它们只在异步后台 chunk 里）
        elementPlus: {
          name: 'chunk-element-plus',
          test: ELEMENT_PLUS_TEST,
          chunks: 'initial',
          priority: 40,
          enforce: true
        },
        vendors: {
          name: 'chunk-vendors',
          test: /[\\/]node_modules[\\/]/,
          chunks: 'initial',
          priority: 10,
          enforce: true
        },
        common: {
          name: 'chunk-common',
          minChunks: 2,
          priority: -20,
          chunks: 'initial',
          reuseExistingChunk: true
        }
      }
    })
  },
  devServer: {
    // 使用 8080 端口，避免与本机常用开发端口冲突
    port: 8080,
    https: false,
    open: false
  },
  configureWebpack: {
    plugins: [
      new webpack.DefinePlugin({
        __BUILD_TIME__: JSON.stringify(buildTime)
      }),
      // jQuery 由 npm 本地打包（1.12.4，项目里还在用 .load(fn) 等 1.x 写法）：
      // 旧代码直接在模块里用全局 $ / jQuery，这里按标识符自动注入，不再依赖 bootcdn 外链
      new webpack.ProvidePlugin({
        $: 'jquery',
        jQuery: 'jquery',
        'window.jQuery': 'jquery'
      }),
      // 打包时额外生成 gzip 文件，减小静态资源传输体积
      new CompressionPlugin({
        algorithm: 'gzip',
        test: /\.js$|\.html$|\.css$/,
        filename: '[path].gz[query]',
        minRatio: 1,
        threshold: 10240,
        deleteOriginalAssets: false
      })
    ]
  }
}
