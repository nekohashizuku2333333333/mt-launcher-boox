# mt-launcher-rebirth 设置页重构设计

**日期**:2026-07-20
**状态**:待审阅
**范围**:重构 `SettingActivity`(设置主页)的 UI 与代码组织,引入统一的"分组列表"视觉风格、自定义行组件、数据驱动的设置项模型。**不改变**任何 SharedPreferences key / 类型 / SQLite 表结构 / 入口契约。

---

## 1. 背景与目标

### 1.1 现状(重构前)
`SettingActivity`(`launcher/settings/SettingActivity.java`,430 行)+ `activity_setting_new.xml`(441 行)存在三类问题:

1. **UI 风格不统一**:上半部是"宫格图标方块"(8 个,顶部文案/桌面列表/壁纸/文本大小/隐藏应用/重启/卸载/关于),下半部是"独立 CheckBox 卡片"(全屏/隐藏底栏/离线/悬浮按钮),两种风格混排,没有统一的行组件。
2. **信息密度低**:每个宫格只有"图标 + 一行短文字",看不出当前值(例如"壁纸"看不出当前是哪个,"文本大小"看不出当前数值)。
3. **入口不完整**:天气设置、锁屏页、刷新屏幕、App 启动记录这 4 个子页**不在设置主页**,只能从桌面伪包名 / MainActivity 进入,设置页作为"总入口"名不副实。
4. **代码重复**:5 个 CheckBox 监听器是 if/else 两段几乎一样的复制粘贴;`findViewById` 大量手写;无任何抽象。
5. **隐藏功能散落**:`lv_inforeback_activity`(信息反馈)、`cb_setting_oldmanmode`(老年模式)用 `visibility="gone"` 藏着,代码还连着。
6. **配色/文案不一致**:CheckBox 说明文字颜色 `#000` 和 `#90000000` 混用;"全屏显示桌面"等文案硬编码,不在 strings.xml。

### 1.2 目标
- 把设置主页改成**统一的"分组列表"风格**(类似系统设置):每个分组有标题,组内若干行,行组件视觉一致。
- 抽一个**自定义组合控件** `SettingRowView`,统一所有行的外观(图标 + 标题 + 当前值/副标题 + 右箭头/CheckBox),设置主页和未来子页都能复用。
- **数据驱动**:用 `SettingItem` 数据模型描述每一项(id / 图标 / 标题 / 类型 / 分组 / 当前值提供者),主页用一个 LinearLayout 循环 `addView` 渲染。增删设置项只改数据列表,不动 XML/Java 逻辑。
- **入口补全**:把天气、锁屏、刷新屏、App 启动记录 4 个子页加进设置页。
- **状态预览**:带子页的导航行右侧显示"当前值摘要",一眼看出当前配置。
- **破坏性操作加确认**:重启桌面、卸载桌面点击后先弹确认对话框。

### 1.3 非目标(YAGNI)
- **不**迁 Kotlin / 不引入 Compose / 不引入 RecyclerView(静态内容用 LinearLayout 足够)。
- **不**重构任何子页(`DeskTopSettingActivity`、`ChoseImagesActivity`、`TextSizeSetting`、`AboutActivity` 等)的内部实现,只改主页。
- **不**改任何 SharedPreferences key 名 / 类型 / 默认值,不动 SQLite 表结构。
- **不**改入口契约(MainActivity 4 处跳转、HindAppSetting、UnInstallDialog 的裸 Intent 调用保持不变)。
- **不**新增长色模式 / 多语言 / Material 3 主题。配色维持现状(黑底白字 + 半透明黑副标题)。
- **不**开放"老年模式""信息反馈"——按用户决定**维持隐藏**(代码与 SP key 保留,UI 不显示)。
- **不**改其他 Activity 的主题(`AppTheme` 不动)。

---

## 2. 视觉设计

### 2.1 整体布局(自上而下)

```
┌─────────────────────────────────────────────┐
│ < 返回   桌面设置              语言|权限|说明书 │ ← 公共标题栏(复用 layout_in_back.xml,不变)
├─────────────────────────────────────────────┤
│                                             │
│  桌面                                        │ ← 分组标题(深灰小字)
│  ┌─────────────────────────────────────┐    │
│  │ 📝  顶部文案      银杏电纸书    >  │    │ ← 导航行(显示当前值)
│  │ 📋  桌面列表      限制一行    >  │    │
│  │ 🖼️  桌面壁纸      知遇        >  │    │
│  └─────────────────────────────────────┘    │
│                                             │
│  显示                                        │
│  ┌─────────────────────────────────────┐    │
│  │ 🔤  文本大小      70/50/17     >  │    │
│  │ ⛶  全屏显示桌面              ☑  │    │ ← 开关行(CheckBox)
│  │ ⬒  隐藏底栏                  ☐  │    │
│  │     隐藏桌面中的底栏...              │    │ ← 说明文字(副行,可选)
│  └─────────────────────────────────────┘    │
│                                             │
│  应用                                        │
│  ┌─────────────────────────────────────┐    │
│  │ 👁  隐藏应用管理              >  │    │
│  │ 📊  应用启动记录              >  │    │
│  └─────────────────────────────────────┘    │
│                                             │
│  系统                                        │
│  ┌─────────────────────────────────────┐    │
│  │ ☀️  天气            北京        >  │    │
│  │ 🔒  锁屏页                    >  │    │
│  │ 🔄  刷新屏幕                   >  │    │
│  │ ⊕  悬浮按钮                   ☑  │    │
│  │     返回键需要开启无障碍服务...      │    │
│  │ ✈  离线模式                   ☐  │    │
│  └─────────────────────────────────────┘    │
│                                             │
│  关于                                        │
│  ┌─────────────────────────────────────┐    │
│  │ ℹ️  关于和软件更新            >  │    │
│  │ ⟳  重启桌面                   >  │    │ ← 破坏性,点击弹确认框
│  │ ⚠  卸载梅糖桌面               >  │    │ ← 破坏性,复用 UnInstallDialog
│  └─────────────────────────────────────┘    │
│                                             │
│        部分功能设置后需要重启桌面生效          │ ← 底部提示(保留 need_reboot)
└─────────────────────────────────────────────┘
```

### 2.2 单行视觉规格(`SettingRowView`)

行高约 56dp,左右各 16dp padding,内部分三块:

```
┌─ 24dp ──── 8dp gap ───────────────────── 8dp gap ── wrap ─┐
│                                                            │
│  [图标]   标题(16sp 黑)              当前值/副标题(13sp)  [>]│
│           (可选)说明(12sp #90000000)                       │
│                                                            │
└────────────────────────────────────────────────────────────┘
↑ 整行可点击(background = ?attr/selectableItemBackground)
```

**三种行类型**(`SettingRowView.setType()` 控制):

| 类型 | 右侧控件 | 点击行为 | 示例 |
|---|---|---|---|
| `NAV`(导航) | 当前值文本 + 右箭头 `>` | 跳子 Activity | 顶部文案 / 壁纸 / 文本大小 / 关于 |
| `TOGGLE`(开关) | CheckBox(无文字,文字在标题位) | 切换 CheckBox,写 SP,触发 MainActivity 的 check_xxx 应用方法 | 全屏 / 隐藏底栏 / 离线 / 悬浮按钮 |
| `ACTION`(动作) | 右箭头 `>` | 弹确认框或直接执行 | 重启桌面 / 卸载 / 刷新屏幕 |

**说明副行**:`TOGGLE` 行可附带一段说明文字(`info_for_hindbottom` 等),在 CheckBox 下方一行 12sp #90000000 显示。`NAV`/`ACTION` 行一般不带说明。

**视觉约束**:
- 背景:行容器白底 `#FFFFFF`,点击波纹用 `?attr/selectableItemBackground`(不破坏墨水屏显示)。
- 分组容器:用现有的圆角 drawable `shaper_yuanjiao_lins_show` 包起来,组内行之间用 1px `#1A000000` 分隔线(可用 `divider` drawable 或在 `SettingRowView` 底部画)。
- 分组标题:14sp `#90000000`,左 padding 24dp,上下各 8dp。
- 图标:24dp,黑色 vector drawable(尽量复用现有 `ic_setting_*`,必要时补 4 个新图标:锁屏、刷新屏、App启动记录、悬浮按钮)。

### 2.3 配色(沿用现状,不引入新色)

| 用途 | 颜色 |
|---|---|
| 背景 | `#FFFFFF` |
| 标题文字 | `#000000` |
| 说明/副标题/分组标题 | `#90000000`(半透明黑) |
| 分隔线 | `#1A000000` |
| 图标 | `#000000` |

### 2.4 与现状的视觉差异
- 取消"宫格图标方块",改为列表;每行信息密度提升(多了当前值摘要和副标题)。
- 取消"独立 CheckBox 卡片"的圆角背景,CheckBox 整合进行内。
- 5 个分组用分组标题分隔,层级更清晰。

---

## 3. 架构设计

### 3.1 目录结构(改动后)

```
app/src/main/java/com/etang/mt_launcher/
├── launcher/
│   ├── MainActivity.java                  [不改] 入口契约不变
│   └── settings/
│       ├── SettingActivity.java           [重写] 从 430 行缩到约 200 行,数据驱动渲染
│       ├── SettingItem.java               [新] 设置项数据模型
│       ├── SettingGroup.java              [新] 分组数据模型(标题 + List<SettingItem>)
│       ├── SettingsCatalog.java           [新] 设置项目录(静态列表,定义所有项)
│       ├── SettingValueProvider.java      [新] 接口,提供"当前值摘要"文本
│       └── view/
│           └── SettingRowView.java        [新] 自定义组合控件
└── tool/...(全部不改)

app/src/main/res/
├── layout/
│   ├── activity_setting_new.xml           [重写] 改成 LinearLayout 容器 + 分组结构
│   └── view_setting_row.xml               [新] SettingRowView 的布局
├── values/
│   └── strings.xml                        [补] 把硬编码的"全屏显示桌面"等补成 string key
└── drawable/                              [补] 缺失的图标(锁屏/刷新屏/启动记录等,优先复用现有)
```

### 3.2 数据模型

```java
// SettingItem.java
public class SettingItem {
    public enum Type { NAV, TOGGLE, ACTION }

    public final String id;                 // 唯一标识,如 "top_text"/"wallpaper"/"fullscreen"
    public final Type type;                 // 行类型
    public final int iconRes;               // 图标 drawable 资源
    public final int titleRes;              // 标题 string 资源
    public final int descRes;               // 说明 string 资源,0 表示无
    public final SettingValueProvider valueProvider;  // 当前值摘要,null 表示不显示

    // 构造器省略...
}

// SettingGroup.java
public class SettingGroup {
    public final int titleRes;              // 分组标题 string 资源,0 表示无标题
    public final List<SettingItem> items;
    // 构造器省略...
}

// SettingValueProvider.java(函数式接口,Java 8 单方法)
public interface SettingValueProvider {
    /** 返回当前值摘要文本,例如"知遇"/"70/50/17"/"限制一行";返回空串则不显示。 */
    String currentValue(Context ctx);
}
```

### 3.3 设置项目录(完整列表)

`SettingsCatalog` 是个纯静态数据类,定义所有分组和项。所有 SP/SQLite 读取都在 `valueProvider` 里**懒求值**(每次 `onResume` 重新调一次刷新摘要)。

```java
public final class SettingsCatalog {

    public static List<SettingGroup> all() {
        return Arrays.asList(
            // ── 桌面 ──
            group(R.string.settings_group_desktop, Arrays.asList(
                item("top_text",     NAV,    R.drawable.ic_setting_inforeback, R.string.setting_toptext,
                     ctx -> readTopText(ctx)),                                // SQLite name 表
                item("desktop_list", NAV,    R.drawable.ic_setting_applist,   R.string.setting_desktoplist,
                     ctx -> describeAppListState(ctx)),                       // info_app_list_state SP
                item("wallpaper",    NAV,    R.drawable.ic_setting_desktopback, R.string.setting_desktopimage,
                     ctx -> describeWallpaper(ctx))                           // images_info SP
            )),

            // ── 显示 ──
            group(R.string.settings_group_display, Arrays.asList(
                item("text_size",    NAV,    R.drawable.ic_setting_textsize, R.string.steeing_textsize,
                     ctx -> describeTextSize(ctx)),                            // timetext_* SP
                toggle("fullscreen", R.drawable.ic_setting_fullscreen, R.string.setting_fullscreen,
                       R.string.info_for_fullscreen, SP_KEY_FULL_WINDOWS),     // setting_full_windows
                toggle("hide_bar",   R.drawable.ic_setting_hidebar, R.string.setting_checkbox_hindbar,
                       R.string.info_for_hindbottom, SP_KEY_HIND_ICO)          // setting_ico_hind
            )),

            // ── 应用 ──
            group(R.string.settings_group_apps, Arrays.asList(
                nav("hidden_apps",   R.drawable.ic_setting_hindapp, R.string.setting_hindapp),
                nav("app_logs",      R.drawable.ic_setting_applogs, R.string.setting_applogs)
            )),

            // ── 系统 ──
            group(R.string.settings_group_system, Arrays.asList(
                item("weather",      NAV,    R.drawable.ic_setting_weather, R.string.setting_weather,
                     ctx -> describeWeather(ctx)),                             // isHind_weather SP + wather_city SQLite
                nav("locker",        R.drawable.ic_setting_locker, R.string.setting_locker),
                action("refresh_screen", R.drawable.ic_setting_refresh, R.string.setting_refresh_screen),
                toggle("floating",   R.drawable.ic_setting_floating, R.string.setting_floating_button,
                       R.string.accessibility_perm_tip, SP_KEY_FLOATING),      // floating_button (Boolean!)
                toggle("offline",    R.drawable.ic_setting_offline, R.string.setting_offlinemode,
                       R.string.info_for_offlinemode, SP_KEY_OFFLINE)          // offline
            )),

            // ── 关于 ──
            group(R.string.settings_group_about, Arrays.asList(
                nav("about",         R.drawable.ic_setting_about, R.string.setting_about),
                action("restart",    R.drawable.ic_setting_restart, R.string.setting_restartlauncher),
                action("uninstall",  R.drawable.ic_setting_uninstall, R.string.setting_uninstalllacunher)
            ))
        );
    }

    // SP key 常量(保持原 key 名,绝不改)
    static final String SP_INFO = "info";
    static final String SP_KEY_HIND_ICO      = "setting_ico_hind";   // String "true"/"false"
    static final String SP_KEY_OFFLINE       = "offline";            // String "true"/"false"
    static final String SP_KEY_FULL_WINDOWS  = "setting_full_windows"; // String "true"/"false"
    static final String SP_KEY_FLOATING      = "floating_button";    // Boolean (注意类型不同!)

    // ... describeXxx() 辅助方法:读 SP / SQLite,返回中文摘要
}
```

### 3.4 自定义 View:`SettingRowView`

继承 `LinearLayout`(vertical),通过 inflate `view_setting_row.xml` 初始化。

```java
public class SettingRowView extends LinearLayout {
    private ImageView iconView;
    private TextView titleView;
    private TextView descView;       // 说明副行,可选
    private TextView valueView;      // 当前值摘要,NAV 才显示
    private View arrowView;          // 右箭头,NAV/ACTION 显示
    private CheckBox checkBox;       // TOGGLE 才显示

    public SettingRowView(Context ctx, AttributeSet attrs) { ... }

    /** 绑定一个 SettingItem,渲染对应类型。 */
    public void bind(SettingItem item) {
        // 1. 设图标、标题
        // 2. 根据 item.type 控制 valueView/arrowView/checkBox 的可见性
        // 3. 如果有 descRes,显示说明副行;否则隐藏 descView
        // 4. 整行 setBackground(?attr/selectableItemBackground)
    }

    /** NAV 行:更新右侧当前值文本(由 Activity 在 onResume 调)。 */
    public void setValueText(String text) {
        valueView.setText(text);
        valueView.setVisibility(text.isEmpty() ? GONE : VISIBLE);
    }

    /** TOGGLE 行:设置 CheckBox 选中状态(不触发监听器)。 */
    public void setChecked(boolean checked) { ... }

    /** TOGGLE 行:注册 CheckBox 状态变化回调。 */
    public void setOnCheckedChange(Consumer<Boolean> callback) { ... }

    /** 任意行:注册整行点击回调。 */
    public void setOnClick(Runnable callback) { ... }
}
```

### 3.5 `SettingActivity` 重写后的骨架

```java
public class SettingActivity extends Activity {
    private LinearLayout listContainer;     // ScrollView 里的垂直 LinearLayout
    private List<SettingRowView> navRows = new ArrayList<>();   // 用于 onResume 刷新当前值
    private SharedPreferences sp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 全屏 / 无 Title 不变
        setContentView(R.layout.activity_setting_new);
        sp = getSharedPreferences("info", MODE_PRIVATE);

        // 标题栏(不变)
        bindToolbar();

        // 数据驱动渲染
        listContainer = findViewById(R.id.settings_list);
        for (SettingGroup group : SettingsCatalog.all()) {
            if (group.titleRes != 0) addGroupTitle(group.titleRes);
            for (SettingItem item : group.items) {
                SettingRowView row = new SettingRowView(this);
                row.bind(item);
                wireRow(row, item);     // 注册点击/开关回调
                listContainer.addView(row);
                if (item.type == NAV) navRows.add(row);
            }
           addGroupDivider();
        }

        // 初始化开关行的 CheckBox 当前状态
        refreshToggleStates();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshNavValues();     // 子页改完回来,刷新所有导航行的当前值摘要
    }

    /** 把每个 SettingItem 的回调连上。 */
    private void wireRow(SettingRowView row, SettingItem item) {
        switch (item.id) {
            case "top_text":     row.setOnClick(this::openTopTextDialog); break;
            case "desktop_list": row.setOnClick(this::openActivity(DeskTopSettingActivity.class)); break;
            case "wallpaper":    row.setOnClick(this::openActivity(ChoseImagesActivity.class)); break;
            case "text_size":    row.setOnClick(this::openActivity(TextSizeSetting.class)); break;
            case "hidden_apps":  row.setOnClick(this::openActivity(HindAppSetting.class)); break;
            case "app_logs":     row.setOnClick(this::openActivity(AppUseLogsActivity.class)); break;
            case "weather":      row.setOnClick(this::openActivity(WeatherActivity.class)); break;
            case "locker":       row.setOnClick(this::openActivity(MTLocker.class)); break;
            case "refresh_screen": row.setOnClick(this::openActivity(UireFreshActivity.class)); break;
            case "about":        row.setOnClick(this::openActivity(AboutActivity.class)); break;
            case "restart":      row.setOnClick(this::confirmRestart); break;
            case "uninstall":    row.setOnClick(this::confirmUninstall); break;
            // 开关
            case "fullscreen":   row.setOnCheckedChange(b -> applyToggle(SP_KEY_FULL_WINDOWS, b, this::applyFullWindows)); break;
            case "hide_bar":     row.setOnCheckedChange(b -> applyToggle(SP_KEY_HIND_ICO, b, this::applyHideBar)); break;
            case "floating":     row.setOnCheckedChange(b -> applyFloatingButton(b)); break;     // 特殊:需悬浮窗权限
            case "offline":      row.setOnCheckedChange(b -> applyToggle(SP_KEY_OFFLINE, b, this::applyOffline)); break;
        }
    }

    // ── 开关写入统一封装(消除重复代码) ──
    // 注意类型差异:除 floating_button 是 Boolean,其余是 String "true"/"false"
    private void applyToggle(String key, boolean on, Runnable applyEffect) {
        sp.edit().putString(key, on ? "true" : "false").apply();
        applyEffect.run();
        MTCore.showToast(this, R.string.need_reboot_toast, true);
    }

    // ── 当前值刷新 ──
    private void refreshNavValues() {
        for (SettingRowView row : navRows) {
            // 根据 item 调对应 SettingsCatalog 的 describeXxx
        }
    }
}
```

### 3.6 数据流

```
[启动 SettingActivity]
    └─ SettingsCatalog.all() 返回静态分组列表
    └─ for each group/item:
          new SettingRowView().bind(item)
          wireRow(row, item)              // 连点击/开关回调
          listContainer.addView(row)
    └─ refreshToggleStates()              // 读 SP 初始化 CheckBox

[用户点 NAV 行] → 跳子 Activity → 子页改了 SP/SQLite → 返回
    └─ onResume() → refreshNavValues() → 重算每个 NAV 行的当前值摘要

[用户点 TOGGLE 行] → CheckBox 翻转 → applyToggle(key, b, effect)
    └─ 写 SP(保持原类型)
    └─ applyEffect: 调 MainActivity.check_view_hind / check_offline_mode 等
    └─ Toast 提示"需重启桌面生效"

[用户点 ACTION 行]
    restart → 弹确认 → 重启 MainActivity(沿用现有重启逻辑)
    uninstall → 复用 UnInstallDialog.UninstallApk()
    refresh_screen → 直接跳 UireFreshActivity(局刷闪屏)
```

---

## 4. 兼容性保护(必须守住)

### 4.1 SharedPreferences 类型严格保持

| key | SP 文件 | 类型 | 默认值 | 备注 |
|---|---|---|---|---|
| `setting_ico_hind` | info | String | "false" | 隐藏底栏 |
| `offline` | info | String | "false" | 离线模式 |
| `setting_full_windows` | info | String | "false" | 全屏 |
| `floating_button` | info | **Boolean** | false | **类型不同!必须用 putBoolean** |
| `isHind_weather` | info | Boolean | false | 天气显隐(在 WeatherActivity 写) |
| `images_info` | info | String | (无) | 壁纸,值 applist/mz/ql/ll/zy/app_wallpaper/app_wallpaper_applist |
| `applist_number` | info | String | "auto" | 列数 |
| `appname_state` | info_app_list_state | String | "nope" | one/hind/nope |
| `appblok_state` | info_app_list_state | String | "show_blok_yuan" | 5 选 1 |
| `icon_size` | info | Int | 45 | 应用图标大小 |
| `timetext_hour_size` 等 5 个 | info | String(数字) | "70"/"50"/"17"/"17"/"17" | 文本大小 |

> **新代码读写这些 key 时,类型必须与上表完全一致。**`applyToggle()` 默认用 `putString("true"/"false")`,但 `floating_button` 走单独的 `applyFloatingButton()` 用 `putBoolean`。

### 4.2 入口契约不变
MainActivity 的 4 个跳转点(桌面伪包名 / 长按时钟 / 右滑手势 / 底栏图标)、HindAppSetting、UnInstallDialog 调用 `SettingActivity.class` 的裸 Intent 全部保持,不带 extra。SettingActivity 类名、包路径、`exported` 属性都不改。

### 4.3 顶部文案(昵称)数据源
顶部文案存 SQLite 表 `name(username)`,**不**在 SP。`describeTopText()` 读 SQLite;`openTopTextDialog()` 复用现有 `show_name_dialog()` 逻辑(从 `dialog_name_show.xml` 弹 dialog, RadioButton/EditText 二选一,写 SQLite)。

### 4.4 隐藏功能(老年模式 / 信息反馈)
- **不**在 `SettingsCatalog` 中列出这两项,UI 不可见。
- 现有 SP key(`oldman`)和 InfoRebackActivity 代码**保留**,不删除(避免别处引用报错)。
- 如果以后要开放,只需在 `SettingsCatalog` 加一行即可。

---

## 5. 新增 / 改动资源

### 5.1 strings.xml 新增(把硬编码补成资源 + 新分组标题 + 新项)

```xml
<!-- 设置页新分组标题 -->
<string name="settings_group_desktop">桌面</string>
<string name="settings_group_display">显示</string>
<string name="settings_group_apps">应用</string>
<string name="settings_group_system">系统</string>
<string name="settings_group_about">关于</string>

<!-- 新设置项标题 -->
<string name="setting_weather">天气</string>
<string name="setting_locker">锁屏页</string>
<string name="setting_refresh_screen">刷新屏幕</string>
<string name="setting_applogs">应用启动记录</string>

<!-- 把原硬编码补成资源 -->
<string name="setting_fullscreen">全屏显示桌面</string>
<string name="info_for_fullscreen">开启后桌面将全屏显示</string>
<string name="need_reboot_toast">部分功能需重启桌面生效,请使用"重载梅糖桌面"功能</string>
```

### 5.2 图标
尽量复用现有 `ic_setting_*`,缺失的补:
- `ic_setting_weather`(可用现成的天气相关图标)
- `ic_setting_locker`
- `ic_setting_refresh`
- `ic_setting_applogs`
- `ic_setting_fullscreen` / `ic_setting_hidebar` / `ic_setting_floating` / `ic_setting_offline`(若现有没有合适的)
- 矢量图(`vector drawable`),24dp,黑色 `#000000`。

### 5.3 布局文件
- **重写** `activity_setting_new.xml`:根 `ConstraintLayout` 不变,标题栏 `include layout_in_back` 不变,把 ScrollView 内部换成 `LinearLayout id=settings_list`(空容器,运行时 `addView`)。
- **新增** `view_setting_row.xml`:`SettingRowView` 的内部布局(横向 LinearLayout:图标 / 标题+说明纵向组 / 当前值 / 箭头 / CheckBox)。

### 5.4 drawable
- 复用 `shaper_yuanjiao_lins_show`(分组容器圆角背景)。
- 新增 `setting_row_divider.xml`(1px `#1A000000`,行间分隔)。
- 右箭头 `ic_arrow_right.xml`(24dp 黑色 vector)。

---

## 6. 当前值摘要(NAV 行右侧文本)规则

每项的 `describeXxx()` 实现:

| 项 | 摘要规则 | 示例 |
|---|---|---|
| 顶部文案 | 读 SQLite `name.username`,空则显示"未设置" | "银杏电纸书" |
| 桌面列表 | 读 `info_app_list_state.appname_state`:one→"限制一行" / hind→"隐藏应用名" / nope→"显示" | "限制一行" |
| 桌面壁纸 | 读 `info.images_info`:applist→"应用列表皮肤" / mz→"妹子" / ql→"情侣" / ll→"萝莉" / zy→"知遇" / app_wallpaper→"系统壁纸" / app_wallpaper_applist→"壁纸+应用列表" | "知遇" |
| 文本大小 | 读 5 个 `timetext_*`,拼成"时/分/名/电/日"或简写"70/50/17" | "70/50/17" |
| 天气 | 读 `info.isHind_weather`:true→"已隐藏" / false→读 SQLite `wather_city.city` | "北京" |

---

## 7. 错误处理与边界

| 场景 | 处理 |
|---|---|
| 读 SP 出现类型不匹配异常(老用户脏数据) | 沿用现状的 try/catch 兜底,Toast 提示并重置 `setting_ico_hind/offline/oldman` 为 "false" |
| SQLite 读 `name` 表失败 | 摘要显示"未设置",不崩溃 |
| 开悬浮按钮但无悬浮窗权限(SDK≥M) | 沿用现状:Toast 提示,CheckBox 还原,跳 `ACTION_MANAGE_OVERLAY_PERMISSION` |
| 用户在子页把 wallpaper 改了,返回设置页 | onResume 重算,摘要自动更新 |
| 老用户升级(SP 已有 setting_ico_hind="true") | CheckBox 直接读旧值正确显示,无需迁移 |

---

## 8. 测试策略(手动验证清单)

项目无测试框架,本次不引入。实现后按以下清单验证:

1. **入口**:从 MainActivity 的 4 个入口(长按时钟 / 右滑 / 底栏图标 / 桌面伪包名)都能进入新设置页,标题"桌面设置",右上角"语言|权限|说明书"按钮可见且可跳。
2. **导航行当前值**:首次进入,每行右侧摘要正确(顶部文案读 SQLite、壁纸读 SP、文本大小读 SP)。
3. **子页往返刷新**:进入"壁纸"改成"萝莉"返回,摘要从"知遇"变成"萝莉"。
4. **开关行为**:
   - 全屏开关翻转 → SP `setting_full_windows` 变 "true"/"false",Toast 提示。
   - 隐藏底栏开关 → `setting_ico_hind` 同步,触发 `MainActivity.check_view_hind`。
   - 悬浮按钮开关 → 无权限时 CheckBox 自动还原并跳权限页;有权限时启停 `FloatingButtonService`,`floating_button`(Boolean)同步。
   - 离线模式开关 → `offline` 同步。
5. **破坏性操作**:
   - 重启桌面 → 弹确认 → 点确认后重启 MainActivity(沿用原逻辑)。
   - 卸载 → 弹 `UnInstallDialog` → 流程不变。
6. **老用户兼容**:在旧版本上把"隐藏底栏"打开,升级到新版本,进入设置页 CheckBox 应为选中态。
7. **隐藏功能不可见**:老年模式、信息反馈在设置页 UI 上看不到(代码保留)。
8. **旋转/全屏**:横竖屏切换、全屏沉浸式行为与旧版一致。

---

## 9. 风险与未确认项

| 项 | 说明 | 缓解 |
|---|---|---|
| 新增图标缺素材 | 锁屏/刷新屏/启动记录等可能没有现成 drawable | 用简笔矢量画临时占位,或借用 Android 系统内置 `@android:drawable/ic_lock_*` 等;视觉细节后续打磨 |
| `MainActivity.check_view_hind` 等静态方法签名 | 重构时调这些方法必须保持原签名,不能改 | 重构前 grep 确认;不改 MainActivity |
| 顶部文案 dialog 复用 | `show_name_dialog()` 里用 SQLite db,生命周期要正确 | dialog 弹出时确保 `db` 已初始化(沿用原 initView 顺序) |
| 整行点击与 CheckBox 的事件冲突 | TOGGLE 行整行点击应该翻转 CheckBox,但 CheckBox 自己也能点 | 整行 onClickListener 里调 `checkBox.toggle()`,CheckBox 自己不设 listener(或设了但不重复翻转) |
| 右箭头和 CheckBox 共存视觉 | 当前设计 NAV 用箭头、TOGGLE 用 CheckBox,不会同时出现 | `SettingRowView.bind()` 根据 type 互斥显示 |

---

## 10. 实现顺序建议(供 writing-plans 参考)

1. **资源准备**:strings.xml 补全、新增 drawable(图标 + 分隔线 + 箭头)、新增 `view_setting_row.xml`。
2. **自定义 View**:`SettingRowView.java`(bind/setValueText/setChecked/setOnClick/setOnCheckedChange)。
3. **数据模型**:`SettingItem.java` / `SettingGroup.java` / `SettingValueProvider.java`。
4. **目录**:`SettingsCatalog.java`(静态列表 + SP 常量 + describeXxx 辅助方法)。
5. **重写布局**:`activity_setting_new.xml`(只保留标题栏 + 空 LinearLayout 容器)。
6. **重写 Activity**:`SettingActivity.java`(渲染骨架 + wireRow + applyToggle + onResume 刷新)。
7. **逐项联调**:NAV 行跳转、TOGGLE 行写 SP、ACTION 行弹框。
8. **手动验证清单**(第 8 节)。
9. **回归**:从 MainActivity 各入口、HindAppSetting、UnInstallDialog 进入设置页,确认无回归。
