"""Convert switch(R.id.*) to if-else chains in MainActivity and DeskTopSettingActivity"""

# Fix MainActivity.java onClick switch
main_path = r"app/src/main/java/com/etang/mt_launcher/launcher/MainActivity.java"
content = open(main_path, encoding="utf-8").read()

OLD_MAIN = """        switch (v.getId()) {
            // 设置
            case R.id.iv_setting_button:
                startActivity(new Intent(getApplicationContext(), SettingActivity.class));
                overridePendingTransition(0, 0);
                break;
            case R.id.iv_setting_clear:
                String s_clean = Build.BRAND;
                if (s_clean.equals("Allwinner")) {
                    Intent intent_clear = new Intent("com.mogu.clear_mem");
                    sendBroadcast(intent_clear);
                    // Intent intent = new Intent("android.eink.force.refresh");
                    // sendBroadcast(intent);
                }
                break;
            // 刷新
            case R.id.iv_setting_refresh:
                String s = Build.BRAND;
                if (s.equals("Allwinner")) {
                    // Intent intent_clear = new Intent("com.mogu.clear_mem");
                    // sendBroadcast(intent_clear);
                    Intent intent = new Intent("android.eink.force.refresh");
                    sendBroadcast(intent);
                } else {
                    startActivity(new Intent(MainActivity.this, UireFreshActivity.class));
                    overridePendingTransition(0, 0);
                }
                break;
            default:
                break;
        }"""

NEW_MAIN = """        int clickId = v.getId();
        // 设置
        if (clickId == R.id.iv_setting_button) {
            startActivity(new Intent(getApplicationContext(), SettingActivity.class));
            overridePendingTransition(0, 0);
        } else if (clickId == R.id.iv_setting_clear) {
            String s_clean = Build.BRAND;
            if (s_clean.equals("Allwinner")) {
                Intent intent_clear = new Intent("com.mogu.clear_mem");
                sendBroadcast(intent_clear);
                // Intent intent = new Intent("android.eink.force.refresh");
                // sendBroadcast(intent);
            }
        } else if (clickId == R.id.iv_setting_refresh) {
            // 刷新
            String s = Build.BRAND;
            if (s.equals("Allwinner")) {
                // Intent intent_clear = new Intent("com.mogu.clear_mem");
                // sendBroadcast(intent_clear);
                Intent intent = new Intent("android.eink.force.refresh");
                sendBroadcast(intent);
            } else {
                startActivity(new Intent(MainActivity.this, UireFreshActivity.class));
                overridePendingTransition(0, 0);
            }
        }"""

assert OLD_MAIN in content, "MainActivity switch not found"
content = content.replace(OLD_MAIN, NEW_MAIN, 1)
open(main_path, "w", encoding="utf-8").write(content)
print("MainActivity.java onClick switch converted")

# Fix DeskTopSettingActivity.java onClick switch
desk_path = r"app/src/main/java/com/etang/mt_launcher/launcher/settings/desktopsetting/DeskTopSettingActivity.java"
content2 = open(desk_path, encoding="utf-8").read()

OLD_DESK = """        switch (v.getId()) {
            case R.id.tv_gridlist_setting:
                show_gridlist_setting();
                break;
            case R.id.ra_app_hind_blok:
                editor.putString("appblok_state", "hind_blok");
                editor.apply();
                MTCore.showToast_new("已设置为：隐藏边框", true);
                MainActivity.initAppList(DeskTopSettingActivity.this);
                break;
            case R.id.ra_app_show_blok_line:
                editor.putString("appblok_state", "show_blok_line");
                editor.apply();
                MainActivity.initAppList(DeskTopSettingActivity.this);
                MTCore.showToast_new("已设置为：显示边框（直角）", true);
                break;
            case R.id.ra_app_show_blok_yuan:
                editor.putString("appblok_state", "show_blok_yuan");
                editor.apply();
                MainActivity.initAppList(DeskTopSettingActivity.this);
                MTCore.showToast_new("已设置为：显示边框（圆角）", true);
                break;
            case R.id.ra_app_show_nocolor_blok_line:
                editor.putString("appblok_state", "show_nocolor_blok_line");
                editor.apply();
                MainActivity.initAppList(DeskTopSettingActivity.this);
                MTCore.showToast_new("已设置为：显示直角边框，背景透明", true);
                break;
            case R.id.ra_app_show_nocolor_blok_yuan:
                editor.putString("appblok_state", "show_nocolor_blok_yuan");
                editor.apply();
                MainActivity.initAppList(DeskTopSettingActivity.this);
                MTCore.showToast_new("已设置为：显示圆角边框，背景透明", true);
                break;
            case R.id.ra_appname_one:
                editor.putString("appname_state", "one");
                editor.apply();
                MainActivity.initAppList(DeskTopSettingActivity.this);
                MTCore.showToast_new("已设置为：限制为一行", true);
                break;
            case R.id.ra_appname_nope:
                editor.putString("appname_state", "nope");
                editor.apply();
                MainActivity.initAppList(DeskTopSettingActivity.this);
                MTCore.showToast_new("已设置为：显示", true);
                break;
            case R.id.ra_appname_hind:
                editor.putString("appname_state", "hind");
                editor.apply();
                MainActivity.initAppList(DeskTopSettingActivity.this);
                MTCore.showToast_new("已设置为：隐藏", true);
                break;
            case R.id.ra_app_bottommode_bottom:
                editor_bottommode.putBoolean("app_setStackFromBottomMode", true);
                editor_bottommode.apply();
                MainActivity.initAppList(DeskTopSettingActivity.this);
                MTCore.showToast_new("已设置为：从底部开始排列", true);
                break;
            case R.id.ra_app_bottommode_top:
                editor_bottommode.putBoolean("app_setStackFromBottomMode", false);
                editor_bottommode.apply();
                MainActivity.initAppList(DeskTopSettingActivity.this);
                MTCore.showToast_new("已设置为：从顶部开始排列", true);
                break;
        }"""

NEW_DESK = """        int deskClickId = v.getId();
        if (deskClickId == R.id.tv_gridlist_setting) {
            show_gridlist_setting();
        } else if (deskClickId == R.id.ra_app_hind_blok) {
            editor.putString("appblok_state", "hind_blok");
            editor.apply();
            MTCore.showToast_new("已设置为：隐藏边框", true);
            MainActivity.initAppList(DeskTopSettingActivity.this);
        } else if (deskClickId == R.id.ra_app_show_blok_line) {
            editor.putString("appblok_state", "show_blok_line");
            editor.apply();
            MainActivity.initAppList(DeskTopSettingActivity.this);
            MTCore.showToast_new("已设置为：显示边框（直角）", true);
        } else if (deskClickId == R.id.ra_app_show_blok_yuan) {
            editor.putString("appblok_state", "show_blok_yuan");
            editor.apply();
            MainActivity.initAppList(DeskTopSettingActivity.this);
            MTCore.showToast_new("已设置为：显示边框（圆角）", true);
        } else if (deskClickId == R.id.ra_app_show_nocolor_blok_line) {
            editor.putString("appblok_state", "show_nocolor_blok_line");
            editor.apply();
            MainActivity.initAppList(DeskTopSettingActivity.this);
            MTCore.showToast_new("已设置为：显示直角边框，背景透明", true);
        } else if (deskClickId == R.id.ra_app_show_nocolor_blok_yuan) {
            editor.putString("appblok_state", "show_nocolor_blok_yuan");
            editor.apply();
            MainActivity.initAppList(DeskTopSettingActivity.this);
            MTCore.showToast_new("已设置为：显示圆角边框，背景透明", true);
        } else if (deskClickId == R.id.ra_appname_one) {
            editor.putString("appname_state", "one");
            editor.apply();
            MainActivity.initAppList(DeskTopSettingActivity.this);
            MTCore.showToast_new("已设置为：限制为一行", true);
        } else if (deskClickId == R.id.ra_appname_nope) {
            editor.putString("appname_state", "nope");
            editor.apply();
            MainActivity.initAppList(DeskTopSettingActivity.this);
            MTCore.showToast_new("已设置为：显示", true);
        } else if (deskClickId == R.id.ra_appname_hind) {
            editor.putString("appname_state", "hind");
            editor.apply();
            MainActivity.initAppList(DeskTopSettingActivity.this);
            MTCore.showToast_new("已设置为：隐藏", true);
        } else if (deskClickId == R.id.ra_app_bottommode_bottom) {
            editor_bottommode.putBoolean("app_setStackFromBottomMode", true);
            editor_bottommode.apply();
            MainActivity.initAppList(DeskTopSettingActivity.this);
            MTCore.showToast_new("已设置为：从底部开始排列", true);
        } else if (deskClickId == R.id.ra_app_bottommode_top) {
            editor_bottommode.putBoolean("app_setStackFromBottomMode", false);
            editor_bottommode.apply();
            MainActivity.initAppList(DeskTopSettingActivity.this);
            MTCore.showToast_new("已设置为：从顶部开始排列", true);
        }"""

assert OLD_DESK in content2, "DeskTopSettingActivity switch not found"
content2 = content2.replace(OLD_DESK, NEW_DESK, 1)
open(desk_path, "w", encoding="utf-8").write(content2)
print("DeskTopSettingActivity.java onClick switch converted")
print("Done!")
