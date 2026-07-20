package com.etang.mt_launcher.tool.mtcore.permission;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.os.Build;

import com.etang.mt_launcher.tool.mtcore.MTCore;

/**
 * @Package: com.etang.nt_launcher.tool.permission
 * @ClassName: SavePermission
 * @Description: 用于检查、申请应用存储权限的方法（统一版本，合并SavePermission_New）
 * @CreateDate: 2021/3/19 8:26
 * @UpdateDate: 2021/3/19 8:26
 */
public class SavePermission {
    //当前页面TAG
    private static String TAG = "SavePermission";
    private static final int REQUEST_CODE_STORAGE = 102;

    /**
     * 检查是否拥有存储权限（兼容旧版调用，无对话框）
     */
    public static void check(Activity activity) {
        checkWithDialog(activity, false);
    }

    /**
     * 检查权限（带对话框提示，推荐使用）
     */
    public static void checkWithDialog(Activity activity) {
        checkWithDialog(activity, true);
    }

    /**
     * 检查存储权限
     * @param activity 当前Activity
     * @param showDialog 是否显示对话框提示
     */
    private static void checkWithDialog(Activity activity, boolean showDialog) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            boolean isGranted = true;
            String[] permissions = {Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE};

            for (String permission : permissions) {
                if (activity.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                    isGranted = false;
                    break;
                }
            }

            if (!isGranted) {
                if (showDialog) {
                    AlertDialog.Builder permission_dialog = new AlertDialog.Builder(activity);
                    permission_dialog.setTitle("请给予存储权限")
                            .setMessage("梅糖桌面需要存储权限才能正常工作")
                            .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialogInterface, int i) {
                                    MTCore.showToast(activity, "请给予存储权限", true);
                                    activity.requestPermissions(permissions, REQUEST_CODE_STORAGE);
                                }
                            }).setNegativeButton("拒绝", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialogInterface, int i) {
                                    MTCore.showToast(activity, "请给予存储权限", true);
                                }
                            }).create();
                    permission_dialog.show();
                } else {
                    MTCore.showToast(activity, "请给予存储权限", true);
                    activity.requestPermissions(permissions, REQUEST_CODE_STORAGE);
                }
            }
        }
    }
}
