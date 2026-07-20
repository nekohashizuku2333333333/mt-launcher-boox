package com.etang.mt_launcher.tool.floating;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.tool.ShellCommandExecutor;
import com.etang.mt_launcher.tool.accessibility.MTAccessibilityService;

/**
 * @ClassName: FloatingButtonService
 * @Description: 悬浮窗服务，显示「返回」和「回到桌面」两个按钮
 *               可拖动调整位置，返回键优先使用无障碍服务，降级使用 Root Shell
 */
public class FloatingButtonService extends Service {

    private static final String TAG = "FloatingButtonService";
    private WindowManager windowManager;
    private View floatingView;
    private TextView btnBack, btnHome;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        setupFloatingWindow();
    }

    private void setupFloatingWindow() {
        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_buttons, null);

        btnBack = floatingView.findViewById(R.id.btn_floating_back);
        btnHome = floatingView.findViewById(R.id.btn_floating_home);

        // 布局参数
        int layoutType = WindowManager.LayoutParams.TYPE_PHONE;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            layoutType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }

        final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );

        // 初始位置：屏幕右侧中间
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = getResources().getDisplayMetrics().widthPixels - 250;
        params.y = getResources().getDisplayMetrics().heightPixels / 2;

        // 返回按钮点击
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performBackAction();
            }
        });

        // 回到桌面按钮点击
        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performHomeAction();
            }
        });

        // 拖动功能
        floatingView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float touchX, touchY;
            private boolean isDragging = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        touchX = event.getRawX();
                        touchY = event.getRawY();
                        isDragging = false;
                        return false; // 不消费事件，让按钮的 onClick 正常触发
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - touchX;
                        float dy = event.getRawY() - touchY;
                        // 移动超过阈值才算拖动
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                            isDragging = true;
                            params.x = initialX + (int) dx;
                            params.y = initialY + (int) dy;
                            windowManager.updateViewLayout(floatingView, params);
                        }
                        return true; // 拖动时消费事件，阻止点击
                    case MotionEvent.ACTION_UP:
                        boolean wasDragging = isDragging;
                        isDragging = false;
                        // 如果是拖动结束，消费事件（不触发点击）
                        return wasDragging;
                }
                return false;
            }
        });

        try {
            windowManager.addView(floatingView, params);
        } catch (Exception e) {
            Log.e(TAG, "无法添加悬浮窗", e);
            Toast.makeText(this, "悬浮窗权限未授予", Toast.LENGTH_SHORT).show();
            stopSelf();
        }
    }

    /**
     * 执行返回操作：无障碍优先 → Root Shell 降级 → 提示
     */
    private void performBackAction() {
        // 方案1：无障碍服务
        if (MTAccessibilityService.isConnected()) {
            if (MTAccessibilityService.performBack()) {
                return;
            }
        }
        // 方案2：Root Shell
        if (ShellCommandExecutor.isDeviceRooted()) {
            if (ShellCommandExecutor.executeBack()) {
                return;
            }
        }
        // 方案3：非 Root 尝试（部分设备通过 ADB 授权可用）
        if (ShellCommandExecutor.executeBackNoRoot()) {
            return;
        }
        // 全部失败
        Toast.makeText(this, R.string.accessibility_perm_tip, Toast.LENGTH_LONG).show();
    }

    /**
     * 执行回到桌面操作：直接发送 Home Intent（无需特殊权限）
     */
    private void performHomeAction() {
        try {
            Intent homeIntent = new Intent(Intent.ACTION_MAIN);
            homeIntent.addCategory(Intent.CATEGORY_HOME);
            homeIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(homeIntent);
        } catch (Exception e) {
            Log.e(TAG, "回到桌面失败", e);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (floatingView != null && windowManager != null) {
            try {
                windowManager.removeView(floatingView);
            } catch (Exception e) {
                Log.e(TAG, "移除悬浮窗失败", e);
            }
        }
    }
}
