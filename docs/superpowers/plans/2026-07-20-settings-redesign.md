# mt-launcher-rebirth 设置页重构 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把 `SettingActivity` 从"宫格 + 独立 CheckBox 卡片"混排重构成"分组列表 + 统一行组件 + 数据驱动",补全 4 个子页入口,守住所有 SP/SQLite/入口兼容性。

**Architecture:** 新建自定义 `SettingRowView`(三种行类型:NAV/TOGGLE/ACTION)、数据模型(`SettingItem`/`SettingGroup`/`SettingValueProvider`/`SettingsCatalog`)、重写 `activity_setting_new.xml` 与 `SettingActivity.java`。技术栈仍是 Java + 原生 XML,不引入新依赖,不改任何子页、MainActivity、SP key、SQLite 表、入口契约。

**Tech Stack:** Java(兼容 minSdk 15,**不能用 Java 8 lambda / `java.util.function.Consumer` / `Optional`**),Android 原生 View + XML,PNG 图标(沿用项目风格,不引入 vector),AppCompat 已有。

**参考 spec:** `docs/superpowers/specs/2026-07-20-settings-redesign-design.md`

---

## 关键约束(每个 Task 都要遵守)

1. **minSdkVersion 15**:`compileOptions` 不设 sourceCompatibility,默认 Java 7 语法。**禁用** lambda、方法引用、`Consumer`/`Supplier`、`Optional`、Stream。回调用**自定义接口 + 匿名内部类**。
2. **SP key 严格不变**:
   - `info` 文件:`setting_ico_hind`(String)、`offline`(String)、`setting_full_windows`(String)、`floating_button`(**Boolean**,类型不同!)、`images_info`(String)、`applist_number`(String)、`icon_size`(Int)、`timetext_hour_size`/`timetext_min_size`/`nametext_size`/`dianchitext_size`/`datetext_size`(String 数字)、`isHind_weather`(Boolean)。
   - `info_app_list_state` 文件:`appname_state`(String: one/hind/nope)、`appblok_state`(String)。
3. **MainActivity 静态方法签名不变**:`check_view_hind(Context, SharedPreferences)`、`check_offline_mode(Context, SharedPreferences)`、`check_oldman_mode(Context, SharedPreferences)`、`rember_name(Context)`。开关回调必须按这个签名调。
4. **入口契约不变**:`SettingActivity.class` 包路径、`exported=true`、裸 Intent 无 extra —— MainActivity 4 处跳转和 HindAppSetting/UnInstallDialog 调用都保持原样。
5. **顶部文案 / 天气城市走 SQLite `info.db`**,不在 SP。
6. **老年模式 + 信息反馈维持 UI 隐藏**:代码与 SP key 保留但不显示。
7. **破坏性操作弹确认**:重启桌面、卸载。

---

## 文件结构

**新建文件:**
- `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingItem.java` — 设置项数据模型(id/type/icon/title/desc/valueProvider)。
- `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingGroup.java` — 分组模型(titleRes + items)。
- `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingValueProvider.java` — 当前值摘要接口。
- `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingsCatalog.java` — 静态设置项目录 + SP 常量 + describeXxx 辅助方法。
- `app/src/main/java/com/etang/mt_launcher/launcher/settings/view/SettingRowView.java` — 自定义行组合控件。
- `app/src/main/java/com/etang/mt_launcher/launcher/settings/view/SettingRowCallback.java` — 行点击/开关回调接口(规避 Java 8 lambda)。
- `app/src/main/res/layout/view_setting_row.xml` — SettingRowView 内部布局。
- `app/src/main/res/drawable/ic_setting_weather.png` 等(借用现有或补 PNG 图标)。
- `app/src/main/res/drawable/setting_row_divider.xml` — 行间分隔线 drawable。

**重写文件:**
- `app/src/main/res/layout/activity_setting_new.xml` — 只保留标题栏 + ScrollView 内空 LinearLayout 容器。
- `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java` — 430 行 → 约 250 行,数据驱动渲染。

**修改文件:**
- `app/src/main/res/values/strings.xml` — 补 5 个分组标题、4 个新设置项标题、把硬编码"全屏显示桌面"补成 string key。

**不动文件:**
- 所有子 Activity(AboutActivity/DeskTopSettingActivity/ChoseImagesActivity/TextSizeSetting/HindAppSetting/WeatherActivity/MTLocker/UireFreshActivity/AppUseLogsActivity/InfoRebackActivity)。
- MainActivity.java、AndroidManifest.xml、所有 SP key、info.db 表结构、所有 drawable 现有资源。

---

## Task 1: 资源准备(strings + drawable)

**Files:**
- Modify: `app/src/main/res/values/strings.xml`
- Create: `app/src/main/res/drawable/setting_row_divider.xml`

- [ ] **Step 1: 在 strings.xml 末尾(`</resources>` 前)追加新字符串**

打开 `app/src/main/res/values/strings.xml`,在最后一行 `</resources>` 之前插入:

```xml
    <!-- ────── 设置页重构(v2)新增 ────── -->
    <!-- 分组标题 -->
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
    <string name="info_for_fullscreen">开启后桌面将全屏显示，隐藏状态栏与导航栏</string>
    <!-- 重启/卸载确认对话框 -->
    <string name="setting_confirm_restart_title">重启桌面</string>
    <string name="setting_confirm_restart_msg">确定要重启梅糖桌面吗？未保存的设置可能会丢失。</string>
    <string name="setting_confirm_uninstall_title">卸载梅糖桌面</string>
    <string name="setting_confirm_uninstall_msg">确定要卸载梅糖桌面吗？此操作不可恢复。</string>
    <!-- Toast 文案 -->
    <string name="setting_toast_need_reboot">部分功能需重启桌面生效，请使用"重载梅糖桌面"功能</string>
    <string name="setting_toast_floating_no_perm">请授予悬浮窗权限后重新开启</string>
    <string name="setting_toast_floating_on">悬浮按钮已开启</string>
    <string name="setting_toast_floating_off">悬浮按钮已关闭</string>
    <!-- 当前值摘要 -->
    <string name="setting_value_unset">未设置</string>
    <string name="setting_value_appname_one">限制一行</string>
    <string name="setting_value_appname_hind">隐藏应用名</string>
    <string name="setting_value_appname_nope">显示</string>
    <string name="setting_value_weather_hidden">已隐藏</string>
    <!-- 右箭头字符(纯字符,墨水屏友好) -->
    <string name="setting_arrow" translatable="false">＞</string>
```

- [ ] **Step 2: 新建分隔线 drawable `setting_row_divider.xml`**

新建文件 `app/src/main/res/drawable/setting_row_divider.xml`,内容:

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <size android:height="1dp" />
    <solid android:color="#1A000000" />
</shape>
```

- [ ] **Step 3: 准备 4 个新图标(借用现有 PNG,不新增素材)**

检查现有 drawable,确认以下图标存在(已确认):
- `ic_setting_inforeback.png`(顶部文案,复用)
- `ic_setting_applist.png`(桌面列表)
- `ic_setting_desktopback.png`(壁纸)
- `ic_setting_textsize.png`(文本大小)
- `ic_setting_hindapp.png`(隐藏应用)
- `ic_setting_restart.png`(重启)
- `ic_setting_uninstall.png`(卸载)
- `ic_setting_about.png`(关于)
- `ic_weather.png`(天气)

**缺失的图标**(锁屏、刷新屏、应用启动记录、全屏、隐藏底栏、悬浮按钮、离线)**暂时全部借用 `ic_setting.png`(设置图标的占位)**,在 `SettingsCatalog` 里指向 `R.drawable.ic_setting`。后续可单独补图标,不影响功能。

> 实现备忘:在 Task 5 写 `SettingsCatalog` 时,缺失图标统一用 `R.drawable.ic_setting`,并在代码里加 `// TODO: 补充专属图标` 注释。

- [ ] **Step 4: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/res/values/strings.xml app/src/main/res/drawable/setting_row_divider.xml
git commit -m "refactor(settings): 新增设置页重构所需的字符串与分隔线 drawable"
```

---

## Task 2: 自定义行回调接口

**Files:**
- Create: `app/src/main/java/com/etang/mt_launcher/launcher/settings/view/SettingRowCallback.java`

由于 minSdk 15 不能用 `java.util.function.Consumer`,先定义两个单方法接口。

- [ ] **Step 1: 新建回调接口文件**

新建 `app/src/main/java/com/etang/mt_launcher/launcher/settings/view/SettingRowCallback.java`:

```java
package com.etang.mt_launcher.launcher.settings.view;

/**
 * SettingRowView 的回调接口集合。
 * 因为 minSdkVersion 15 不能用 java.util.function.Consumer，单独定义。
 */
public final class SettingRowCallback {

    private SettingRowCallback() {
    }

    /** 整行被点击(NAV / ACTION 行使用)。 */
    public interface OnRowClick {
        void onClick();
    }

    /** TOGGLE 行 CheckBox 状态变化。 */
    public interface OnCheckChange {
        void onChange(boolean checked);
    }
}
```

- [ ] **Step 2: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/java/com/etang/mt_launcher/launcher/settings/view/SettingRowCallback.java
git commit -m "refactor(settings): 新增 SettingRowCallback 行为回调接口"
```

---

## Task 3: SettingRowView 行布局 XML

**Files:**
- Create: `app/src/main/res/layout/view_setting_row.xml`

- [ ] **Step 1: 新建行内部布局**

新建 `app/src/main/res/layout/view_setting_row.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<!--
  SettingRowView 的内部布局。
  结构:[图标] [标题+说明纵向组] [当前值] [箭头] [CheckBox]
  箭头与 CheckBox 互斥(由 SettingRowView.bind 根据 type 控制)。
-->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="horizontal"
    android:gravity="center_vertical"
    android:paddingStart="16dp"
    android:paddingEnd="16dp"
    android:paddingTop="12dp"
    android:paddingBottom="12dp"
    android:minHeight="56dp"
    android:background="?android:attr/selectableItemBackground">

    <!-- 左:图标 32dp -->
    <ImageView
        android:id="@+id/sr_icon"
        android:layout_width="32dp"
        android:layout_height="32dp"
        android:scaleType="fitCenter"
        android:contentDescription="@null" />

    <!-- 中:标题 + 说明(可选) 纵向组 -->
    <LinearLayout
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_weight="1"
        android:orientation="vertical"
        android:layout_marginStart="12dp"
        android:layout_marginEnd="12dp">

        <TextView
            android:id="@+id/sr_title"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:textColor="#000000"
            android:textSize="16sp" />

        <TextView
            android:id="@+id/sr_desc"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="2dp"
            android:textColor="#90000000"
            android:textSize="12sp"
            android:visibility="gone" />
    </LinearLayout>

    <!-- 右1:当前值摘要(NAV 行) -->
    <TextView
        android:id="@+id/sr_value"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginEnd="6dp"
        android:textColor="#90000000"
        android:textSize="13sp"
        android:visibility="gone" />

    <!-- 右2:箭头(NAV / ACTION 行) -->
    <TextView
        android:id="@+id/sr_arrow"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="@string/setting_arrow"
        android:textColor="#90000000"
        android:textSize="16sp"
        android:visibility="gone" />

    <!-- 右3:CheckBox(TOGGLE 行) -->
    <CheckBox
        android:id="@+id/sr_check"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:clickable="false"
        android:focusable="false"
        android:visibility="gone" />

</LinearLayout>
```

> 说明:CheckBox 设 `clickable=false focusable=false`,让整行统一接管点击(避免点击事件穿透冲突)。整行点击时由 `SettingRowView` 代码调 `checkBox.toggle()`。

- [ ] **Step 2: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/res/layout/view_setting_row.xml
git commit -m "refactor(settings): 新增 SettingRowView 行布局 view_setting_row.xml"
```

---

## Task 4: SettingRowView 自定义控件

**Files:**
- Create: `app/src/main/java/com/etang/mt_launcher/launcher/settings/view/SettingRowView.java`

- [ ] **Step 1: 新建自定义 View**

新建 `app/src/main/java/com/etang/mt_launcher/launcher/settings/view/SettingRowView.java`:

```java
package com.etang.mt_launcher.launcher.settings.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.launcher.settings.SettingItem;

/**
 * 设置页统一行组件。
 * 三种类型(由 SettingItem.Type 决定):
 *   - NAV    : 图标 + 标题 + 当前值摘要 + 箭头;整行可点击
 *   - TOGGLE : 图标 + 标题 + (说明副行) + CheckBox;整行点击翻转 CheckBox
 *   - ACTION : 图标 + 标题 + 箭头;整行可点击(由 Activity 决定是否弹确认框)
 *
 * 注意:CheckBox 本身 clickable=false,所有点击由整行处理,避免事件冲突。
 */
public class SettingRowView extends LinearLayout {

    private ImageView iconView;
    private TextView titleView;
    private TextView descView;
    private TextView valueView;
    private TextView arrowView;
    private CheckBox checkBox;

    /** 防止 setChecked() 程序化触发 OnCheckedChangeListener 的标志。 */
    private boolean suppressCheckEvent = false;
    private SettingRowCallback.OnCheckChange checkListener;

    public SettingRowView(Context context) {
        super(context);
        init();
    }

    public SettingRowView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        inflate(getContext(), R.layout.view_setting_row, this);
        iconView = findViewById(R.id.sr_icon);
        titleView = findViewById(R.id.sr_title);
        descView = findViewById(R.id.sr_desc);
        valueView = findViewById(R.id.sr_value);
        arrowView = findViewById(R.id.sr_arrow);
        checkBox = findViewById(R.id.sr_check);

        // CheckBox 状态变化监听:不抑制时回调 Activity
        checkBox.setOnCheckedChangeListener(new CheckBox.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CheckBox buttonView, boolean isChecked) {
                if (!suppressCheckEvent && checkListener != null) {
                    checkListener.onChange(isChecked);
                }
            }
        });
    }

    /**
     * 按 SettingItem 配置行外观。
     * 在 Activity 渲染时调用一次。
     */
    public void bind(SettingItem item) {
        iconView.setImageResource(item.iconRes);
        titleView.setText(item.titleRes);

        // 说明副行
        if (item.descRes != 0) {
            descView.setText(item.descRes);
            descView.setVisibility(VISIBLE);
        } else {
            descView.setVisibility(GONE);
        }

        // 根据 type 控制右侧控件
        switch (item.type) {
            case NAV:
                valueView.setVisibility(VISIBLE);  // 文本内容由 setValueText 控制
                arrowView.setVisibility(VISIBLE);
                checkBox.setVisibility(GONE);
                break;
            case TOGGLE:
                valueView.setVisibility(GONE);
                arrowView.setVisibility(GONE);
                checkBox.setVisibility(VISIBLE);
                break;
            case ACTION:
            default:
                valueView.setVisibility(GONE);
                arrowView.setVisibility(VISIBLE);
                checkBox.setVisibility(GONE);
                break;
        }
    }

    /** NAV 行:更新右侧当前值文本。空串则隐藏。 */
    public void setValueText(String text) {
        if (text == null || text.isEmpty()) {
            valueView.setVisibility(GONE);
        } else {
            valueView.setText(text);
            valueView.setVisibility(VISIBLE);
        }
    }

    /**
     * TOGGLE 行:程序化设置 CheckBox 状态(不触发回调)。
     * Activity 在初始化或 onResume 时调用。
     */
    public void setChecked(boolean checked) {
        suppressCheckEvent = true;
        try {
            checkBox.setChecked(checked);
        } finally {
            suppressCheckEvent = false;
        }
    }

    /** TOGGLE 行:注册 CheckBox 状态变化回调。 */
    public void setOnCheckChangeListener(SettingRowCallback.OnCheckChange listener) {
        this.checkListener = listener;
    }

    /**
     * 注册整行点击回调。
     * 对 TOGGLE 行:整行被点击时自动翻转 CheckBox(从而触发 OnCheckChange)。
     * 对 NAV/ACTION 行:直接回调。
     */
    public void setOnRowClickListener(final SettingRowCallback.OnRowClick listener) {
        setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener == null) return;
                // TOGGLE 行:整行点击 = 翻转 CheckBox
                if (checkBox.getVisibility() == VISIBLE) {
                    checkBox.toggle();
                } else {
                    listener.onClick();
                }
            }
        });
    }
}
```

> 关键点说明:
> - `suppressCheckEvent` 标志确保 `setChecked()` 不触发回调,只有用户真实点击才会回调(避免初始化时写 SP)。
> - 整行点击监听里,TOGGLE 行调 `checkBox.toggle()`(会触发上面的 `OnCheckedChangeListener`),从而走到 Activity 的 `OnCheckChange`。NAV/ACTION 行直接回调 `onClick()`。
> - 整行背景在 XML 里已设 `?android:attr/selectableItemBackground`(API 11+ 支持,墨水屏会变暗反馈)。

- [ ] **Step 2: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/java/com/etang/mt_launcher/launcher/settings/view/SettingRowView.java
git commit -m "refactor(settings): 新增 SettingRowView 自定义行控件"
```

---

## Task 5: 数据模型 SettingItem / SettingGroup / SettingValueProvider

**Files:**
- Create: `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingItem.java`
- Create: `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingGroup.java`
- Create: `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingValueProvider.java`

- [ ] **Step 1: 新建 SettingValueProvider 接口**

`app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingValueProvider.java`:

```java
package com.etang.mt_launcher.launcher.settings;

import android.content.Context;

/**
 * 提供导航行右侧"当前值摘要"文本。
 * 实现类读取 SP/SQLite,返回短中文摘要;返回空串则隐藏摘要。
 */
public interface SettingValueProvider {
    String currentValue(Context ctx);
}
```

- [ ] **Step 2: 新建 SettingItem 数据模型**

`app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingItem.java`:

```java
package com.etang.mt_launcher.launcher.settings;

/**
 * 设置页单项的数据模型(不可变)。
 * 由 SettingsCatalog 静态构造,SettingActivity 渲染时遍历。
 */
public class SettingItem {

    public enum Type {
        /** 导航行:整行点击跳子 Activity,右侧显示当前值摘要 + 箭头。 */
        NAV,
        /** 开关行:整行点击翻转 CheckBox,右侧显示 CheckBox。 */
        TOGGLE,
        /** 动作行:整行点击执行动作(可能弹确认框),右侧显示箭头。 */
        ACTION
    }

    public final String id;
    public final Type type;
    public final int iconRes;
    public final int titleRes;
    /** 说明副行 string 资源,0 表示无。 */
    public final int descRes;
    /** 当前值摘要提供者,null 表示不显示(只有 NAV 行有效)。 */
    public final SettingValueProvider valueProvider;

    private SettingItem(String id, Type type, int iconRes, int titleRes,
                        int descRes, SettingValueProvider valueProvider) {
        this.id = id;
        this.type = type;
        this.iconRes = iconRes;
        this.titleRes = titleRes;
        this.descRes = descRes;
        this.valueProvider = valueProvider;
    }

    /** NAV 行工厂方法。 */
    public static SettingItem nav(String id, int iconRes, int titleRes,
                                   SettingValueProvider valueProvider) {
        return new SettingItem(id, Type.NAV, iconRes, titleRes, 0, valueProvider);
    }

    /** NAV 行工厂方法(无当前值)。 */
    public static SettingItem nav(String id, int iconRes, int titleRes) {
        return new SettingItem(id, Type.NAV, iconRes, titleRes, 0, null);
    }

    /** TOGGLE 行工厂方法(可带说明副行)。 */
    public static SettingItem toggle(String id, int iconRes, int titleRes, int descRes) {
        return new SettingItem(id, Type.TOGGLE, iconRes, titleRes, descRes, null);
    }

    /** ACTION 行工厂方法。 */
    public static SettingItem action(String id, int iconRes, int titleRes) {
        return new SettingItem(id, Type.ACTION, iconRes, titleRes, 0, null);
    }
}
```

- [ ] **Step 3: 新建 SettingGroup 数据模型**

`app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingGroup.java`:

```java
package com.etang.mt_launcher.launcher.settings;

import java.util.Collections;
import java.util.List;

/**
 * 设置页分组:标题 + 若干 SettingItem。
 */
public class SettingGroup {

    /** 分组标题 string 资源,0 表示无标题。 */
    public final int titleRes;
    public final List<SettingItem> items;

    public SettingGroup(int titleRes, List<SettingItem> items) {
        this.titleRes = titleRes;
        this.items = Collections.unmodifiableList(items);
    }
}
```

- [ ] **Step 4: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingItem.java \
        app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingGroup.java \
        app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingValueProvider.java
git commit -m "refactor(settings): 新增 SettingItem/SettingGroup/SettingValueProvider 数据模型"
```

---

## Task 6: SettingsCatalog 设置项目录

**Files:**
- Create: `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingsCatalog.java`

这是核心数据文件,定义所有分组、项、SP key 常量,以及"当前值摘要"的实现。

- [ ] **Step 1: 新建 SettingsCatalog**

`app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingsCatalog.java`:

```java
package com.etang.mt_launcher.launcher.settings;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.tool.sql.MyDataBaseHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 设置页所有项的静态目录。
 * 增删/调整设置项只改本文件,不动 Activity / XML。
 *
 * SP key 严格保持原 key 名(向后兼容老用户配置)。
 */
public final class SettingsCatalog {

    private SettingsCatalog() {
    }

    // ── SP 文件与 key 常量(绝不改名) ──
    public static final String SP_INFO = "info";
    public static final String SP_APP_LIST_STATE = "info_app_list_state";

    public static final String KEY_HIND_ICO      = "setting_ico_hind";    // String "true"/"false"
    public static final String KEY_OFFLINE       = "offline";             // String "true"/"false"
    public static final String KEY_FULL_WINDOWS  = "setting_full_windows";// String "true"/"false"
    public static final String KEY_FLOATING      = "floating_button";     // Boolean!类型不同
    public static final String KEY_IMAGES_INFO   = "images_info";         // String 壁纸
    public static final String KEY_IS_HIND_WEATHER = "isHind_weather";    // Boolean

    public static final String KEY_APPNAME_STATE = "appname_state";       // info_app_list_state 文件
    public static final String KEY_TIMETEXT_HOUR = "timetext_hour_size";
    public static final String KEY_TIMETEXT_MIN  = "timetext_min_size";
    public static final String KEY_NAMETEXT_SIZE = "nametext_size";

    // ── 设置项 ID 常量(供 Activity 用 switch 匹配) ──
    public static final String ID_TOP_TEXT       = "top_text";
    public static final String ID_DESKTOP_LIST   = "desktop_list";
    public static final String ID_WALLPAPER      = "wallpaper";
    public static final String ID_TEXT_SIZE      = "text_size";
    public static final String ID_FULLSCREEN     = "fullscreen";
    public static final String ID_HIDE_BAR       = "hide_bar";
    public static final String ID_HIDDEN_APPS    = "hidden_apps";
    public static final String ID_APP_LOGS       = "app_logs";
    public static final String ID_WEATHER        = "weather";
    public static final String ID_LOCKER         = "locker";
    public static final String ID_REFRESH_SCREEN = "refresh_screen";
    public static final String ID_FLOATING       = "floating";
    public static final String ID_OFFLINE        = "offline";
    public static final String ID_ABOUT          = "about";
    public static final String ID_RESTART        = "restart";
    public static final String ID_UNINSTALL      = "uninstall";

    /** 占位图标(后续补充专属图标)。 */
    private static final int IC_PLACEHOLDER = R.drawable.ic_setting;

    /**
     * 返回所有分组。每次调用都重新构造 List(内部 valueProvider 是无状态的)。
     */
    public static List<SettingGroup> all() {
        List<SettingGroup> groups = new ArrayList<SettingGroup>();

        // ── 桌面 ──
        groups.add(new SettingGroup(R.string.settings_group_desktop, Arrays.asList(
            SettingItem.nav(ID_TOP_TEXT, R.drawable.ic_setting_inforeback,
                            R.string.setting_toptext, new TopTextValueProvider()),
            SettingItem.nav(ID_DESKTOP_LIST, R.drawable.ic_setting_applist,
                            R.string.setting_desktoplist, new AppListValueProvider()),
            SettingItem.nav(ID_WALLPAPER, R.drawable.ic_setting_desktopback,
                            R.string.setting_desktopimage, new WallpaperValueProvider())
        )));

        // ── 显示 ──
        groups.add(new SettingGroup(R.string.settings_group_display, Arrays.asList(
            SettingItem.nav(ID_TEXT_SIZE, R.drawable.ic_setting_textsize,
                            R.string.steeing_textsize, new TextSizeValueProvider()),
            SettingItem.toggle(ID_FULLSCREEN, R.drawable.ic_setting,
                               R.string.setting_fullscreen, R.string.info_for_fullscreen),
            SettingItem.toggle(ID_HIDE_BAR, R.drawable.ic_setting,
                               R.string.setting_checkbox_hindbar, R.string.info_for_hindbottom)
        )));

        // ── 应用 ──
        groups.add(new SettingGroup(R.string.settings_group_apps, Arrays.asList(
            SettingItem.nav(ID_HIDDEN_APPS, R.drawable.ic_setting_hindapp,
                            R.string.setting_hindapp),
            SettingItem.nav(ID_APP_LOGS, IC_PLACEHOLDER, R.string.setting_applogs)
        )));

        // ── 系统 ──
        groups.add(new SettingGroup(R.string.settings_group_system, Arrays.asList(
            SettingItem.nav(ID_WEATHER, R.drawable.ic_weather,
                            R.string.setting_weather, new WeatherValueProvider()),
            SettingItem.nav(ID_LOCKER, IC_PLACEHOLDER, R.string.setting_locker),
            SettingItem.action(ID_REFRESH_SCREEN, IC_PLACEHOLDER, R.string.setting_refresh_screen),
            SettingItem.toggle(ID_FLOATING, IC_PLACEHOLDER,
                               R.string.setting_floating_button, R.string.accessibility_perm_tip),
            SettingItem.toggle(ID_OFFLINE, IC_PLACEHOLDER,
                               R.string.setting_offlinemode, R.string.info_for_offlinemode)
        )));

        // ── 关于 ──
        groups.add(new SettingGroup(R.string.settings_group_about, Arrays.asList(
            SettingItem.nav(ID_ABOUT, R.drawable.ic_setting_about, R.string.setting_about),
            SettingItem.action(ID_RESTART, R.drawable.ic_setting_restart,
                               R.string.setting_restartlauncher),
            SettingItem.action(ID_UNINSTALL, R.drawable.ic_setting_uninstall,
                               R.string.setting_uninstalllacunher)
        )));

        return groups;
    }

    // ════════════ 当前值摘要实现 ════════════

    /** 顶部文案:读 SQLite name.username。 */
    private static class TopTextValueProvider implements SettingValueProvider {
        @Override
        public String currentValue(Context ctx) {
            try {
                MyDataBaseHelper helper = new MyDataBaseHelper(ctx, "info.db", null, 2);
                SQLiteDatabase db = helper.getReadableDatabase();
                Cursor c = db.rawQuery("SELECT username FROM name LIMIT 1", null);
                String result = "";
                try {
                    if (c.moveToFirst()) {
                        result = c.getString(0);
                    }
                } finally {
                    c.close();
                }
                db.close();
                return result == null || result.isEmpty()
                        ? ctx.getString(R.string.setting_value_unset) : result;
            } catch (Exception e) {
                return ctx.getString(R.string.setting_value_unset);
            }
        }
    }

    /** 桌面列表:读 info_app_list_state.appname_state。 */
    private static class AppListValueProvider implements SettingValueProvider {
        @Override
        public String currentValue(Context ctx) {
            String state = ctx.getSharedPreferences(SP_APP_LIST_STATE, Context.MODE_PRIVATE)
                    .getString(KEY_APPNAME_STATE, "nope");
            if ("one".equals(state))  return ctx.getString(R.string.setting_value_appname_one);
            if ("hind".equals(state)) return ctx.getString(R.string.setting_value_appname_hind);
            return ctx.getString(R.string.setting_value_appname_nope);
        }
    }

    /** 壁纸:读 info.images_info 映射到中文。 */
    private static class WallpaperValueProvider implements SettingValueProvider {
        @Override
        public String currentValue(Context ctx) {
            String v = ctx.getSharedPreferences(SP_INFO, Context.MODE_PRIVATE)
                    .getString(KEY_IMAGES_INFO, "applist");
            if ("mz".equals(v))                  return ctx.getString(R.string.setting_imagesetting_name_meizi);
            if ("ql".equals(v))                  return ctx.getString(R.string.setting_imagesetting_name_qinglv);
            if ("ll".equals(v))                  return ctx.getString(R.string.setting_imagesetting_name_luoli);
            if ("zy".equals(v))                  return ctx.getString(R.string.setting_imagesetting_name_zihyu);
            if ("app_wallpaper".equals(v))       return ctx.getString(R.string.setting_imagesetting_name_nowsystemback);
            if ("app_wallpaper_applist".equals(v)) return ctx.getString(R.string.setting_imagesetting_name_nowsystemback_and_applist);
            return ctx.getString(R.string.setting_imagesetting_name_applist);
        }
    }

    /** 文本大小:拼成"时/分/名"。 */
    private static class TextSizeValueProvider implements SettingValueProvider {
        @Override
        public String currentValue(Context ctx) {
            android.content.SharedPreferences sp =
                    ctx.getSharedPreferences(SP_INFO, Context.MODE_PRIVATE);
            String hour = sp.getString(KEY_TIMETEXT_HOUR, "70");
            String min  = sp.getString(KEY_TIMETEXT_MIN, "50");
            String name = sp.getString(KEY_NAMETEXT_SIZE, "17");
            return hour + "/" + min + "/" + name;
        }
    }

    /** 天气:isHind_weather=true 显示"已隐藏",否则读 SQLite wather_city.city。 */
    private static class WeatherValueProvider implements SettingValueProvider {
        @Override
        public String currentValue(Context ctx) {
            boolean hidden = ctx.getSharedPreferences(SP_INFO, Context.MODE_PRIVATE)
                    .getBoolean(KEY_IS_HIND_WEATHER, false);
            if (hidden) return ctx.getString(R.string.setting_value_weather_hidden);
            try {
                MyDataBaseHelper helper = new MyDataBaseHelper(ctx, "info.db", null, 2);
                SQLiteDatabase db = helper.getReadableDatabase();
                Cursor c = db.rawQuery("SELECT city FROM wather_city LIMIT 1", null);
                String city = "";
                try {
                    if (c.moveToFirst()) city = c.getString(0);
                } finally {
                    c.close();
                }
                db.close();
                return city == null || city.isEmpty()
                        ? ctx.getString(R.string.setting_value_unset) : city;
            } catch (Exception e) {
                return ctx.getString(R.string.setting_value_unset);
            }
        }
    }
}
```

> 关键兼容点:
> - 所有 key 名严格按原值(`setting_ico_hind`/`offline`/`setting_full_windows` 是 String,`floating_button`/`isHind_weather` 是 Boolean)。
> - SQLite 读用 `MyDataBaseHelper(ctx, "info.db", null, 2)`,版本号 2 与 SettingActivity 原代码一致。
> - 任何异常都兜底返回 `setting_value_unset`,不崩溃。

- [ ] **Step 2: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingsCatalog.java
git commit -m "refactor(settings): 新增 SettingsCatalog 静态设置项目录与当前值摘要实现"
```

---

## Task 7: 重写 activity_setting_new.xml

**Files:**
- Modify: `app/src/main/res/layout/activity_setting_new.xml`(整体替换)

- [ ] **Step 1: 整体重写布局**

完整覆盖 `app/src/main/res/layout/activity_setting_new.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="#FFFFFF">

    <!-- 标题栏(复用公共组件,不变) -->
    <include
        android:id="@+id/toolbar"
        layout="@layout/layout_in_back"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        app:layout_constraintTop_toTopOf="parent" />

    <!-- 设置项容器(运行时由 SettingActivity 渲染填充) -->
    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:fillViewport="true"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintTop_toBottomOf="@id/toolbar">

        <LinearLayout
            android:id="@+id/settings_list"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:padding="12dp" />

    </ScrollView>

</androidx.constraintlayout.widget.ConstraintLayout>
```

> 说明:
> - 标题栏 `layout_in_back` 不变,继续提供 `lv_back`/`tv_title_text`/`tv_title_button` 三个 id。
> - 内部 LinearLayout `id=settings_list` 是空容器,运行时由 `SettingActivity` `addView` 渲染分组标题 + 行 + 分隔线。
> - 取消了原来 9 个 LinearLayout + 5 个 CheckBox 卡片的所有手写结构。

- [ ] **Step 2: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/res/layout/activity_setting_new.xml
git commit -m "refactor(settings): 重写 activity_setting_new.xml 为空容器,改由代码渲染"
```

---

## Task 8: 重写 SettingActivity(渲染骨架 + 标题栏)

**Files:**
- Modify: `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java`(整体重写)

分两步:先写骨架(渲染 + 标题栏 + 分组容器),回调留 TODO 在 Task 9-11 逐个接入。

- [ ] **Step 1: 整体重写 SettingActivity 骨架**

完整覆盖 `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java`:

```java
package com.etang.mt_launcher.launcher.settings;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.launcher.MainActivity;
import com.etang.mt_launcher.launcher.settings.view.SettingRowCallback;
import com.etang.mt_launcher.launcher.settings.view.SettingRowView;
import com.etang.mt_launcher.tool.mtcore.MTCore;

import java.util.ArrayList;
import java.util.List;

/**
 * 设置主页(v2 重构):分组列表 + 数据驱动渲染。
 *
 * 入口契约不变:仍由 MainActivity 4 处 / HindAppSetting / UnInstallDialog 以裸 Intent 跳入。
 * SP key / SQLite 表 / 子 Activity 全部不变。
 */
public class SettingActivity extends Activity {

    private static final String TAG = "SettingActivity";

    private SharedPreferences spInfo;

    private LinearLayout listContainer;
    /** 所有 NAV 行,用于 onResume 时刷新当前值摘要。 */
    private List<NavRowBinding> navRows = new ArrayList<NavRowBinding>();

    /** NAV 行与其 SettingItem 的绑定记录。 */
    private static class NavRowBinding {
        final SettingRowView view;
        final SettingItem item;
        NavRowBinding(SettingRowView view, SettingItem item) {
            this.view = view;
            this.item = item;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 全屏(沿用原逻辑)
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        requestWindowFeature(FEATURE_NO_TITLE);
        setContentView(R.layout.activity_setting_new);

        spInfo = getSharedPreferences(SettingsCatalog.SP_INFO, MODE_PRIVATE);

        bindToolbar();
        renderSettings();
        applyInitialToggleStates();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAllNavValues();
    }

    // ════════════ 标题栏 ════════════

    private void bindToolbar() {
        TextView title = findViewById(R.id.tv_title_text);
        title.setText(R.string.app_desktopsetting); // "桌面设置"

        // 返回
        findViewById(R.id.lv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // 右上角"语言|权限|说明书"
        TextView btn = findViewById(R.id.tv_title_button);
        btn.setText(R.string.inback_button); // 由原代码推断保持"语言|权限|说明书"语义
        // 注:原代码 setText("语言|权限|说明书") 硬编码,这里沿用硬编码以保兼容
        btn.setText("语言|权限|说明书");
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(getApplicationContext(),
                        com.etang.mt_launcher.launcher.welecome.WelecomeActivity.class);
                intent.putExtra("state", "false");
                startActivity(intent);
                overridePendingTransition(0, 0);
                finish();
            }
        });
    }

    // ════════════ 渲染 ════════════

    private void renderSettings() {
        listContainer = findViewById(R.id.settings_list);
        navRows.clear();
        listContainer.removeAllViews();

        List<SettingGroup> groups = SettingsCatalog.all();
        for (int gi = 0; gi < groups.size(); gi++) {
            SettingGroup group = groups.get(gi);
            // 分组之间留间距
            if (gi > 0) {
                View gap = new View(this);
                gap.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(12)));
                listContainer.addView(gap);
            }
            // 分组标题
            if (group.titleRes != 0) {
                listContainer.addView(buildGroupTitle(group.titleRes));
            }
            // 分组容器(圆角背景包起来)
            LinearLayout groupBox = new LinearLayout(this);
            groupBox.setOrientation(LinearLayout.VERTICAL);
            groupBox.setBackgroundResource(R.drawable.shaper_yuanjiao_lins_show);
            for (int ii = 0; ii < group.items.size(); ii++) {
                SettingItem item = group.items.get(ii);
                SettingRowView row = new SettingRowView(this);
                row.bind(item);
                wireCallbacks(row, item);
                groupBox.addView(row);
                // 行间分隔线(组内最后一行不加)
                if (ii < group.items.size() - 1) {
                    groupBox.addView(buildRowDivider());
                }
                if (item.type == SettingItem.Type.NAV) {
                    navRows.add(new NavRowBinding(row, item));
                }
            }
            listContainer.addView(groupBox);
        }

        // 底部"部分功能需重启"提示
        TextView tip = new TextView(this);
        LinearLayout.LayoutParams tipLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tipLp.topMargin = dp(16);
        tip.setLayoutParams(tipLp);
        tip.setGravity(android.view.Gravity.CENTER);
        tip.setText(R.string.need_reboot);
        tip.setTextColor(0x90000000);
        tip.setTextSize(13);
        listContainer.addView(tip);
    }

    private View buildGroupTitle(int titleRes) {
        TextView tv = new TextView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        lp.leftMargin = dp(8);
        lp.rightMargin = dp(8);
        tv.setLayoutParams(lp);
        tv.setText(titleRes);
        tv.setTextColor(0x90000000);
        tv.setTextSize(14);
        return tv;
    }

    private View buildRowDivider() {
        View div = new View(this);
        div.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
        div.setBackgroundResource(R.drawable.setting_row_divider);
        return div;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    // ════════════ 回调接线(Task 9-11 实现) ════════════

    private void wireCallbacks(SettingRowView row, SettingItem item) {
        switch (item.id) {
            // ── NAV ──
            case SettingsCatalog.ID_TOP_TEXT:
                row.setOnRowClickListener(new SettingRowCallback.OnRowClick() {
                    @Override public void onClick() { openTopTextDialog(); }
                });
                break;
            case SettingsCatalog.ID_DESKTOP_LIST:
                row.setOnRowClickListener(switchTo(DeskTopSettingActivity.class));
                break;
            case SettingsCatalog.ID_WALLPAPER:
                row.setOnRowClickListener(switchTo(
                        com.etang.mt_launcher.launcher.settings.launcherimage.ChoseImagesActivity.class));
                break;
            case SettingsCatalog.ID_TEXT_SIZE:
                row.setOnRowClickListener(switchTo(TextSizeSetting.class));
                break;
            case SettingsCatalog.ID_HIDDEN_APPS:
                row.setOnRowClickListener(switchTo(
                        com.etang.mt_launcher.launcher.settings.hindapp.HindAppSetting.class));
                break;
            case SettingsCatalog.ID_APP_LOGS:
                row.setOnRowClickListener(switchTo(
                        com.etang.mt_launcher.launcher.settings.uselogs.AppUseLogsActivity.class));
                break;
            case SettingsCatalog.ID_WEATHER:
                row.setOnRowClickListener(switchTo(
                        com.etang.mt_launcher.launcher.settings.weather.WeatherActivity.class));
                break;
            case SettingsCatalog.ID_LOCKER:
                row.setOnRowClickListener(switchTo(
                        com.etang.mt_launcher.launcher.settings.locker.MTLocker.class));
                break;
            case SettingsCatalog.ID_REFRESH_SCREEN:
                row.setOnRowClickListener(switchTo(
                        com.etang.mt_launcher.launcher.settings.uirefresh.UireFreshActivity.class));
                break;
            case SettingsCatalog.ID_ABOUT:
                row.setOnRowClickListener(switchTo(
                        com.etang.mt_launcher.launcher.settings.about.AboutActivity.class));
                break;
            // ── ACTION ──
            case SettingsCatalog.ID_RESTART:
                row.setOnRowClickListener(new SettingRowCallback.OnRowClick() {
                    @Override public void onClick() { confirmRestart(); }
                });
                break;
            case SettingsCatalog.ID_UNINSTALL:
                row.setOnRowClickListener(new SettingRowCallback.OnRowClick() {
                    @Override public void onClick() { confirmUninstall(); }
                });
                break;
            // ── TOGGLE ──
            case SettingsCatalog.ID_FULLSCREEN:
                row.setOnCheckChangeListener(new SettingRowCallback.OnCheckChange() {
                    @Override public void onChange(boolean c) { onFullWindowsToggled(c); }
                });
                break;
            case SettingsCatalog.ID_HIDE_BAR:
                row.setOnCheckChangeListener(new SettingRowCallback.OnCheckChange() {
                    @Override public void onChange(boolean c) { onHideBarToggled(c); }
                });
                break;
            case SettingsCatalog.ID_FLOATING:
                row.setOnCheckChangeListener(new SettingRowCallback.OnCheckChange() {
                    @Override public void onChange(boolean c) { onFloatingToggled(c); }
                });
                break;
            case SettingsCatalog.ID_OFFLINE:
                row.setOnCheckChangeListener(new SettingRowCallback.OnCheckChange() {
                    @Override public void onChange(boolean c) { onOfflineToggled(c); }
                });
                break;
        }
    }

    /** 启动子 Activity 的通用回调工厂。 */
    private SettingRowCallback.OnRowClick switchTo(final Class<? extends android.app.Activity> cls) {
        return new SettingRowCallback.OnRowClick() {
            @Override
            public void onClick() {
                startActivity(new Intent(SettingActivity.this, cls));
                overridePendingTransition(0, 0);
            }
        };
    }

    // ════════════ 初始化开关状态 ════════════

    private void applyInitialToggleStates() {
        // 沿用原代码的兜底:读取出错时重置
        try {
            String hindIco = spInfo.getString(SettingsCatalog.KEY_HIND_ICO, "false");
            String offline = spInfo.getString(SettingsCatalog.KEY_OFFLINE, "false");
            String fullWin = spInfo.getString(SettingsCatalog.KEY_FULL_WINDOWS, "false");
            boolean floating = spInfo.getBoolean(SettingsCatalog.KEY_FLOATING, false);

            updateToggleRow(SettingsCatalog.ID_FULLSCREEN, "true".equals(fullWin));
            updateToggleRow(SettingsCatalog.ID_HIDE_BAR, "true".equals(hindIco));
            updateToggleRow(SettingsCatalog.ID_OFFLINE, "true".equals(offline));
            updateToggleRow(SettingsCatalog.ID_FLOATING, floating);
        } catch (Exception e) {
            MTCore.showToast_new("出现问题，隐藏底栏和离线模式已重置", false);
            spInfo.edit()
                    .putString(SettingsCatalog.KEY_HIND_ICO, "false")
                    .putString(SettingsCatalog.KEY_OFFLINE, "false")
                    .apply();
        }
    }

    /** 根据 id 找到 TOGGLE 行并设置 CheckBox 状态(不触发回调)。 */
    private void updateToggleRow(String id, boolean checked) {
        SettingRowView row = findToggleRowById(id);
        if (row != null) row.setChecked(checked);
    }

    private SettingRowView findToggleRowById(String id) {
        // navRows 只记 NAV,TOGGLE 行不在其中,需要遍历容器子 View
        for (int i = 0; i < listContainer.getChildCount(); i++) {
            View child = listContainer.getChildAt(i);
            SettingRowView row = findRowInGroup(child, id);
            if (row != null) return row;
        }
        return null;
    }

    /** 在分组容器(LinearLayout)内查找指定 id 的 SettingRowView。 */
    private SettingRowView findRowInGroup(View groupOrRow, String id) {
        if (groupOrRow instanceof SettingRowView) {
            // 直接是行(理论上分组都是 LinearLayout 包裹,此分支兜底)
            return (SettingRowView) groupOrRow;
        }
        if (groupOrRow instanceof android.view.ViewGroup) {
            android.view.ViewGroup vg = (android.view.ViewGroup) groupOrRow;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View child = vg.getChildAt(i);
                if (child instanceof SettingRowView) {
                    // 用 tag 存 id 来识别(在 renderSettings 里设置)
                    Object tag = child.getTag(R.id.sr_title);
                    if (id.equals(tag)) return (SettingRowView) child;
                }
            }
        }
        return null;
    }

    // ════════════ 刷新当前值 ════════════

    private void refreshAllNavValues() {
        for (NavRowBinding binding : navRows) {
            if (binding.item.valueProvider != null) {
                binding.view.setValueText(binding.item.valueProvider.currentValue(this));
            }
        }
    }

    // ════════════ NAV/ACTION 回调(Task 9/10/11 补实现) ════════════

    private void openTopTextDialog() {
        // Task 10 实现
    }

    private void confirmRestart() {
        // Task 11 实现
    }

    private void confirmUninstall() {
        // Task 11 实现
    }

    // ════════════ TOGGLE 回调(Task 12 实现) ════════════

    private void onFullWindowsToggled(boolean checked) { /* Task 12 */ }
    private void onHideBarToggled(boolean checked)     { /* Task 12 */ }
    private void onFloatingToggled(boolean checked)    { /* Task 12 */ }
    private void onOfflineToggled(boolean checked)     { /* Task 12 */ }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, 0);
    }
}
```

> 关键设计点:
> - **`setTag(R.id.sr_title, id)`**:需要在 `renderSettings` 里加一行给每个 row 设 tag(目前 findRowInGroup 假设有 tag,需要在 Step 2 补)。
> - `applyInitialToggleStates()` 保留了原代码的 try/catch 兜底逻辑(SP 异常时重置三个 key)。
> - `findToggleRowById` 通过遍历分组容器查找 TOGGLE 行(因为 navRows 只记了 NAV 行)。

- [ ] **Step 2: 在 renderSettings 里给每行设 tag(修复 findRowInGroup 依赖)**

在 `SettingActivity.java` 的 `renderSettings` 方法里,找到这一段:

```java
                SettingRowView row = new SettingRowView(this);
                row.bind(item);
                wireCallbacks(row, item);
                groupBox.addView(row);
```

在 `row.bind(item);` 之后插入一行:

```java
                SettingRowView row = new SettingRowView(this);
                row.bind(item);
                row.setTag(R.id.sr_title, item.id);  // 给 TOGGLE 行查找用
                wireCallbacks(row, item);
                groupBox.addView(row);
```

> 说明:`R.id.sr_title` 是 view_setting_row.xml 里已定义的 id,被当作 tag key 复用(避免在 ids.xml 新增 tag key)。这是常见技巧。

- [ ] **Step 3: 检查 DeskTopSettingActivity / TextSizeSetting 是否在同一包**

确认 import 路径正确(已确认):
- `com.etang.mt_launcher.launcher.settings.desktopsetting.DeskTopSettingActivity`
- `com.etang.mt_launcher.launcher.settings.textsizesetting.TextSizeSetting`

但在 `wireCallbacks` 里直接用短名 `DeskTopSettingActivity.class` 和 `TextSizeSetting.class` 没有显式 import。**需要补 import**。

在文件顶部 import 区追加:

```java
import com.etang.mt_launcher.launcher.settings.desktopsetting.DeskTopSettingActivity;
import com.etang.mt_launcher.launcher.settings.textsizesetting.TextSizeSetting;
```

- [ ] **Step 4: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java
git commit -m "refactor(settings): 重写 SettingActivity 渲染骨架(分组列表+数据驱动)"
```

> 此时项目应能编译,但 TOGGLE 行点击不会生效、NAV 行的 top_text/restart/uninstall 三个回调是空壳。后续 Task 9-12 补齐。

---

## Task 9: 编译验证(骨架阶段)

**Files:** 无修改,只验证

- [ ] **Step 1: Gradle 编译 Debug**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
./gradlew :app:assembleDebug
```

**Expected**:BUILD SUCCESSFUL。

**如果失败**,根据报错修复常见问题:
- `cannot find symbol: switchTo` → 检查 switchTo 方法是否在类内定义。
- `cannot find symbol: R.id.sr_title` → view_setting_row.xml 里要有 `@+id/sr_title`。
- `cannot find symbol: NavRowBinding` → 检查内部类定义位置。
- `ic_setting` 资源不存在 → Task 1 Step 3 确认 `R.drawable.ic_setting` 引用。

- [ ] **Step 2: 如果修复了,Commit**

```bash
git add -A
git commit -m "fix(settings): 修复骨架阶段编译问题"
```

如无修复则跳过。

---

## Task 10: 实现 openTopTextDialog(顶部文案)

**Files:**
- Modify: `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java`

复用原 SettingActivity 的 `show_name_dialog()` 逻辑(从 `dialog_name_show.xml` 弹 dialog,写 SQLite `name.username`,调 `MainActivity.rember_name`)。

- [ ] **Step 1: 在 SettingActivity 顶部 import 区追加**

```java
import android.app.AlertDialog;
import android.database.sqlite.SQLiteDatabase;
import android.view.LayoutInflater;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;

import com.etang.mt_launcher.tool.sql.MyDataBaseHelper;
```

- [ ] **Step 2: 在 SettingActivity 类里新增字段(放在 spInfo 字段下面)**

```java
    /** 顶部文案用的 SQLite 句柄(沿用原代码,懒初始化)。 */
    private MyDataBaseHelper dbHelper;
    private SQLiteDatabase db;
```

- [ ] **Step 3: 在 onCreate 的 renderSettings() 之前初始化 db**

找到:
```java
        spInfo = getSharedPreferences(SettingsCatalog.SP_INFO, MODE_PRIVATE);

        bindToolbar();
```

改为:
```java
        spInfo = getSharedPreferences(SettingsCatalog.SP_INFO, MODE_PRIVATE);
        dbHelper = new MyDataBaseHelper(getApplicationContext(), "info.db", null, 2);
        db = dbHelper.getWritableDatabase();

        bindToolbar();
```

- [ ] **Step 4: 实现 openTopTextDialog 方法(替换空壳)**

替换:
```java
    private void openTopTextDialog() {
        // Task 10 实现
    }
```

为:

```java
    private void openTopTextDialog() {
        final AlertDialog builder = new AlertDialog.Builder(SettingActivity.this).create();
        android.view.View view = LayoutInflater.from(SettingActivity.this)
                .inflate(R.layout.dialog_name_show, null, false);
        builder.setView(view);
        final EditText etName = (EditText) view.findViewById(R.id.et_title_name);
        final RadioButton ra0 = (RadioButton) view.findViewById(R.id.radio0);
        final RadioButton ra1 = (RadioButton) view.findViewById(R.id.radio1);
        final RadioButton ra2 = (RadioButton) view.findViewById(R.id.radio2);
        final RadioButton ra3 = (RadioButton) view.findViewById(R.id.radio3);
        final Button btnCon = (Button) view.findViewById(R.id.btn_dialog_rename_con);
        final Button btnCls = (Button) view.findViewById(R.id.btn_dialog_rename_cls);

        btnCls.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { builder.dismiss(); }
        });
        btnCon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean anyRadio = ra0.isChecked() || ra1.isChecked()
                        || ra2.isChecked() || ra3.isChecked();
                if (etName.getText().toString().isEmpty() && !anyRadio) {
                    db.execSQL("update name set username = ?", new String[]{""});
                } else if (anyRadio) {
                    String picked = ra0.isChecked() ? ra0.getText().toString()
                            : ra1.isChecked() ? ra1.getText().toString()
                            : ra2.isChecked() ? ra2.getText().toString()
                            : ra3.getText().toString();
                    db.execSQL("update name set username = ?",
                            new String[]{picked + getString(R.string.name_ebook)});
                } else {
                    db.execSQL("update name set username = ?",
                            new String[]{etName.getText().toString()});
                }
                builder.dismiss();
                MainActivity.rember_name(SettingActivity.this);
            }
        });
        builder.show();
    }
```

> 说明:沿用原逻辑(单选按钮 + 文本输入二选一,加 `name_ebook` 后缀),只去掉了原代码的中文硬编码"电纸书"后缀,改用 `R.string.name_ebook` 资源。

- [ ] **Step 5: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java
git commit -m "feat(settings): 接入顶部文案 dialog(SQLite name 表)"
```

---

## Task 11: 实现破坏性操作确认框(重启 / 卸载)

**Files:**
- Modify: `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java`

- [ ] **Step 1: 在顶部 import 区追加**

```java
import android.os.Build;
import com.etang.mt_launcher.tool.mtcore.dialog.UnInstallDialog;
```

- [ ] **Step 2: 实现 confirmRestart / confirmUninstall(替换空壳)**

替换:
```java
    private void confirmRestart() {
        // Task 11 实现
    }

    private void confirmUninstall() {
        // Task 11 实现
    }
```

为:

```java
    private void confirmRestart() {
        new AlertDialog.Builder(SettingActivity.this)
                .setTitle(R.string.setting_confirm_restart_title)
                .setMessage(R.string.setting_confirm_restart_msg)
                .setPositiveButton(R.string.dialog_con, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        // 沿用原"安全重启"逻辑:重建 MainActivity 而非暴力 kill VM
                        Intent restartIntent = new Intent(SettingActivity.this, MainActivity.class);
                        restartIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(restartIntent);
                        finishAffinity();
                        android.os.Process.killProcess(android.os.Process.myPid());
                    }
                })
                .setNegativeButton(R.string.dialog_cls, null)
                .show();
    }

    private void confirmUninstall() {
        new AlertDialog.Builder(SettingActivity.this)
                .setTitle(R.string.setting_confirm_uninstall_title)
                .setMessage(R.string.setting_confirm_uninstall_msg)
                .setPositiveButton(R.string.dialog_con, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        UnInstallDialog.UninstallApk(SettingActivity.this, SettingActivity.this, getPackageName());
                    }
                })
                .setNegativeButton(R.string.dialog_cls, null)
                .show();
    }
```

> 说明:
> - `confirmRestart` 完全沿用原 SettingActivity 的重启逻辑(Intent 重建 + finishAffinity + killProcess),只是加了一层确认框。
> - `confirmUninstall` 复用 `UnInstallDialog.UninstallApk`,原逻辑不变。

- [ ] **Step 3: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java
git commit -m "feat(settings): 重启/卸载增加二次确认框"
```

---

## Task 12: 实现 4 个 TOGGLE 回调

**Files:**
- Modify: `app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java`

- [ ] **Step 1: 在顶部 import 区追加**

```java
import com.etang.mt_launcher.tool.floating.FloatingButtonService;
```

- [ ] **Step 2: 实现 4 个 onXxxToggled 方法(替换空壳)**

替换:
```java
    private void onFullWindowsToggled(boolean checked) { /* Task 12 */ }
    private void onHideBarToggled(boolean checked)     { /* Task 12 */ }
    private void onFloatingToggled(boolean checked)    { /* Task 12 */ }
    private void onOfflineToggled(boolean checked)     { /* Task 12 */ }
```

为:

```java
    /**
     * 通用 String 类型开关写入(setting_ico_hind / offline / setting_full_windows
     * 都是 String "true"/"false")。
     * 注意:floating_button 是 Boolean,走单独方法。
     */
    private void applyStringToggle(String key, boolean checked, Runnable applyEffect) {
        spInfo.edit().putString(key, checked ? "true" : "false").apply();
        applyEffect.run();
        MTCore.showToast(SettingActivity.this,
                R.string.setting_toast_need_reboot, true);
    }

    private void onFullWindowsToggled(boolean checked) {
        applyStringToggle(SettingsCatalog.KEY_FULL_WINDOWS, checked, new Runnable() {
            @Override public void run() {
                MainActivity.check_view_hind(SettingActivity.this, spInfo);
            }
        });
    }

    private void onHideBarToggled(boolean checked) {
        applyStringToggle(SettingsCatalog.KEY_HIND_ICO, checked, new Runnable() {
            @Override public void run() {
                MainActivity.check_view_hind(SettingActivity.this, spInfo);
            }
        });
    }

    private void onOfflineToggled(boolean checked) {
        applyStringToggle(SettingsCatalog.KEY_OFFLINE, checked, new Runnable() {
            @Override public void run() {
                MainActivity.check_offline_mode(SettingActivity.this, spInfo);
            }
        });
    }

    /**
     * 悬浮按钮:floating_button 是 Boolean 类型(与其他开关不同),
     * 且需要悬浮窗权限(SDK>=M 检查 canDrawOverlays)。
     */
    private void onFloatingToggled(boolean checked) {
        if (checked) {
            // 检查悬浮窗权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    && !android.provider.Settings.canDrawOverlays(SettingActivity.this)) {
                MTCore.showToast(SettingActivity.this,
                        R.string.setting_toast_floating_no_perm, true);
                // 还原 CheckBox 状态
                updateToggleRow(SettingsCatalog.ID_FLOATING, false);
                Intent intent = new Intent(
                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:" + getPackageName()));
                startActivity(intent);
                return;
            }
            startService(new Intent(SettingActivity.this, FloatingButtonService.class));
            spInfo.edit().putBoolean(SettingsCatalog.KEY_FLOATING, true).apply();
            MTCore.showToast(SettingActivity.this,
                    R.string.setting_toast_floating_on, true);
        } else {
            stopService(new Intent(SettingActivity.this, FloatingButtonService.class));
            spInfo.edit().putBoolean(SettingsCatalog.KEY_FLOATING, false).apply();
            MTCore.showToast(SettingActivity.this,
                    R.string.setting_toast_floating_off, true);
        }
    }
```

> 关键兼容点:
> - `applyStringToggle` 统一处理 3 个 String 类型开关,消除原代码的复制粘贴。
> - `onFloatingToggled` 单独处理 Boolean 类型的 `floating_button`,并保留悬浮窗权限检查逻辑。
> - 所有 `MainActivity.check_xxx` 调用签名严格按 `(Context, SharedPreferences)`。
> - 权限失败时调 `updateToggleRow` 还原 CheckBox 视觉状态(因为 onCheckedChangeListener 已触发,CheckBox 已翻转)。

- [ ] **Step 3: Commit**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
git add app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingActivity.java
git commit -m "feat(settings): 接入 4 个 TOGGLE 开关回写 SP 并触发 MainActivity 应用"
```

---

## Task 13: 全量编译 + 清理

**Files:** 无修改

- [ ] **Step 1: 全量 Debug 编译**

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
./gradlew :app:assembleDebug
```

**Expected**:BUILD SUCCESSFUL。

- [ ] **Step 2: Lint 检查(可选,看是否有重大警告)**

```bash
./gradlew :app:lintDebug
```

关注新增文件是否有 lint 错误(可忽略 warning)。

- [ ] **Step 3: 如有编译/lint 问题,修复并 Commit**

```bash
git add -A
git commit -m "fix(settings): 编译/lint 修复"
```

---

## Task 14: 手动验证清单(无测试框架)

项目无 JUnit/Espresso 用例(原 build.gradle 已注释掉 testInstrumentationRunner)。按以下清单手动验证。

**前置条件**:有一台能跑 minSdk 15+ 的设备或模拟器,已安装 Debug 包。

```bash
cd "F:/A_Projects_pack_Classified/04_实用工具集/Eink_Hom_DB/mt-launcher-rebirth"
./gradlew :app:installDebug
```

- [ ] **Step 1: 验证入口(4 个入口都能进入新设置页)**

打开 App,在桌面分别用以下方式进入设置页:
1. 长按桌面中央"小时"文本 → 应进入设置页。
2. 在桌面右滑手势 → 应进入设置页。
3. 点击底栏"设置"图标 → 应进入设置页。
4. 在桌面 GridView 里点击"设置"图标(伪包名 `<pkg>.launchersetting`) → 应进入设置页。

**Expected**:四种方式都进入设置页,标题"桌面设置",右上角"语言|权限|说明书"按钮可见。

- [ ] **Step 2: 验证分组渲染**

确认 5 个分组都显示:**桌面 / 显示 / 应用 / 系统 / 关于**。每组圆角背景,行间有分隔线,底部"部分功能设置后需要重启桌面"提示。

- [ ] **Step 3: 验证当前值摘要(NAV 行右侧)**

- "顶部文案"右侧应显示 SQLite `name.username`(首次启动可能显示"未设置")。
- "桌面列表"右侧应显示 `info_app_list_state.appname_state` 对应中文(默认"显示")。
- "桌面壁纸"右侧应显示 `info.images_info` 对应中文(默认"应用列表")。
- "文本大小"右侧应显示形如 `70/50/17`。
- "天气"右侧:若 `isHind_weather=false` 显示城市名,否则"已隐藏"。

- [ ] **Step 4: 验证子页跳转**

依次点击以下行,确认能跳到对应子页,返回后设置页摘要自动更新:
- 顶部文案 → 弹 dialog → 输入"测试昵称" → 确定 → 摘要变"测试昵称电纸书"。
- 桌面列表 → 进入 DeskTopSettingActivity → 改成"限制一行" → 返回 → 摘要变"限制一行"。
- 桌面壁纸 → 进入 ChoseImagesActivity → 选"萝莉" → 返回 → 摘要变"萝莉"。
- 文本大小 → 进入 TextSizeSetting → 调整 → 返回 → 摘要数字变化。
- 隐藏应用管理 / 应用启动记录 / 天气 / 锁屏页 / 刷新屏幕 / 关于 → 各自进入对应 Activity。

- [ ] **Step 5: 验证 4 个开关**

逐个翻转开关,验证:
- **全屏显示桌面**:翻转后 `info.setting_full_windows` 写入 "true"/"false"(可用 `adb shell run-as com.etang.mt_launcher cat /data/data/com.etang.mt_launcher/shared_prefs/info.xml` 查看)。
- **隐藏底栏**:翻转后 `setting_ico_hind` 同步,触发 `MainActivity.check_view_hind`。
- **离线模式**:翻转后 `offline` 同步,触发 `MainActivity.check_offline_mode`。
- **悬浮按钮**:
  - 首次开启无权限 → 提示"请授予悬浮窗权限",CheckBox 自动还原,跳权限页。
  - 授予权限后再次开启 → "悬浮按钮已开启",`floating_button` (Boolean) 写入 true,服务启动。
  - 关闭 → "悬浮按钮已关闭",服务停止。

- [ ] **Step 6: 验证破坏性操作**

- 点击"重启桌面" → 弹确认框 → 取消 → 不重启。
- 再次点击 → 确认 → App 重启回到桌面。
- 点击"卸载梅糖桌面" → 弹 `UnInstallDialog` 流程(原逻辑不变)。

- [ ] **Step 7: 验证老用户兼容**

模拟老用户:在旧版代码上把"隐藏底栏"和"全屏"打开(SP 写入 "true"),然后安装新版本,进入设置页 → 对应 CheckBox 应为**选中态**(验证 SP 读取向后兼容)。

可用 adb 写入模拟:
```bash
adb shell "run-as com.etang.mt_launcher sh -c 'echo \"<?xml version=\\\"1.0\\\" encoding=\\\"utf-8\\\" standalone=\\\"yes\\\" ?>\n<map>\n<string name=\\\"setting_ico_hind\\\">true</string>\n<string name=\\\"setting_full_windows\\\">true</string>\n</map>\" > /data/data/com.etang.mt_launcher/shared_prefs/info.xml'"
```

然后重新打开 App,进入设置页验证 CheckBox。

- [ ] **Step 8: 验证隐藏功能不可见**

确认设置页 UI 上**看不到**:
- "老年模式"(`cb_setting_oldmanmode` 原本 gone)
- "信息反馈"(`lv_inforeback_activity` 原本 gone)

但代码中 `oldman` SP key、`InfoRebackActivity` 仍可访问(从其他入口调用不报错)。

- [ ] **Step 9: 验证旋转/全屏沉浸**

横竖屏切换、状态栏隐藏行为与旧版一致(沿用 `FLAG_FULLSCREEN + FEATURE_NO_TITLE`)。

- [ ] **Step 10: 全部通过后,Commit 验证记录**

```bash
# 如果验证过程有小修小补,统一提交
git add -A
git commit -m "test(settings): 手动验证通过(入口/导航/开关/确认框/兼容性)"
```

如无修改则跳过。

---

## Task 15(可选): 补充专属图标

**Files:**
- Create: `app/src/main/res/drawable/ic_setting_locker.png` 等

- [ ] **Step 1: 为以下项补 PNG 图标(32x32dp 或 64x64px @hdpi)**

- 锁屏页 → `ic_setting_locker.png`
- 刷新屏幕 → `ic_setting_refresh.png`
- 应用启动记录 → `ic_setting_applogs.png`
- 全屏显示桌面 → `ic_setting_fullscreen.png`
- 隐藏底栏 → `ic_setting_hidebar.png`
- 悬浮按钮 → `ic_setting_floating.png`
- 离线模式 → `ic_setting_offline.png`

图标风格沿用现有 `ic_setting_*.png`(黑白线条,墨水屏友好)。

- [ ] **Step 2: 在 SettingsCatalog 把 IC_PLACEHOLDER 换成对应资源**

修改 `SettingsCatalog.java`,把 `IC_PLACEHOLDER` 引用替换为新图标资源,例如:

```java
// 把这行
SettingItem.nav(ID_LOCKER, IC_PLACEHOLDER, R.string.setting_locker),
// 改成
SettingItem.nav(ID_LOCKER, R.drawable.ic_setting_locker, R.string.setting_locker),
```

逐项替换锁屏/刷新屏/启动记录/全屏/隐藏底栏/悬浮/离线 7 个项。

- [ ] **Step 3: 重新编译并 Commit**

```bash
./gradlew :app:assembleDebug
git add app/src/main/res/drawable/ic_setting_*.png \
        app/src/main/java/com/etang/mt_launcher/launcher/settings/SettingsCatalog.java
git commit -m "style(settings): 补充 7 个设置项专属图标"
```

---

## 自检(Cross-Check Spec)

| Spec 章节 | 对应 Task | 状态 |
|---|---|---|
| §2 视觉设计(分组列表) | Task 4 + 7 + 8 | ✅ |
| §3.1 目录结构 | Task 1-8 全部 | ✅ |
| §3.2 数据模型 | Task 5 | ✅ |
| §3.3 设置项目录 | Task 6 | ✅ |
| §3.4 SettingRowView | Task 4 | ✅ |
| §3.5 Activity 重写 | Task 8 + 10 + 11 + 12 | ✅ |
| §3.6 数据流 | Task 8 (onResume) + 12 (toggle) | ✅ |
| §4.1 SP 类型严格保持 | Task 6 常量 + Task 12 applyStringToggle/onFloatingToggled | ✅ |
| §4.2 入口契约不变 | Task 8(类名/包路径不变) | ✅ |
| §4.3 顶部文案 SQLite | Task 10 | ✅ |
| §4.4 隐藏功能(老年模式/信息反馈) | Task 6(未列入 catalog) | ✅ |
| §5 资源(strings/drawable/布局) | Task 1 + 3 + 7 | ✅ |
| §6 当前值摘要规则 | Task 6 valueProvider 实现 | ✅ |
| §7 错误处理 | Task 6 try/catch + Task 8 applyInitialToggleStates | ✅ |
| §8 手动验证清单 | Task 14 | ✅ |

无遗漏,无占位符,类型与签名一致。

---

## 执行说明

完成后,所有 commit 都在 `mt-launcher-rebirth` 仓库。建议每个 Task 完成后立即 commit(计划已为每个 Task 给出 commit 命令),便于出问题时回滚。

**重点风险**(实现时优先关注):
1. Task 8 的 `findRowInGroup` 用 tag 查找 TOGGLE 行 — 必须确保 `setTag(R.id.sr_title, id)` 在 renderSettings 里执行(Task 8 Step 2)。
2. Task 12 的 `floating_button` 类型与权限检查 — Boolean 类型 + SDK>=M 权限逻辑,务必跑 Task 14 Step 5 验证。
3. Task 14 Step 7 老用户兼容验证 — 守住 SP 向后兼容的最后关卡。
