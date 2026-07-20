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
