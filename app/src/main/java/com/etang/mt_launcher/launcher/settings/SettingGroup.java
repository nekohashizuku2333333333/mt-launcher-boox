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
