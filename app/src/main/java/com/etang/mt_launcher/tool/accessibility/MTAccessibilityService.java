package com.etang.mt_launcher.tool.accessibility;

import android.accessibilityservice.AccessibilityService;
import android.os.Build;
import android.view.accessibility.AccessibilityEvent;

/**
 * @ClassName: MTAccessibilityService
 * @Description: 无障碍服务，用于模拟系统返回键和Home键
 *               需要用户在 系统设置→无障碍 中手动开启
 */
public class MTAccessibilityService extends AccessibilityService {

    private static MTAccessibilityService instance;

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // 不需要处理任何无障碍事件，仅用于获取全局操作权限
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        instance = null;
    }

    /**
     * 模拟系统返回键
     * @return true 表示执行成功
     */
    public static boolean performBack() {
        if (instance != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            return instance.performGlobalAction(GLOBAL_ACTION_BACK);
        }
        return false;
    }

    /**
     * 模拟回到桌面（Home键）
     * @return true 表示执行成功
     */
    public static boolean performHome() {
        if (instance != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            return instance.performGlobalAction(GLOBAL_ACTION_HOME);
        }
        return false;
    }

    /**
     * 检查无障碍服务是否已连接
     */
    public static boolean isConnected() {
        return instance != null;
    }
}
