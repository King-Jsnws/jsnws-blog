/**
 * 自绘线性图标库：统一 viewBox 24、20px、1.6 描边、圆角端点。
 * 仅使用基础几何路径，不引用任何第三方图标资源。
 */
const s = (inner) => inner

export const lineIconPaths = {
  Search: s('<circle cx="10.5" cy="10.5" r="6.5"/><path d="M15.6 15.6 21 21"/>'),
  Close: s('<path d="M6 6l12 12M18 6 6 18"/>'),
  Bell: s(
    '<path d="M6 16.2v-4.6a6 6 0 0 1 12 0v4.6l1.6 2.2H4.4L6 16.2Z"/><path d="M10 20.4a2.1 2.1 0 0 0 4 0"/>'
  ),
  BellFilled: s(
    '<path d="M6 16.2v-4.6a6 6 0 0 1 12 0v4.6l1.6 2.2H4.4L6 16.2Z" fill="currentColor" fill-opacity=".14"/><path d="M10 20.4a2.1 2.1 0 0 0 4 0"/>'
  ),
  Brush: s(
    '<path d="M14.2 4.6l5.2 5.2-8.2 8.2H6v-5.2l8.2-8.2Z"/><path d="M12.6 6.2l5.2 5.2"/><path d="M6.4 17.6c-1.3.4-2.2 1.3-2.6 2.6 1.3-.4 2.2-1.3 2.6-2.6Z"/>'
  ),
  MagicStick: s(
    '<path d="M5 19 15.8 8.2"/><path d="M14 6.4 17.6 10"/><path d="M18.6 4v3.4M17 5.7h3.2M6.4 4.6v2.6M5.1 5.9h2.6M19.4 15.2v2.6M18.1 16.5h2.6"/>'
  ),
  CaretLeft: s('<path d="M14.8 5.2 8 12l6.8 6.8"/>'),
  CaretRight: s('<path d="M9.2 5.2 16 12l-6.8 6.8"/>'),
  ArrowDown: s('<path d="M12 4.5v15"/><path d="M6.4 13.9 12 19.5l5.6-5.6"/>'),
  ArrowUp: s('<path d="M12 19.5v-15"/><path d="M6.4 10.1 12 4.5l5.6 5.6"/>'),
  Check: s('<path d="M5 12.4 9.8 17 19 6.8"/>'),
  CircleCheckFilled: s(
    '<circle cx="12" cy="12" r="8.4" fill="currentColor" fill-opacity=".12"/><path d="M8.2 12.3 10.9 15l4.9-5.6"/>'
  ),
  WarningFilled: s(
    '<path d="M12 4.4 21 19.6H3L12 4.4Z" fill="currentColor" fill-opacity=".12"/><path d="M12 9.6v4.4"/><circle cx="12" cy="17" r=".9" fill="currentColor" stroke="none"/>'
  ),
  CopyDocument: s('<rect x="9" y="9" width="10.4" height="11.6" rx="2.4"/><path d="M15.4 6.4A2.4 2.4 0 0 0 13 4H6.4A2.4 2.4 0 0 0 4 6.4V16"/>'),
  DataAnalysis: s('<path d="M4 4v16h16"/><path d="M8 16.4v-4.2M12.4 16.4V8.6M16.8 16.4v-6.2"/>'),
  Delete: s('<path d="M4.6 7h14.8"/><path d="M9.4 7V4.8h5.2V7"/><path d="M6.6 7l1 12.2h8.8L17.4 7"/><path d="M10.4 10.6v5.4M13.6 10.6v5.4"/>'),
  Document: s('<path d="M6.4 3.6h7.8l4.4 4.4v12.4H6.4V3.6Z"/><path d="M14.2 3.6V8h4.4"/><path d="M9 12.4h6M9 15.8h6"/>'),
  Download: s('<path d="M12 4v10.4"/><path d="M7.8 10.4 12 14.6l4.2-4.2"/><path d="M4.6 16.6v2.8h14.8v-2.8"/>'),
  EditPen: s('<path d="M15.4 4.8 19.2 8.6 8.8 19H5v-3.8L15.4 4.8Z"/><path d="M13.4 6.8l3.8 3.8"/>'),
  UploadFilled: s(
    '<path d="M12 16V5.6"/><path d="M7.8 9.8 12 5.6l4.2 4.2"/><path d="M4.6 15.4v4h14.8v-4" fill="currentColor" fill-opacity=".1"/>'
  ),
  Headset: s('<path d="M4.6 15v-3.2a7.4 7.4 0 0 1 14.8 0V15"/><rect x="3.4" y="13.4" width="3.6" height="6.2" rx="1.8"/><rect x="17" y="13.4" width="3.6" height="6.2" rx="1.8"/>'),
  InfoFilled: s('<circle cx="12" cy="12" r="8.6" fill="currentColor" fill-opacity=".1"/><path d="M12 10.8v5.4"/><circle cx="12" cy="7.9" r=".95" fill="currentColor" stroke="none"/>'),
  Link: s('<path d="M10.2 13.8a4 4 0 0 1 0-5.6l1.8-1.8a4 4 0 0 1 5.6 5.6l-1.8 1.8"/><path d="M13.8 10.2a4 4 0 0 1 0 5.6l-1.8 1.8a4 4 0 0 1-5.6-5.6l1.8-1.8"/>'),
  List: s('<path d="M8.6 6.4H20M8.6 12H20M8.6 17.6H20"/><circle cx="4.4" cy="6.4" r="1"/><circle cx="4.4" cy="12" r="1"/><circle cx="4.4" cy="17.6" r="1"/>'),
  Loading: s('<path d="M12 3.6a8.4 8.4 0 1 1-8.4 8.4" />'),
  Plus: s('<path d="M12 5v14M5 12h14"/>'),
  Menu: s('<path d="M4 7h16M4 12h16M4 17h16"/>'),
  Microphone: s('<rect x="9" y="3.4" width="6" height="11" rx="3"/><path d="M6 11.6a6 6 0 0 0 12 0"/><path d="M12 17.6v3M9 20.6h6"/>'),
  Mute: s('<path d="M4.6 9.4h3.4l4-3.4v12l-4-3.4H4.6V9.4Z"/><path d="M16 9.6l4.4 4.8M20.4 9.6 16 14.4"/>'),
  Paperclip: s('<path d="M17.8 11.4 11 18.2a4.2 4.2 0 0 1-6-6l7.4-7.4a3 3 0 0 1 4.2 4.2l-7.2 7.2a1.8 1.8 0 0 1-2.6-2.6l6.6-6.6"/>'),
  Picture: s('<rect x="3.6" y="4.6" width="16.8" height="14.8" rx="2.4"/><circle cx="8.6" cy="9.4" r="1.5"/><path d="M4.4 16.6 9.6 12l3.4 3.2 2.6-2.4 3.8 3.6"/>'),
  Promotion: s('<path d="M20.4 3.6 3.8 10.4l6.4 2.8 2.8 6.4 7.4-16Z"/><path d="M10.2 13.2 20.4 3.6"/>'),
  RefreshLeft: s('<path d="M4.6 12a7.4 7.4 0 1 0 2.4-5.4"/><path d="M4.4 4.4v4.2h4.2"/>'),
  RefreshRight: s('<path d="M19.4 12a7.4 7.4 0 1 0-2.4 5.4"/><path d="M19.6 4.4v4.2h-4.2"/>'),
  Setting: s(
    '<path d="M4 7h7.6M17.6 7H20M4 12h2.4M11.2 12H20M4 17h7.6M17.6 17H20"/><circle cx="14.8" cy="7" r="2.1"/><circle cx="8.4" cy="12" r="2.1"/><circle cx="14.8" cy="17" r="2.1"/>'
  ),
  Share: s('<circle cx="6" cy="12" r="2.6"/><circle cx="18" cy="6.4" r="2.6"/><circle cx="18" cy="17.6" r="2.6"/><path d="M8.3 10.8 15.7 7.6M8.3 13.2l7.4 3.2"/>'),
  Sort: s('<path d="M8 4.6v14.8M5 16.4 8 19.4l3-3"/><path d="M16 19.4V4.6M13 7.6 16 4.6l3 3"/>'),
  Star: s('<path d="M12 4.2l2.4 5 5.5.7-4 3.9 1 5.5-4.9-2.7-4.9 2.7 1-5.5-4-3.9 5.5-.7L12 4.2Z"/>'),
  Sunny: s('<circle cx="12" cy="12" r="8.2"/><circle cx="9.2" cy="10.1" r=".95" fill="currentColor" stroke="none"/><circle cx="14.8" cy="10.1" r=".95" fill="currentColor" stroke="none"/><path d="M8.7 14.2c.9 1.4 2 2.1 3.3 2.1s2.4-.7 3.3-2.1"/>'),
  Timer: s('<circle cx="12" cy="12.8" r="7.4"/><path d="M12 8.8v4.2l2.8 1.8"/><path d="M9.4 3h5.2"/>'),
  Top: s('<path d="M12 20V8.4"/><path d="M7.4 13 12 8.4l4.6 4.6"/><path d="M5 4.6h14"/>'),
  TopRight: s('<path d="M7 17 17 7"/><path d="M8.4 7H17v8.6"/>'),
  User: s('<circle cx="12" cy="8.4" r="3.8"/><path d="M4.8 20c.8-4 3.7-5.8 7.2-5.8s6.4 1.8 7.2 5.8"/>'),
  VideoPause: s('<rect x="7" y="5.4" width="3.4" height="13.2" rx="1.2"/><rect x="13.6" y="5.4" width="3.4" height="13.2" rx="1.2"/>'),
  VideoPlay: s('<path d="M8 5.6 18.6 12 8 18.4V5.6Z"/>'),
  ChatDotRound: s('<path d="M4.4 6.6A2.6 2.6 0 0 1 7 4h10a2.6 2.6 0 0 1 2.6 2.6v7.2A2.6 2.6 0 0 1 17 16.4h-5.4L7 20v-3.6h-.6A2 2 0 0 1 4.4 14.2V6.6Z"/><circle cx="8.8" cy="10.2" r=".9" fill="currentColor" stroke="none"/><circle cx="12" cy="10.2" r=".9" fill="currentColor" stroke="none"/><circle cx="15.2" cy="10.2" r=".9" fill="currentColor" stroke="none"/>'),
  ChatLineRound: s('<path d="M4.4 6.6A2.6 2.6 0 0 1 7 4h10a2.6 2.6 0 0 1 2.6 2.6v7.2A2.6 2.6 0 0 1 17 16.4h-5.4L7 20v-3.6h-.6A2 2 0 0 1 4.4 14.2V6.6Z"/><path d="M8 9h8M8 12.4h5.4"/>'),
  ChatLineSquare: s('<rect x="3.8" y="4.4" width="16.4" height="13.2" rx="2.4"/><path d="M8.4 17.6 8 21l4-3.4"/><path d="M7.8 9h8.4M7.8 12.6h5.6"/>')
}
