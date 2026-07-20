package com.etang.mt_launcher.tool.mtcore.toast;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.tool.mtcore.MTCore;

/**
 * @Package: com.etang.nt_launcher.tool.toast
 * @ClassName: DiyToast
 * @Description: 自定义的Toast（统一版本，合并DiyToast_New和DiyToast_New_2）
 * @CreateDate: 2021/3/19 8:27
 * @UpdateDate: 2021/3/19 8:27
 */
public class DiyToast {
    private static Toast toast;
    //当前页面TAG
    private static String TAG = "DiyToast";

    public static void show(Context context, String message, boolean isLong) {
        if (toast != null) {
            toast.cancel();
        }
        if (context == null || message == null) {
            return; // 空值保护，避免崩溃
        }
        toast = Toast.makeText(context, "MTCore_Message:" + message, isLong ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT);
        toast.show();
    }
}
