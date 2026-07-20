package com.etang.mt_launcher.tool.mtcore.dialog;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.launcher.MainActivity;
import com.etang.mt_launcher.tool.beans.Bean_AppInfo;
import com.etang.mt_launcher.tool.getapps.AppSearchAdapter;
import com.etang.mt_launcher.tool.mtcore.MTCore;

import java.util.List;

/**
 * @ClassName: AppSearchDialog
 * @Description: 应用搜索弹窗，实时过滤应用列表并启动选中应用
 */
public class AppSearchDialog {

    private static AlertDialog dialog;

    /**
     * 显示应用搜索弹窗
     * @param activity 当前Activity
     * @param appList  应用列表（来自 MainActivity.beanAppInfos）
     */
    public static void showDialog(final Activity activity, List<Bean_AppInfo> appList) {
        if (activity == null || appList == null || appList.isEmpty()) {
            MTCore.showToast(activity, "暂无应用可搜索", true);
            return;
        }

        // 防止重复弹出
        if (dialog != null && dialog.isShowing()) {
            return;
        }

        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_app_search, null);
        final EditText etSearch = view.findViewById(R.id.et_search_input);
        final ListView lvResult = view.findViewById(R.id.lv_search_result);
        final TextView tvNoResult = view.findViewById(R.id.tv_no_result);

        final AppSearchAdapter adapter = new AppSearchAdapter(activity, appList,
                new AppSearchAdapter.OnAppClickListener() {
                    @Override
                    public void onAppClick(Bean_AppInfo app) {
                        launchApp(activity, app);
                        dismissDialog();
                    }
                });

        lvResult.setAdapter(adapter);

        // 实时搜索
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                adapter.filter(s.toString());
                if (adapter.hasResult()) {
                    tvNoResult.setVisibility(View.GONE);
                    lvResult.setVisibility(View.VISIBLE);
                } else {
                    tvNoResult.setVisibility(View.VISIBLE);
                    lvResult.setVisibility(View.GONE);
                }
            }
        });

        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setView(view);
        builder.setCancelable(true);
        builder.setNegativeButton(activity.getString(R.string.dialog_cls), null);
        dialog = builder.create();
        dialog.setOnDismissListener(d -> dialog = null);
        dialog.show();

        // E-Ink 友好：不暗化背景
        Window window = dialog.getWindow();
        if (window != null) {
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.dimAmount = 0f;
            window.setAttributes(lp);
            window.setLayout(
                    (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.85),
                    (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.6));
        }
    }

    /**
     * 启动应用，复用 MainActivity 的启动逻辑
     */
    private static void launchApp(Activity activity, Bean_AppInfo app) {
        try {
            String packageName = app.getPackageName();
            Intent intent = activity.getPackageManager().getLaunchIntentForPackage(packageName);
            if (intent != null) {
                intent.putExtra("type", "110");
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(intent);
                activity.overridePendingTransition(0, 0);
            } else {
                // 可能是内置伪应用（天气/设置等），交给 MainActivity 的 onItemClick 处理
                MTCore.showToast(activity, "无法启动：" + app.getName(), true);
            }
        } catch (Exception e) {
            MTCore.ErrorDialog(activity, e.toString(), "AppSearchDialog");
        }
    }

    /**
     * 关闭弹窗
     */
    public static void dismissDialog() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
            dialog = null;
        }
    }
}
