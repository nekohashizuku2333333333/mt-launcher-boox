package com.etang.mt_launcher.tool;

import android.content.Context;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

/**
 * @ClassName: GestureHelper
 * @Description: 四向手势检测器，封装 GestureDetector.SimpleOnGestureListener
 *               上滑/下滑/左滑/右滑回调，兼容 minSdk 15
 */
public class GestureHelper {

    /**
     * 手势动作回调接口
     */
    public interface OnGestureAction {
        void onSwipeUp();

        void onSwipeDown();

        void onSwipeLeft();

        void onSwipeRight();
    }

    private GestureDetector gestureDetector;
    private OnGestureAction action;

    public GestureHelper(Context context, OnGestureAction action) {
        this.action = action;
        this.gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            private static final int SWIPE_THRESHOLD = 100;
            private static final int SWIPE_VELOCITY_THRESHOLD = 100;

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                float absDx = Math.abs(dx);
                float absDy = Math.abs(dy);

                if (absDx > absDy) {
                    // 水平方向
                    if (absDx > SWIPE_THRESHOLD && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                        if (dx > 0) {
                            if (action != null) action.onSwipeRight();
                        } else {
                            if (action != null) action.onSwipeLeft();
                        }
                        return true;
                    }
                } else {
                    // 垂直方向
                    if (absDy > SWIPE_THRESHOLD && Math.abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                        if (dy > 0) {
                            if (action != null) action.onSwipeDown();
                        } else {
                            if (action != null) action.onSwipeUp();
                        }
                        return true;
                    }
                }
                return false;
            }

            @Override
            public boolean onDown(MotionEvent e) {
                // 必须返回 true，否则 onFling 不会被调用
                return true;
            }
        });
    }

    /**
     * 将触摸事件分发给手势检测器
     * 可在 View.OnTouchListener 或 dispatchTouchEvent 中调用
     */
    public boolean onTouchEvent(MotionEvent event) {
        return gestureDetector.onTouchEvent(event);
    }

    /**
     * 返回 OnTouchListener，可直接绑定到 View
     */
    public View.OnTouchListener getOnTouchListener() {
        return new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                gestureDetector.onTouchEvent(event);
                return false; // 返回 false 让 View 继续处理事件（如点击/滚动）
            }
        };
    }
}
