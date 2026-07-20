package com.etang.mt_launcher.launcher.settings;

import android.content.Context;

/**
 * 提供导航行右侧"当前值摘要"文本。
 * 实现类读取 SP/SQLite,返回短中文摘要;返回空串则隐藏摘要。
 */
public interface SettingValueProvider {
    String currentValue(Context ctx);
}
