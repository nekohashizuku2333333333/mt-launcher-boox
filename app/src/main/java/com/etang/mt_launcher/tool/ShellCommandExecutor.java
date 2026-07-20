package com.etang.mt_launcher.tool;

import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * @ClassName: ShellCommandExecutor
 * @Description: Root 降级方案，通过 shell 命令模拟按键事件
 *               需要设备已 root 或通过 ADB 授予 WRITE_SECURE_SETTINGS 权限
 */
public class ShellCommandExecutor {
    private static final String TAG = "ShellExecutor";

    /**
     * 检查设备是否已 root
     */
    public static boolean isDeviceRooted() {
        try {
            Process process = Runtime.getRuntime().exec("which su");
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line = reader.readLine();
            process.waitFor();
            return line != null && !line.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 执行 shell 命令（需要 root）
     * @param command 要执行的命令
     * @return true 表示执行成功
     */
    private static boolean execute(String command) {
        try {
            Process process = Runtime.getRuntime().exec(new String[]{"su", "-c", command});
            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            Log.e(TAG, "execute failed: " + command, e);
            return false;
        }
    }

    /**
     * 模拟返回键（keyevent 4）
     */
    public static boolean executeBack() {
        return execute("input keyevent 4");
    }

    /**
     * 模拟 Home 键（keyevent 3）
     */
    public static boolean executeHome() {
        return execute("input keyevent 3");
    }

    /**
     * 模拟返回键（非 root 尝试，依赖 WRITE_SECURE_SETTINGS 权限）
     */
    public static boolean executeBackNoRoot() {
        try {
            Process process = Runtime.getRuntime().exec("input keyevent 4");
            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            Log.e(TAG, "executeBackNoRoot failed", e);
            return false;
        }
    }
}
