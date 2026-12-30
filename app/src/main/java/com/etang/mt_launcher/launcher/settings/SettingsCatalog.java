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
