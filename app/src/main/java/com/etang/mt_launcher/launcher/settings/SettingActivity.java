package com.etang.mt_launcher.launcher.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.launcher.MainActivity;
import com.etang.mt_launcher.launcher.settings.desktopsetting.DeskTopSettingActivity;
import com.etang.mt_launcher.launcher.settings.textsizesetting.TextSizeSetting;
import com.etang.mt_launcher.launcher.settings.view.SettingRowCallback;
import com.etang.mt_launcher.launcher.settings.view.SettingRowView;
import com.etang.mt_launcher.tool.mtcore.MTCore;
import com.etang.mt_launcher.tool.eink.ScreenRefreshHelper;
import com.etang.mt_launcher.tool.mtcore.dialog.UnInstallDialog;
import com.etang.mt_launcher.tool.floating.FloatingButtonService;
import com.etang.mt_launcher.tool.sql.MyDataBaseHelper;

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
    /** 顶部文案用的 SQLite 句柄(沿用原代码,懒初始化)。 */
    private MyDataBaseHelper dbHelper;
    private SQLiteDatabase db;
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
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_setting_new);

        spInfo = getSharedPreferences(SettingsCatalog.SP_INFO, MODE_PRIVATE);
        dbHelper = new MyDataBaseHelper(getApplicationContext(), "info.db", null, 2);
        db = dbHelper.getWritableDatabase();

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

        // 右上角"语言|权限|说明书"(沿用原硬编码)
        TextView btn = findViewById(R.id.tv_title_button);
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
                row.setTag(R.id.sr_title, item.id);  // 给 TOGGLE 行查找用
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

    // ════════════ 回调接线 ════════════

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
                row.setOnRowClickListener(new SettingRowCallback.OnRowClick() {
                    @Override
                    public void onClick() {
                        refreshScreen();
                    }
                });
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
        // 遍历 listContainer 的子 View,在每个分组 LinearLayout 内找 tag 匹配的 SettingRowView
        for (int i = 0; i < listContainer.getChildCount(); i++) {
            View child = listContainer.getChildAt(i);
            if (child instanceof android.view.ViewGroup) {
                android.view.ViewGroup vg = (android.view.ViewGroup) child;
                for (int j = 0; j < vg.getChildCount(); j++) {
                    View grandchild = vg.getChildAt(j);
                    if (grandchild instanceof SettingRowView) {
                        Object tag = grandchild.getTag(R.id.sr_title);
                        if (id.equals(tag)) return (SettingRowView) grandchild;
                    }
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

    // ════════════ NAV/ACTION 回调(Task 10/11 实现) ════════════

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

    /**
     * 设置页"刷新屏幕"动作行:Onyx Boox 设备直接发送系统整屏刷新广播,
     * 其余设备保持原有行为(进入黑白屏闪烁局刷页)。
     */
    private void refreshScreen() {
        if (!ScreenRefreshHelper.sendBooxRefresh(SettingActivity.this)) {
            startActivity(new Intent(SettingActivity.this,
                    com.etang.mt_launcher.launcher.settings.uirefresh.UireFreshActivity.class));
            overridePendingTransition(0, 0);
        }
    }

    @android.annotation.TargetApi(android.os.Build.VERSION_CODES.JELLY_BEAN)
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
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
                            finishAffinity();
                        } else {
                            finish();
                        }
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

    // ════════════ TOGGLE 回调(Task 12 实现) ════════════

    /**
     * 通用 String 类型开关写入(setting_ico_hind / offline / setting_full_windows
     * 都是 String "true"/"false")。
     * 注意:floating_button 是 Boolean,走单独方法 onFloatingToggled。
     */
    private void applyStringToggle(String key, boolean checked, Runnable applyEffect) {
        spInfo.edit().putString(key, checked ? "true" : "false").apply();
        applyEffect.run();
        MTCore.showToast(SettingActivity.this,
                getString(R.string.setting_toast_need_reboot), true);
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
                        getString(R.string.setting_toast_floating_no_perm), true);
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
                    getString(R.string.setting_toast_floating_on), true);
        } else {
            stopService(new Intent(SettingActivity.this, FloatingButtonService.class));
            spInfo.edit().putBoolean(SettingsCatalog.KEY_FLOATING, false).apply();
            MTCore.showToast(SettingActivity.this,
                    getString(R.string.setting_toast_floating_off), true);
        }
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, 0);
    }
}
