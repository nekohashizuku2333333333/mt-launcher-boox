package com.etang.mt_launcher.tool.mtcore.permission;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.etang.mt_launcher.tool.mtcore.MTCore;

public class SavePermission_New {
    /**
     * 适配说明：
     * - Android 4.0-5.1（API 14-22）：无需动态权限，Manifest声明即可。
     * - Android 6.0-12（API 23-32）：需动态申请存储权限。
     * - Android 13+（API 33+）：需动态申请通知权限，存储权限仅maxSdkVersion=32。
     * - 代码已自动判断API版本，开发者无需关心设备具体系统。
     * - 如需适配更多权限，参考本方法扩展。
     */
    private static final String TAG = "SavePermission";
    private static final int REQUEST_CODE_STORAGE = 102;

    /**
     * 统一动态权限申请，全版本兼容（Android 4.0 ~ 14+），自动判断API。
     *
     * - Android 4.0-5.1（API 14-22）：权限安装时自动授予，无法动态申请。
     *   使用 ContextCompat.checkSelfPermission() 验证；若某些定制墨水屏ROM未授权，
     *   引导用户前往应用设置手动开启。
     * - Android 6.0-12（API 23-32）：动态申请存储权限（READ/WRITE_EXTERNAL_STORAGE）。
     * - Android 13+（API 33+）：动态申请通知权限（POST_NOTIFICATIONS），存储权限不再需要。
     */
    public static void check(Activity activity) {
        // ---- Android 4.0-5.1（API 14-22）：安装时授权，用 ContextCompat 验证 ----
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            boolean storageGranted =
                    ContextCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE)
                            == PackageManager.PERMISSION_GRANTED
                    && ContextCompat.checkSelfPermission(activity, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            == PackageManager.PERMISSION_GRANTED;
            if (!storageGranted) {
                // 在 Android 4.x/5.x，无法通过代码申请权限，只能引导用户去应用信息手动授权
                new AlertDialog.Builder(activity)
                        .setTitle("存储权限缺失")
                        .setMessage("当前设备系统版本较低，请前往\"设置 → 应用 → 梅糖桌面 → 权限\"手动开启存储权限，否则部分功能无法使用。")
                        .setPositiveButton("去设置", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                try {
                                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                                    intent.setData(Uri.fromParts("package", activity.getPackageName(), null));
                                    activity.startActivity(intent);
                                } catch (Exception e) {
                                    MTCore.showToast(activity, "请手动前往系统设置开启权限", true);
                                }
                            }
                        })
                        .setNegativeButton("忽略", null)
                        .show();
            }
            return;
        }

        // ---- Android 6.0+（API 23+）：动态权限申请 ----
        boolean needStorage = false;
        boolean needNotification = false;

        // Android 6.0-12（API 23-32）需要存储权限
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S) {
            String[] storagePermissions = {
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE
            };
            for (String permission : storagePermissions) {
                if (ContextCompat.checkSelfPermission(activity, permission) != PackageManager.PERMISSION_GRANTED) {
                    needStorage = true;
                    break;
                }
            }
        }

        // Android 13+（API 33+）需要通知权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                needNotification = true;
            }
        }

        if (needStorage || needNotification) {
            StringBuilder msg = new StringBuilder("梅糖桌面需要");
            if (needStorage) msg.append("存储");
            if (needStorage && needNotification) msg.append("和");
            if (needNotification) msg.append("通知");
            msg.append("权限才能正常工作");

            final boolean finalNeedStorage = needStorage;
            final boolean finalNeedNotification = needNotification;
            new AlertDialog.Builder(activity)
                    .setTitle("权限申请")
                    .setMessage(msg.toString())
                    .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int i) {
                            java.util.List<String> req = new java.util.ArrayList<>();
                            if (finalNeedStorage) {
                                req.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
                                req.add(Manifest.permission.READ_EXTERNAL_STORAGE);
                            }
                            if (finalNeedNotification) {
                                req.add(Manifest.permission.POST_NOTIFICATIONS);
                            }
                            activity.requestPermissions(req.toArray(new String[0]), REQUEST_CODE_STORAGE);
                        }
                    })
                    .setNegativeButton("拒绝", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int i) {
                            MTCore.showToast(activity, "权限被拒绝，部分功能可能无法使用", true);
                        }
                    })
                    .show();
        }
    }
}
