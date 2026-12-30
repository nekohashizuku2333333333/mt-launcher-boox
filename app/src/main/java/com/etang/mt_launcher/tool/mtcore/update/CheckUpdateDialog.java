package com.etang.mt_launcher.tool.mtcore.update;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Message;
import android.text.TextUtils;
import android.util.Log;

import androidx.core.content.FileProvider;

import com.etang.mt_launcher.BuildConfig;
import com.etang.mt_launcher.tool.mtcore.MTCore;
import com.etang.mt_launcher.tool.mtcore.permission.SavePermission;
import com.etang.mt_launcher.tool.mtcore.ssl.SSL;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.URL;
import java.security.KeyStore;
import java.security.cert.CertificateException;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * 于 2021年10月22日 23点01分 尝试解耦
 * 别看了，以前的版本早就找不到了，现在的能用就行
 * 有的地方越来越看不懂了
 * 于2021年12月11日 17点42分
 * 看懂了，但是又没看懂，试下多加两个注释
 * 于2022年1月2日 12点21分
 * 优化了整体结构，现在整个代码可以复制到其他工程使用了，前提是服务器有对应的资源
 * 与2022年3月7日 09点30分
 * 更新了链接服务器的方法，更加稳定了
 * 于2023年1月18日 22点05分
 * 之前发现的okhttp会在android4.x上报错，还没找到好的代替框架
 */

/**
 * 如果要进行第三方适配，这个链接提供了服务器xml文件应有的格式以及文本内容：
 * 实例：
 * https://yp.nyanon.online/data/User/admin/home/NaiYouApks/for%20web/Android/js/com.etang.mt_launcher.xml
 * 示例：
 * https://yp.nyanon.online/data/User/admin/home/NaiYouApks/for%20web/Android/js/show_test.xml
 * 结构：
 * https://yp.nyanon.online/data/User/admin/home/NaiYouApks/for%20web/Android/js/structure.xml
 */

public class CheckUpdateDialog {
    //  上下文（H4: 用 WeakReference 持有，避免 static 字段长期持有 Activity 导致内存泄漏）
    private static WeakReference<Context> mContextRef;
    //  Activity（同上）
    private static WeakReference<Activity> mActivityRef;

    /** 取当前 Context，可能为 null（Activity 已被回收） */
    private static Context ctx() {
        return mContextRef == null ? null : mContextRef.get();
    }

    /** 取当前 Activity，可能为 null（已被回收） */
    private static Activity act() {
        return mActivityRef == null ? null : mActivityRef.get();
    }
    //  对话框
    private static ProgressDialog mDownloadDialog;
    //  判断是否停止
    private static boolean mIsCancel = false;
    //  进度
    private static int mProgress;
    //  文件保存路径
    private static String mSavePath;
    //最新版本号
    private static int mVersion_new = 0;
    //当前下载链接
    private static String mVersion_Url = "";
    //当前更新日志
    private static String mVersion_Logs = "";
    /**
     * 更新来源域名白名单：APK 下载与版本 XML 只允许从这些 HTTPS 域拉取。
     * 校验在 {@link #assertAllowedUrl(String)} 中执行，防止被劫持的 URL 下发任意 APK。
     */
    private static final String[] ALLOWED_UPDATE_HOSTS = new String[]{"yp.nyanon.online"};

    /**
     * 使用系统默认的 TrustManager 做真实证书校验（不再信任所有证书）。
     * 保留 {@link SSL} 对协议（禁用 SSLv3）和 cipher 套件的收紧能力。
     */
    private static final X509TrustManager systemTrustManager = createSystemTrustManager();

    private static X509TrustManager createSystemTrustManager() {
        try {
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init((KeyStore) null);
            for (TrustManager tm : tmf.getTrustManagers()) {
                if (tm instanceof X509TrustManager) {
                    return (X509TrustManager) tm;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 极端情况下回退：返回一个严格拒绝所有证书的管理器（fail-closed），绝不放行
        return new X509TrustManager() {
            @Override
            public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {
                throw new CertificateException("No system TrustManager available");
            }

            @Override
            public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {
                throw new CertificateException("No system TrustManager available");
            }

            @Override
            public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                return new java.security.cert.X509Certificate[]{};
            }
        };
    }

    /**
     * 校验下载/请求 URL 是否为 HTTPS 且主机在白名单内。
     *
     * @param url 待校验的地址
     * @throws IllegalArgumentException 当协议非 HTTPS 或主机不在白名单时
     */
    private static void assertAllowedUrl(String url) {
        if (TextUtils.isEmpty(url)) {
            throw new IllegalArgumentException("更新地址为空");
        }
        if (!url.startsWith("https://")) {
            throw new IllegalArgumentException("更新地址必须使用 HTTPS: " + url);
        }
        String host;
        try {
            host = new URL(url).getHost();
        } catch (Exception e) {
            throw new IllegalArgumentException("更新地址格式错误: " + url);
        }
        for (String allowed : ALLOWED_UPDATE_HOSTS) {
            if (allowed.equalsIgnoreCase(host)) {
                return;
            }
        }
        throw new IllegalArgumentException("更新地址主机不在白名单: " + host);
    }

    /**
     * 检查更新
     *
     * @param context  继承上下文
     * @param activity 继承活动
     * @param where    从哪里调用的本方法
     */
    public static void check_update(final Context context, final Activity activity, final String where) {
        mContextRef = new WeakReference<>(context);
        mActivityRef = new WeakReference<>(activity);
        MTCore.initMTCore(context, activity);
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        final AlertDialog dialog = builder.create();
        dialog.setTitle("链接中......");
        dialog.setMessage("请稍后，正在链接中~~~");
        final Handler handler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                super.handleMessage(msg);
                Bundle data = msg.getData();
                String val = data.getString("weblink_state");
                switch (val) {
                    case "1":
                        if (where.equals("about")) {
                            dialog.show();
                        }
                        break;
                    case "2":
                        if (where.equals("about")) {
                            Bundle data_error = msg.getData();
                            String error_message = data_error.getString("error_message");
                            dialog.dismiss();
                            MTCore.showToast_new(error_message, true);
                            Log.e("Error!UpdateDialog.java", "出现错误！！！！！！！: " + error_message);
//                            MTCore.check_erroe_code(MTCore.error_code_timeout);
                        }
                        break;
                    case "3":
                        if (where.equals("about")) {
                            dialog.dismiss();
                        }
                    case "4":
                        if (where.equals("about")) {
                            dialog.dismiss();
                        }
                        break;
                    case "5":
                        dialog.dismiss();
                        Bundle data_version = msg.getData();
                        //获取APP名称
                        String version_Apps = data_version.getString("version_Apps")
                                .replace("<app>", "")
                                .replace("</app>", "")
                                .replace(" ", "");
                        //获取版本号Code
                        String version_Code = data_version.getString("version_Code")
                                .replace("<code>", "")
                                .replace("</code>", "")
                                .replace(" ", "");
                        //获取版本号名字
                        String version_Name = data_version.getString("version_Name")
                                .replace("<name>", "")
                                .replace("</name>", "")
                                .replace(" ", "");
                        //获取下载链接
                        String version_Urls = data_version.getString("version_Urls")
                                .replace("<updateurl>", "")
                                .replace("</updateurl>", "")
                                .replace(" ", "");
                        //获取更新日志
                        String version_Logs = data_version.getString("version_Logs")
                                .replace("<updatemessage>", "")
                                .replace("</updatemessage>", "")
                                .replace("<date>", "")
                                .replace("</date>", "")
                                .replace("<message>", "")
                                .replace("</message>", "")
                                .replace(" ", "");
                        Log.e("TAG", "handleMessage: " + version_Logs);
                        mVersion_new = Integer.valueOf(version_Code);
                        mVersion_Url = version_Urls;
                        mVersion_Logs = version_Logs;
                        check_beta(where);
                        break;
                }
            }
        };

        new Thread(new Runnable() {
            @Override
            public void run() {
                Message msg_start = new Message();
                Bundle data = new Bundle();
                data.putString("weblink_state", "1");
                msg_start.setData(data);
                handler.sendMessage(msg_start);
                String set_url = "https://yp.nyanon.online/data/User/admin/home/NaiYouApks/for%20web/Android/js/"
                        + ctx().getPackageName() +
                        ".xml";
                Log.i("----------", "run: " + set_url);
                try {
                    assertAllowedUrl(set_url);
                    Document doc = Jsoup.connect(set_url).sslSocketFactory(new SSL(systemTrustManager)).get();
                    /**
                     * 开始解析
                     * */
                    final Elements titleAndPic = doc.select("books");
                    /**
                     * 发送结果
                     * */
                    Message msg_version = new Message();
                    Bundle data_version = new Bundle();
                    data_version.putString("weblink_state", "5");
                    data_version.putString("version_Apps", String.valueOf(titleAndPic.get(0).select("app")));
                    data_version.putString("version_Code", String.valueOf(titleAndPic.get(0).select("code")));
                    data_version.putString("version_Name", String.valueOf(titleAndPic.get(0).select("name")));
                    data_version.putString("version_Urls", String.valueOf(titleAndPic.get(0).select("updateurl")));
                    data_version.putString("version_Logs", String.valueOf(titleAndPic.get(0).select("updatemessage")));
                    msg_version.setData(data_version);
                    Log.i("--------------", "run: " + msg_version);
                    handler.sendMessage(msg_version);
                } catch (Exception e) {
                    Message msg_link_error = new Message();
                    Bundle data_error = new Bundle();
                    data_error.putString("weblink_state", "2");
                    data_error.putString("error_message", e.toString());
                    msg_link_error.setData(data_error);
                    handler.sendMessage(msg_link_error);
                }
            }
        }).start();
    }

    /**
     * 此段代码暂时废弃
     *
     * @param where
     */
    private static void check_beta(final String where) {
        int version_code = BuildConfig.VERSION_CODE;
        if (version_code != mVersion_new) {
            if (version_code < mVersion_new) {
                final AlertDialog.Builder builder = new AlertDialog.Builder(ctx());
                builder.setCancelable(false);// 设置是否可以通过点击Back键取消
                builder.setTitle("发现更新");
                builder.setMessage("发现最新版本：\n" + String.valueOf(mVersion_new) + "\nAPP需要更新。\n\n更新日志：\n" + mVersion_Logs);
                builder.setNeutralButton("更新", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        startUpdate();
                    }
                });
                builder.setPositiveButton("关闭", null);
                builder.show();
            } else if (version_code == mVersion_new || version_code > mVersion_new) {
                final AlertDialog.Builder builder = new AlertDialog.Builder(ctx());
                builder.setCancelable(false);// 设置是否可以通过点击Back键取消
                builder.setTitle("未发现更新或本地版本号过高");
                builder.setMessage("当前版本：" + "\n" + String.valueOf(version_code) + "\n" + "现有版本：" + "\n" + mVersion_new);
                builder.setNeutralButton("重新下载正式版", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        startUpdate();
                    }
                });
                builder.setPositiveButton("关闭", null);
                builder.show();
            }
        } else {
            if ("about".equals(where)) {
                final AlertDialog.Builder builder = new AlertDialog.Builder(ctx());
                builder.setCancelable(false);// 设置是否可以通过点击Back键取消
                builder.setTitle("未发现更新");
                builder.setMessage("当前版本：" + "\n" + String.valueOf(version_code) + "\n" + "现有版本：" + "\n" + mVersion_new);
                builder.setNeutralButton("重新下载", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        startUpdate();
                    }
                });
                builder.setPositiveButton("关闭", null);
                builder.show();
            }
        }
    }

    /**
     * 开始更新
     */
    private static void startUpdate() {
        // H3: 复用 SavePermission 申请存储权限，不再夹带定位权限（原实现索取了 ACCESS_FINE_LOCATION 等无关权限）
        SavePermission.checkWithDialog(act());
        mIsCancel = false;
        showDownloadDialog();
    }


    /*
     * 显示正在下载对话框
     */
    protected static void showDownloadDialog() {
        ProgressDialog dialog = new ProgressDialog(ctx());
        dialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);// 设置水平进度条
        dialog.setCancelable(false);// 设置是否可以通过点击Back键取消
        dialog.setCanceledOnTouchOutside(false);// 设置在点击Dialog外是否取消Dialog进度条
        dialog.setTitle("正在下载......");// 设置标题
        dialog.setMessage("请不要离开本页面。如果安装失败，请前往 根目录/" + ctx().getPackageName() + "/ 目录下进行安装");
        dialog.setButton("取消", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                // 隐藏当前对话框
                dialog.dismiss();
                // 设置下载状态为取消
                mIsCancel = true;
            }
        });
        dialog.setMax(100);
        mDownloadDialog = dialog;
        mDownloadDialog.show();
        // 下载文件
        downloadAPK();
    }

    /*
     * 开启新线程下载apk文件
     */
    private static void downloadAPK() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpsURLConnection conn = null;
                InputStream is = null;
                FileOutputStream fos = null;
                try {
                    if (!Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED)) {
                        return;
                    }
                    // H2: 下载前再次校验 URL（HTTPS + 域名白名单），防止被篡改的 mVersion_Url
                    assertAllowedUrl(mVersion_Url);
                    String sdPath = Environment.getExternalStorageDirectory() + "/";
                    mSavePath = sdPath + ctx().getPackageName() + "/";
                    File dir = new File(mSavePath);
                    if (!dir.exists()) {
                        dir.mkdir();
                    }
                    // 下载文件：使用系统默认证书校验（H1），不再信任所有证书
                    conn = (HttpsURLConnection) new URL(mVersion_Url).openConnection();
                    conn.setSSLSocketFactory(new SSL(systemTrustManager));
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(15000);
                    conn.connect();
                    is = conn.getInputStream();
                    int length = conn.getContentLength();
                    File apkFile = new File(mSavePath, ctx().getPackageName() + "_" + mVersion_new + ".apk");
                    fos = new FileOutputStream(apkFile);
                    int count = 0;
                    byte[] buffer = new byte[5120];
                    while (!mIsCancel) {
                        int numread = is.read(buffer);
                        if (numread < 0) {
                            // 下载完成
                            mUpdateProgressHandler.sendEmptyMessage(2);
                            break;
                        }
                        count += numread;
                        // 计算进度条当前位置（length<=0 时不更新进度，避免负数）
                        if (length > 0) {
                            mProgress = (int) (((float) count / length) * 100);
                            mUpdateProgressHandler.sendEmptyMessage(1);
                        }
                        fos.write(buffer, 0, numread);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    // 下载失败时关闭进度框并提示，避免用户卡在"正在下载"界面
                    Message failMsg = mUpdateProgressHandler.obtainMessage(3, e.toString());
                    mUpdateProgressHandler.sendMessage(failMsg);
                } finally {
                    // H9: 无论成功失败都关闭流、断开连接
                    try {
                        if (fos != null) fos.close();
                    } catch (Exception ignore) {
                    }
                    try {
                        if (is != null) is.close();
                    } catch (Exception ignore) {
                    }
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    /**
     * 接收消息
     */
    private static Handler mUpdateProgressHandler = new Handler() {
        @Override
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    // 设置进度条
                    mDownloadDialog.setProgress(mProgress);
                    break;
                case 2:
                    // 隐藏当前下载对话框
                    mDownloadDialog.dismiss();
                    // 安装 APK 文件
                    AlertDialog.Builder builder = new AlertDialog.Builder(ctx());
                    builder.setCancelable(false);// 设置是否可以通过点击Back键取消
                    builder.setTitle("Install Update");
                    builder.setMessage("请点击'确定'按钮进行安装，如果安装失败请前往 根目录/" + ctx().getPackageName() + "/ 目录下进行安装");
                    builder.setPositiveButton("确定", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            installApk(mSavePath);
                        }
                    });
                    builder.setNeutralButton("稍后安装", null);
                    builder.show();
                    break;
                case 3:
                    // 下载失败：关闭进度框并提示
                    mDownloadDialog.dismiss();
                    MTCore.showToast_new("下载失败，请稍后重试", true);
                    Log.e("CheckUpdateDialog", "下载失败: " + msg.obj);
                    break;
                default:
                    break;
            }
        }

    };

    public static void installApk(String apkPath) {
        Context context = ctx();
        Activity activity = act();
        if (context == null || activity == null || TextUtils.isEmpty(apkPath)) {
            return;
        }
        SavePermission.checkWithDialog(activity);
        File file = new File(mSavePath, context.getPackageName() + "_" + mVersion_new + ".apk");
        Intent intent = new Intent(Intent.ACTION_VIEW);
        //判读版本是否在7.0以上
        if (Build.VERSION.SDK_INT >= 24) {
            //provider authorities
            Uri apkUri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
            //Granting Temporary Permissions to a URI
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
        } else {
            intent.setDataAndType(Uri.fromFile(file), "application/vnd.android.package-archive");
        }
        activity.finish();
        context.startActivity(intent);
    }
}