package com.qishu.launcher;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** 通用列表页：插件 / 自动化任务 / 工作区 / 反馈，靠 kind 区分。 */
public class ListFragment extends Fragment {

    private static final String ARG_KIND = "kind";

    private String kind;
    private Store store;
    private final List<Row> data = new ArrayList<>();
    private RowAdapter adapter;
    private TextView empty;

    public static ListFragment newInstance(String kind) {
        ListFragment f = new ListFragment();
        Bundle b = new Bundle();
        b.putString(ARG_KIND, kind);
        f.setArguments(b);
        return f;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle saved) {
        return inflater.inflate(R.layout.fragment_list, container, false);
    }

    @Override
    public void onViewCreated(View v, Bundle saved) {
        kind = getArguments() == null ? Store.KEY_WORKSPACE
                : getArguments().getString(ARG_KIND, Store.KEY_WORKSPACE);
        store = Store.get(requireContext());

        TextView title = v.findViewById(R.id.list_title);
        TextView desc = v.findViewById(R.id.list_desc);
        TextView primary = v.findViewById(R.id.list_primary);
        TextView secondary = v.findViewById(R.id.list_secondary);
        empty = v.findViewById(R.id.list_empty);
        RecyclerView rv = v.findViewById(R.id.list_recycler);

        title.setText(headline());
        desc.setText(blurb());
        primary.setText(addLabel());
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RowAdapter();
        rv.setAdapter(adapter);

        primary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                promptAdd();
            }
        });
        secondary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                act().openOfficial(store.harnessUrl());
            }
        });
        reload();
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    private MainActivity act() {
        return (MainActivity) requireActivity();
    }

    private boolean isPlugins() {
        return Store.KEY_PLUGIN.equals(kind);
    }

    private boolean isTasks() {
        return Store.KEY_TASK.equals(kind);
    }

    private boolean isWs() {
        return Store.KEY_WORKSPACE.equals(kind);
    }

    private boolean isFb() {
        return Store.KEY_FEEDBACK.equals(kind);
    }

    private String headline() {
        if (isPlugins()) return "插件";
        if (isTasks()) return "自动化任务";
        if (isWs()) return "工作区";
        if (isFb()) return "意见反馈";
        return "记录";
    }

    private String blurb() {
        if (isPlugins()) {
            return "这里的开关只记录你本机的启用偏好，真正加载插件要在官方 Harness 的插件页操作。";
        }
        if (isTasks()) {
            return "任务清单存在本机。点一条会把指令复制到剪贴板并打开官方页面；"
                    + "要让它按计划自动跑，需要在官方自动化任务里再建一次。";
        }
        if (isWs()) {
            return "工作区名称用于本机归类和快速选择，与官方账号下的真实工作区不会自动同步。";
        }
        if (isFb()) {
            return "以下是你记在本机的改进想法，可自行整理后提交给官方反馈渠道。";
        }
        return "";
    }

    private String addLabel() {
        if (isPlugins()) return "新增插件条目";
        if (isTasks()) return "新增任务";
        if (isWs()) return "新增工作区";
        if (isFb()) return "新增反馈";
        return "新增";
    }

    private void reload() {
        data.clear();
        data.addAll(store.rows(kind));
        empty.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private void promptAdd() {
        View sheet = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_input, null);
        final EditText a = sheet.findViewById(R.id.dialog_a);
        final EditText b = sheet.findViewById(R.id.dialog_b);
        final EditText c = sheet.findViewById(R.id.dialog_c);
        if (isTasks()) {
            a.setHint("任务名称");
            b.setVisibility(View.VISIBLE);
            b.setHint("计划，例如 每周四 16:00");
            c.setVisibility(View.VISIBLE);
            c.setHint("要交给它做的事");
        } else if (isWs()) {
            a.setHint("工作区名称");
            b.setVisibility(View.VISIBLE);
            b.setHint("用途说明");
        } else if (isPlugins()) {
            a.setHint("插件名称");
            b.setVisibility(View.VISIBLE);
            b.setHint("一句话说明");
            c.setVisibility(View.VISIBLE);
            c.setHint("使用建议");
        } else {
            a.setHint("标题");
            c.setVisibility(View.VISIBLE);
            c.setHint("内容");
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(addLabel())
                .setView(sheet)
                .setPositiveButton("保存", (d, w) -> {
                    String t = a.getText().toString().trim();
                    if (t.isEmpty()) {
                        act().toast("名称不能为空");
                        return;
                    }
                    List<Row> list = store.rows(kind);
                    list.add(0, new Row(kind + "_" + System.currentTimeMillis(), t,
                            b.getText().toString().trim(), c.getText().toString().trim()));
                    store.rows(kind, list);
                    reload();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void onRowClick(int pos) {
        Row r = data.get(pos);
        if (isWs()) {
            store.currentWorkspace(r.title);
            List<Row> all = store.rows(kind);
            for (Row x : all) {
                if (x.title.equals(r.title)) {
                    x.ts = System.currentTimeMillis();
                }
            }
            store.rows(kind, all);
            act().reloadWorkspaces();
            act().show(new HomeFragment());
        } else if (isTasks()) {
            String text = r.body == null || r.body.isEmpty() ? r.title : r.body;
            act().copyThenOpen(text);
        } else if (isPlugins()) {
            act().toast("开关仅记录本机偏好，实际启用请在官方插件页操作");
        } else {
            new AlertDialog.Builder(requireContext())
                    .setTitle(r.title)
                    .setMessage(r.body == null || r.body.isEmpty() ? "（无补充内容）" : r.body)
                    .setPositiveButton("关闭", null)
                    .show();
        }
    }

    private void onDelete(int pos) {
        final Row r = data.get(pos);
        new AlertDialog.Builder(requireContext())
                .setTitle("删除这条本机记录？")
                .setMessage(r.title)
                .setPositiveButton("删除", (d, w) -> {
                    List<Row> list = store.rows(kind);
                    for (int i = 0; i < list.size(); i++) {
                        if (list.get(i).id.equals(r.id)) {
                            list.remove(i);
                            break;
                        }
                    }
                    store.rows(kind, list);
                    reload();
                    act().reloadWorkspaces();
                })
                .setNegativeButton("留着", null)
                .show();
    }

    private class RowAdapter extends RecyclerView.Adapter<RowAdapter.H> {

        class H extends RecyclerView.ViewHolder {
            final TextView t;
            final TextView s;
            final SwitchCompat sw;
            final ImageButton del;

            H(View itemView) {
                super(itemView);
                t = itemView.findViewById(R.id.row_title);
                s = itemView.findViewById(R.id.row_sub);
                sw = itemView.findViewById(R.id.row_switch);
                del = itemView.findViewById(R.id.row_action);
            }
        }

        @Override
        public H onCreateViewHolder(ViewGroup parent, int viewType) {
            return new H(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_row, parent, false));
        }

        @Override
        public void onBindViewHolder(H holder, int position) {
            final Row r = data.get(position);
            holder.t.setText(r.title);
            StringBuilder sb = new StringBuilder();
            if (r.sub != null && !r.sub.isEmpty()) {
                sb.append(r.sub);
            }
            if (r.body != null && !r.body.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append(r.body);
            }
            holder.s.setText(sb.toString());
            holder.sw.setVisibility(isPlugins() ? View.VISIBLE : View.GONE);
            holder.del.setVisibility(isPlugins() ? View.GONE : View.VISIBLE);
            if (isPlugins()) {
                holder.sw.setOnCheckedChangeListener(null);
                holder.sw.setChecked(r.on);
                holder.sw.setOnCheckedChangeListener((btn, checked) -> {
                    List<Row> list = store.rows(kind);
                    for (Row x : list) {
                        if (x.id.equals(r.id)) {
                            x.on = checked;
                        }
                    }
                    store.rows(kind, list);
                });
            }
            holder.del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onDelete(holder.getAdapterPosition());
                }
            });
            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onRowClick(holder.getAdapterPosition());
                }
            });
        }

        @Override
        public int getItemCount() {
            return data.size();
        }
    }
}
