package com.etang.mt_launcher.tool.getapps;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.etang.mt_launcher.R;
import com.etang.mt_launcher.tool.beans.Bean_AppInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @ClassName: AppSearchAdapter
 * @Description: 应用搜索结果列表适配器，支持按关键词过滤应用
 */
public class AppSearchAdapter extends BaseAdapter {
    private Context context;
    private List<Bean_AppInfo> allApps;       // 全部应用
    private List<Bean_AppInfo> filteredApps;   // 过滤后的结果
    private OnAppClickListener clickListener;

    public interface OnAppClickListener {
        void onAppClick(Bean_AppInfo app);
    }

    public AppSearchAdapter(Context context, List<Bean_AppInfo> apps, OnAppClickListener listener) {
        this.context = context;
        this.allApps = new ArrayList<>(apps);
        this.filteredApps = new ArrayList<>(apps);
        this.clickListener = listener;
    }

    /**
     * 按关键词过滤应用列表（不区分大小写，匹配应用名）
     */
    public void filter(String keyword) {
        filteredApps.clear();
        if (keyword == null || keyword.trim().isEmpty()) {
            filteredApps.addAll(allApps);
        } else {
            String lowerKeyword = keyword.toLowerCase(Locale.getDefault());
            for (Bean_AppInfo app : allApps) {
                if (app.getName() != null && app.getName().toLowerCase(Locale.getDefault()).contains(lowerKeyword)) {
                    filteredApps.add(app);
                }
            }
        }
        notifyDataSetChanged();
    }

    /**
     * 返回是否有搜索结果
     */
    public boolean hasResult() {
        return !filteredApps.isEmpty();
    }

    @Override
    public int getCount() {
        return filteredApps.size();
    }

    @Override
    public Object getItem(int position) {
        return filteredApps.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.dialog_app_search_item, parent, false);
            holder = new ViewHolder();
            holder.icon = convertView.findViewById(R.id.iv_search_app_icon);
            holder.name = convertView.findViewById(R.id.tv_search_app_name);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        final Bean_AppInfo app = filteredApps.get(position);
        if (app.getIco() != null) {
            holder.icon.setImageBitmap(app.getIco());
        }
        holder.name.setText(app.getName());

        convertView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (clickListener != null) {
                    clickListener.onAppClick(app);
                }
            }
        });

        return convertView;
    }

    private static class ViewHolder {
        ImageView icon;
        TextView name;
    }
}
