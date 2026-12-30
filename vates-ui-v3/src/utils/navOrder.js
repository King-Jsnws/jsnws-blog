/**
 * 合并「默认导航顺序」与「已保存的导航配置」。
 *
 * 规则：
 * 1. 以默认顺序（NAV_META）为骨架；
 * 2. 已保存配置里出现的键，按保存顺序排列（后台拖过序就尊重后台）；
 * 3. 保存配置里没有的新键（如后加的音乐、茶室）按默认位置插到「最近的已知前驱」之后，
 *    不会再被追加到末尾；
 * 4. 显隐按保存值，未保存的键默认可见。
 *
 * @param {string[]} defaultKeys 默认顺序
 * @param {Array<{key: string, visible?: boolean}>} saved 已保存配置（数组顺序即保存顺序）
 * @returns {{keys: string[], visible: Object<string, boolean>}}
 */
export function mergeNavConfig(defaultKeys, saved) {
  const visible = {};
  const known = [];
  (Array.isArray(saved) ? saved : []).forEach((item) => {
    if (!item || !item.key || defaultKeys.indexOf(item.key) === -1) {
      return;
    }
    if (known.indexOf(item.key) !== -1) {
      return;
    }
    known.push(item.key);
    visible[item.key] = item.visible !== false;
  });

  // 没有可用保存配置：直接用默认顺序
  if (!known.length) {
    return {keys: defaultKeys.slice(), visible};
  }

  const keys = known.slice();
  defaultKeys.forEach((key) => {
    if (keys.indexOf(key) !== -1) {
      return;
    }
    // 找默认顺序里它前面最近的一个已知键，插到它后面
    const index = defaultKeys.indexOf(key);
    let anchor = null;
    for (let i = index - 1; i >= 0; i -= 1) {
      if (keys.indexOf(defaultKeys[i]) !== -1) {
        anchor = defaultKeys[i];
        break;
      }
    }
    const position = anchor === null ? 0 : keys.indexOf(anchor) + 1;
    keys.splice(position, 0, key);
  });

  return {keys, visible};
}
