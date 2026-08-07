
package com.etang.mt_launcher.tool.server;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.etang.mt_launcher.launcher.MainActivity;
import com.etang.mt_launcher.tool.mtcore.MTCore;
import com.etang.mt_launcher.tool.mtcore.toast.DiyToast;

public class AppInstallServer extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            if (intent.getAction().equals(Intent.ACTION_PACKAGE_ADDED)) {
                String packageName = intent.getData().getSchemeSpecificPart();
                MTCore.showToast(context, "安装了" + packageName, true);
                refreshAppList(context);
            } else if (intent.getAction().equals(Intent.ACTION_PACKAGE_REMOVED)) {
                String packageName = intent.getData().getSchemeSpecificPart();
                boolean isReplace = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false);
                MTCore.showToast(context, "卸载了" + packageName, true);
                if (!isReplace) {
                    refreshAppList(context);
                }
            } else if (intent.getAction().equals(Intent.ACTION_PACKAGE_REPLACED)) {
                String packageName = intent.getData().getSchemeSpecificPart();
                MTCore.showToast(context, "更新了" + packageName, true);
                refreshAppList(context);
            }
        } catch (Exception e) {
            // H7: 广播收到的 context 通常是 Application context，没有 window token，
            // 在此弹 AlertDialog 会崩溃。改用 Toast + 日志记录。
            Log.e("AppInstallServer", "应用安装卸载监听服务出现错误", e);
            MTCore.showToast(context, "应用监听服务出现错误", true);
        }
    }

    /**
     * 刷新应用列表。
     * initAppList 内部会做全量应用扫描（含图标位图解码，耗时）+ 操作 UI（setAdapter）。
     * 为避免在 onReceive 的主线程紧急时段长时间阻塞，post 到主线程 Looper 稍后执行。
     * （彻底的后台化需要拆分 initAppList 的 UI 耦合，留作后续重构。）
     */
    private void refreshAppList(final Context context) {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                MainActivity.initAppList(context);
            }
        });
    }

    public IntentFilter getIntentFilter() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        intentFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        intentFilter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        intentFilter.addDataScheme("package");
        return intentFilter;
    }

    public void register(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(this, getIntentFilter(), Context.RECEIVER_NOT_EXPORTED);
        } else {
            context.registerReceiver(this, getIntentFilter());
        }
    }

    public void unregister(Context context) {
        context.unregisterReceiver(this);
    }
}

