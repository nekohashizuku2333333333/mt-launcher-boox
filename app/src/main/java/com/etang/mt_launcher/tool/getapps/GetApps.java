package com.etang.mt_launcher.tool.getapps;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.tool.beans.Bean_AppInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * @Package: com.etang.nt_launcher.tool.util
 * @ClassName: GetApps
 * @Description: 获取设备内APP信息并装载进List中
 * @CreateDate: 2021/3/19 8:28
 * @UpdateDate: 2021/3/19 8:28
 */
public class GetApps {
    //当前页面TAG
    private static String TAG = "GetApps";

    /**
     * 获取APP列表
     *
     * @param context 继承context
     * @return
     */
    public static List<Bean_AppInfo> GetAppList1(Context context) {
        List<Bean_AppInfo> list = new ArrayList<Bean_AppInfo>();
        PackageManager pm = context.getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> activities = pm.queryIntentActivities(mainIntent, 0);
        for (ResolveInfo info : activities) {
            String packName = info.activityInfo.packageName;
            if (packName.equals(context.getPackageName())) {
                continue;
            }
            Bean_AppInfo mInfo = new Bean_AppInfo();
            mInfo.setIco(drawableToBitmap(info.activityInfo.applicationInfo.loadIcon(pm)));
            mInfo.setName(info.activityInfo.applicationInfo.loadLabel(pm)
                    .toString());
            mInfo.setPackageName(packName);
            Intent launchIntent = new Intent();
            launchIntent.setComponent(new ComponentName(packName,
                    info.activityInfo.name));
            mInfo.setIntent(launchIntent);
            list.add(mInfo);
        }
        add_diary(context, list);
        return list;
    }

    /**
     * 添加自定义APP信息
     *
     * @param context 继承context
     * @param list    继承list
     */
    private static void add_diary(Context context, List<Bean_AppInfo> list) {
        addAppItem(context, list, R.string.app_desktopweather, R.drawable.ic_weather, ".weather");
        addAppItem(context, list, R.string.app_desktopsetting, R.drawable.ic_setting, ".launchersetting");
        addAppItem(context, list, R.string.app_desktopupdate, R.drawable.ic_systemupdate, ".systemupdate");
        addAppItem(context, list, R.string.app_desktopreforces, R.drawable.ic_update, ".uirefresh");
        addAppItemRaw(context, list, "使用记录", R.drawable.ic_appuserlogs, ".appuserlogs");
        addAppItemRaw(context, list, "梅糖待机", R.drawable.ic_mtlocker, ".locker");
    }

    /**
     * 通过字符串资源ID添加自定义APP项
     */
    private static void addAppItem(Context context, List<Bean_AppInfo> list, int nameResId, int iconResId, String suffix) {
        Bean_AppInfo info = new Bean_AppInfo();
        info.setName(context.getString(nameResId));
        info.setPackageName(context.getPackageName() + suffix);
        Resources r = context.getResources();
        Bitmap bmp = BitmapFactory.decodeResource(r, iconResId);
        info.setIco(Bitmap.createBitmap(bmp));
        list.add(info);
    }

    /**
     * 通过字符串直接添加自定义APP项（用于非国际化的名称）
     */
    private static void addAppItemRaw(Context context, List<Bean_AppInfo> list, String name, int iconResId, String suffix) {
        Bean_AppInfo info = new Bean_AppInfo();
        info.setName(name);
        info.setPackageName(context.getPackageName() + suffix);
        Resources r = context.getResources();
        Bitmap bmp = BitmapFactory.decodeResource(r, iconResId);
        info.setIco(Bitmap.createBitmap(bmp));
        list.add(info);
    }

    /**
     * drawable强转bitmap
     *
     * @param drawable
     * @return
     */
    public static final Bitmap drawableToBitmap(Drawable drawable) {
        Bitmap bitmap = Bitmap.createBitmap(drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight(),
                drawable.getOpacity() != PixelFormat.OPAQUE ? Bitmap.Config.ARGB_8888 : Bitmap.Config.RGB_565);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        drawable.draw(canvas);
//        return BitMapTools.toRoundCorner(bitmap, 64);//灰色bitmap
        return bitmap;//正常bitmap
    }
}
