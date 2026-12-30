package com.etang.mt_launcher.launcher.settings.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.launcher.settings.SettingItem;

/**
 * 设置页统一行组件。
 * 三种类型(由 SettingItem.Type 决定):
 *   - NAV    : 图标 + 标题 + 当前值摘要 + 箭头;整行可点击
 *   - TOGGLE : 图标 + 标题 + (说明副行) + CheckBox;整行点击翻转 CheckBox
 *   - ACTION : 图标 + 标题 + 箭头;整行可点击(由 Activity 决定是否弹确认框)
 *
 * 注意:CheckBox 本身 clickable=false,所有点击由整行处理,避免事件冲突。
 */
public class SettingRowView extends LinearLayout {

    private ImageView iconView;
    private TextView titleView;
    private TextView descView;
    private TextView valueView;
    private TextView arrowView;
    private CheckBox checkBox;

    /** 防止 setChecked() 程序化触发 OnCheckedChangeListener 的标志。 */
    private boolean suppressCheckEvent = false;
    private SettingRowCallback.OnCheckChange checkListener;

    public SettingRowView(Context context) {
        super(context);
        init();
    }

    public SettingRowView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        inflate(getContext(), R.layout.view_setting_row, this);
        iconView = findViewById(R.id.sr_icon);
        titleView = findViewById(R.id.sr_title);
        descView = findViewById(R.id.sr_desc);
        valueView = findViewById(R.id.sr_value);
        arrowView = findViewById(R.id.sr_arrow);
        checkBox = findViewById(R.id.sr_check);

        // CheckBox 状态变化监听:不抑制时回调 Activity
        // 注意:CheckBox 继承自 CompoundButton,setOnCheckedChangeListener
        // 期望的是 CompoundButton.OnCheckedChangeListener,方法签名也是
        // onCheckedChanged(CompoundButton, boolean)。
        checkBox.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (!suppressCheckEvent && checkListener != null) {
                    checkListener.onChange(isChecked);
                }
            }
        });
    }

    /**
     * 按 SettingItem 配置行外观。
     * 在 Activity 渲染时调用一次。
     */
    public void bind(SettingItem item) {
        iconView.setImageResource(item.iconRes);
        titleView.setText(item.titleRes);

        // TOGGLE 行默认整行可点击翻转 CheckBox:
        // Activity 只注册 OnCheckChange,不一定会调 setOnRowClickListener,
        // 若不在这里兜底,TOGGLE 行整行点击就是死的(CheckBox clickable=false)。
        // NAV/ACTION/外部显式调用 setOnRowClickListener 时会覆盖此 listener。
        if (item.type == SettingItem.Type.TOGGLE) {
            setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    checkBox.toggle();
                }
            });
        }

        // 说明副行
        if (item.descRes != 0) {
            descView.setText(item.descRes);
            descView.setVisibility(VISIBLE);
        } else {
            descView.setVisibility(GONE);
        }

        // 根据 type 控制右侧控件
        switch (item.type) {
            case NAV:
                valueView.setVisibility(VISIBLE);  // 文本内容由 setValueText 控制
                arrowView.setVisibility(VISIBLE);
                checkBox.setVisibility(GONE);
                break;
            case TOGGLE:
                valueView.setVisibility(GONE);
                arrowView.setVisibility(GONE);
                checkBox.setVisibility(VISIBLE);
                break;
            case ACTION:
            default:
                valueView.setVisibility(GONE);
                arrowView.setVisibility(VISIBLE);
                checkBox.setVisibility(GONE);
                break;
        }
    }

    /** NAV 行:更新右侧当前值文本。空串则隐藏。 */
    public void setValueText(String text) {
        if (text == null || text.isEmpty()) {
            valueView.setVisibility(GONE);
        } else {
            valueView.setText(text);
            valueView.setVisibility(VISIBLE);
        }
    }

    /**
     * TOGGLE 行:程序化设置 CheckBox 状态(不触发回调)。
     * Activity 在初始化或 onResume 时调用。
     */
    public void setChecked(boolean checked) {
        suppressCheckEvent = true;
        try {
            checkBox.setChecked(checked);
        } finally {
            suppressCheckEvent = false;
        }
    }

    /** TOGGLE 行:注册 CheckBox 状态变化回调。 */
    public void setOnCheckChangeListener(SettingRowCallback.OnCheckChange listener) {
        this.checkListener = listener;
    }

    /**
     * 注册整行点击回调。
     * 对 TOGGLE 行:整行被点击时自动翻转 CheckBox(从而触发 OnCheckChange)。
     * 对 NAV/ACTION 行:直接回调。
     */
    public void setOnRowClickListener(final SettingRowCallback.OnRowClick listener) {
        setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener == null) return;
                // TOGGLE 行:整行点击 = 翻转 CheckBox
                if (checkBox.getVisibility() == VISIBLE) {
                    checkBox.toggle();
                } else {
                    listener.onClick();
                }
            }
        });
    }
}
