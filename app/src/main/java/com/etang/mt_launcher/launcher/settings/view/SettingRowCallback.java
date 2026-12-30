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
