package com.etang.mt_launcher.tool.eink;

import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.etang.mt_launcher.R;

/**
 * 墨水屏整屏刷新工具。
 *
 * 项目里既有的整屏刷新方式(见 MainActivity/HindAppSetting)是按 Build.BRAND
 * 区分的:Allwinner 设备发 "android.eink.force.refresh" 广播,其它设备退回
 * UireFreshActivity 黑白屏闪烁。本类补充 Onyx(文石/Boox)设备的系统刷新广播:
 *
 *   onyx.android.intent.action.REFRESH_SCREEN
 *
 * 该广播由 Boox 系统接收(可用 adb shell am broadcast -a
 * onyx.android.intent.action.REFRESH_SCREEN 验证),应用侧只需普通
 * Context.sendBroadcast,无需 su、无需 adb、无私有 ioctl 或反射。
 *
 * 非 Boox 设备一律返回 false,调用方继续走原有刷新路径,行为不变。
 */
public final class ScreenRefreshHelper {

    private static final String TAG = "ScreenRefreshHelper";

    /** Onyx Boox 系统整屏刷新广播 action。 */
    public static final String ACTION_ONYX_REFRESH_SCREEN =
            "onyx.android.intent.action.REFRESH_SCREEN";

    private ScreenRefreshHelper() {
    }

    /** 是否为 Onyx(文石/Boox)设备。 */
    public static boolean isOnyxBoox() {
        return isOnyxBrand(Build.BRAND, Build.MANUFACTURER);
    }

    /**
     * 品牌匹配纯函数(便于本地单元测试,不触碰 Android 框架)。
     * Boox 固件上 Build.BRAND 与 Build.MANUFACTURER 均为 "onyx"(大小写不敏感)。
     */
    public static boolean isOnyxBrand(String brand, String manufacturer) {
        return "onyx".equalsIgnoreCase(brand)
                || "onyx".equalsIgnoreCase(manufacturer);
    }

    /**
     * 向 Boox 系统发送整屏刷新广播。
     *
     * @return true=已发送(设备为 Boox);false=非 Boox 设备,调用方应走原有刷新逻辑
     */
    public static boolean sendBooxRefresh(Context context) {
        if (!isOnyxBoox()) {
            return false;
        }
        try {
            context.sendBroadcast(new Intent(ACTION_ONYX_REFRESH_SCREEN));
            if (context instanceof android.app.Activity) {
                com.etang.mt_launcher.tool.mtcore.MTCore.showToast(
                        context, context.getString(R.string.setting_toast_refresh_sent), false);
            }
            return true;
        } catch (Exception e) {
            // 广播发送异常时退回调用方原有刷新路径,避免在异常固件上崩溃
            android.util.Log.e(TAG, "sendBooxRefresh failed", e);
            return false;
        }
    }
}
