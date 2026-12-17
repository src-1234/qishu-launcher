package com.qishu.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.browser.customtabs.CustomTabsIntent;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 启枢 · Harness 启动器
 * 第三方入口壳：本应用不代理对话、不保存任何官方登录凭证，
 * 所有发送动作都在系统浏览器（Custom Tabs）里的官方页面完成。
 */
public class MainActivity extends AppCompatActivity {

    private DrawerLayout drawer;
    private View navPanel;
    private View moreGroup;
    private View wsEmpty;
    private Store store;
    private boolean tablet;
    private boolean pendingLogin = false;
    private boolean sortByName = false;
    private String filter = "";

    private final List<Row> wsAll = new ArrayList<>();
    private final List<Row> wsShown = new ArrayList<>();
    private WsAdapter wsAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        store = Store.get(this);
        store.seed();
        tablet = getResources().getBoolean(R.bool.tablet_layout);

        drawer = findViewById(R.id.drawer_layout);
        navPanel = findViewById(R.id.nav_panel);
        moreGroup = findViewById(R.id.more_group);
        wsEmpty = findViewById(R.id.ws_empty);
        RecyclerView wsList = findViewById(R.id.ws_list);
        wsList.setLayoutManager(new LinearLayoutManager(this));
        wsAdapter = new WsAdapter();
        wsList.setAdapter(wsAdapter);

        findViewById(R.id.btn_collapse).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                drawer.closeDrawers();
            }
        });
        findViewById(R.id.btn_new_chat).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openOfficial(store.harnessUrl());
            }
        });
        findViewById(R.id.nav_plugins).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                show(ListFragment.newInstance(Store.KEY_PLUGIN));
            }
        });
        findViewById(R.id.nav_tasks).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                show(ListFragment.newInstance(Store.KEY_TASK));
            }
        });
        findViewById(R.id.ws_add).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                show(ListFragment.newInstance(Store.KEY_WORKSPACE));
            }
        });
        findViewById(R.id.ws_search).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptSearch();
            }
        });
        findViewById(R.id.ws_filter).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sortByName = !sortByName;
                reloadWorkspaces();
                toast(sortByName ? "按名称排序" : "按最近使用排序");
            }
        });
        findViewById(R.id.nav_more).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                moreGroup.setVisibility(moreGroup.getVisibility() == View.VISIBLE
                        ? View.GONE : View.VISIBLE);
            }
        });
        findViewById(R.id.nav_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                show(new SettingsFragment());
            }
        });
        findViewById(R.id.nav_feedback).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptFeedback();
            }
        });
        findViewById(R.id.nav_login).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startLogin();
            }
        });
        findViewById(R.id.nav_about).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAbout();
            }
        });

        show(new HomeFragment());
        reloadWorkspaces();
        if (tablet && store.getBool("side_open", true)) {
            drawer.openDrawer(navPanel);
        }
    }

    // ---------------- 对外能力 ----------------

    public void show(Fragment f) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.content_frame, f)
                .commitAllowingStateLoss();
        if (!tablet) {
            drawer.closeDrawers();
        }
    }

    public Store store() {
        return store;
    }

    /** 用 Custom Tabs 打开官方页面；登录、对话、额度全部由官方页面自己处理。 */
    public void openOfficial(String url) {
        try {
            CustomTabsIntent intent = new CustomTabsIntent.Builder()
                    .setShowTitle(true)
                    .build();
            intent.launchUrl(this, Uri.parse(url));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e2) {
                toast("没有可用的浏览器应用");
            }
        }
    }

    /** 复制到剪贴板后跳官方页面 —— 不代发、不代答。 */
    public void copyThenOpen(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("qishu", text));
        }
        openOfficial(store.harnessUrl());
        toast("已复制到剪贴板，在官方页面粘贴即可发送");
    }

    public void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    // ---------------- 登录标记 ----------------

    private void startLogin() {
        pendingLogin = true;
        openOfficial(store.loginUrl());
        toast("登录在官方页面完成，本应用不接触你的账号信息");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pendingLogin) {
            pendingLogin = false;
            askLoginMark();
        }
    }

    private void askLoginMark() {
        new AlertDialog.Builder(this)
                .setTitle("记录登录状态")
                .setMessage("官方没有开放「查询是否已登录」的接口，所以这里只能记录你自己确认的时间，"
                        + "它不代表官方校验结果。")
                .setPositiveButton("我已登录，记一下", (d, w) -> {
                    markLogin(System.currentTimeMillis());
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.content_frame, new HomeFragment())
                            .commitAllowingStateLoss();
                    toast("已记录本机标记（非官方校验结果）");
                })
                .setNegativeButton("算了", null)
                .setNeutralButton("清除标记", (d, w) -> {
                    markLogin(0L);
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.content_frame, new HomeFragment())
                            .commitAllowingStateLoss();
                    toast("已清除本机标记");
                })
                .show();
    }

    /** 供首页按钮复用：写入/清除本地登录标记。 */
    public void markLogin(long ts) {
        store.setLng("login_ts", ts);
        reloadWorkspaces();
    }

    // ---------------- 侧栏工作区列表 ----------------

    public void reloadWorkspaces() {
        wsAll.clear();
        wsAll.addAll(store.rows(Store.KEY_WORKSPACE));
        wsShown.clear();
        String kw = filter == null ? "" : filter.trim().toLowerCase(Locale.ROOT);
        for (Row r : wsAll) {
            if (kw.isEmpty() || r.title.toLowerCase(Locale.ROOT).contains(kw)) {
                wsShown.add(r);
            }
        }
        if (sortByName) {
            Collections.sort(wsShown, new Comparator<Row>() {
                @Override
                public int compare(Row a, Row b) {
                    return a.title.compareTo(b.title);
                }
            });
        } else {
            Collections.sort(wsShown, new Comparator<Row>() {
                @Override
                public int compare(Row a, Row b) {
                    return Long.compare(b.ts, a.ts);
                }
            });
        }
        wsEmpty.setVisibility(wsShown.isEmpty() ? View.VISIBLE : View.GONE);
        if (wsAdapter != null) {
            wsAdapter.notifyDataSetChanged();
        }
    }

    private void promptSearch() {
        final EditText input = new EditText(this);
        input.setHint("输入工作区名称关键字");
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
                .setTitle("搜索工作区")
                .setView(input)
                .setPositiveButton("筛选", (d, w) -> {
                    filter = input.getText().toString();
                    reloadWorkspaces();
                })
                .setNegativeButton("清空", (d, w) -> {
                    filter = "";
                    reloadWorkspaces();
                })
                .show();
    }

    private void promptFeedback() {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_input, null);
        EditText a = v.findViewById(R.id.dialog_a);
        EditText c = v.findViewById(R.id.dialog_c);
        a.setHint("一句话标题");
        c.setVisibility(View.VISIBLE);
        c.setHint("具体想改进什么");
        new AlertDialog.Builder(this)
                .setTitle("意见反馈（只存本机）")
                .setView(v)
                .setPositiveButton("保存", (d, w) -> {
                    String t = a.getText().toString().trim();
                    if (t.isEmpty()) {
                        toast("标题不能为空");
                        return;
                    }
                    List<Row> fb = store.rows(Store.KEY_FEEDBACK);
                    fb.add(0, new Row("f" + System.currentTimeMillis(), t, "本机记录", c.getText().toString().trim()));
                    store.rows(Store.KEY_FEEDBACK, fb);
                    toast("已存到本机反馈列表，可自行整理后提交官方");
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle("关于与声明")
                .setMessage("启枢是一款第三方入口工具：\n\n"
                        + "1. 与深度求索（DeepSeek）无任何隶属、授权或背书关系；\n"
                        + "2. 不内置官方商标、不复刻官方界面，不使用官方登录凭证；\n"
                        + "3. 登录、对话、额度全部在官方页面完成，本应用只负责入口与本机整理；\n"
                        + "4. 工作区、插件、任务、反馈等数据仅保存在本机应用私有目录，不联网上传；\n"
                        + "5. 版本 0.1.0，签名密钥为本地自签，未发布 Release。\n\n"
                        + "官方入口：" + store.harnessUrl())
                .setPositiveButton("知道了", null)
                .show();
    }

    // ---------------- 侧栏适配器 ----------------

    private class WsAdapter extends RecyclerView.Adapter<WsAdapter.H> {

        class H extends RecyclerView.ViewHolder {
            final View dot;
            final TextView name;
            final TextView tag;

            H(View itemView) {
                super(itemView);
                dot = itemView.findViewById(R.id.ws_dot);
                name = itemView.findViewById(R.id.ws_name);
                tag = itemView.findViewById(R.id.ws_tag);
            }
        }

        @Override
        public H onCreateViewHolder(ViewGroup parent, int viewType) {
            return new H(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_nav_ws, parent, false));
        }

        @Override
        public void onBindViewHolder(H holder, int position) {
            final Row r = wsShown.get(position);
            holder.name.setText(r.title);
            final boolean cur = r.title.equals(store.currentWorkspace());
            holder.tag.setText(cur ? "当前" : "");
            holder.dot.setVisibility(cur ? View.VISIBLE : View.INVISIBLE);
            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.currentWorkspace(r.title);
                    List<Row> all = store.rows(Store.KEY_WORKSPACE);
                    for (Row x : all) {
                        if (x.title.equals(r.title)) {
                            x.ts = System.currentTimeMillis();
                        }
                    }
                    store.rows(Store.KEY_WORKSPACE, all);
                    reloadWorkspaces();
                    show(new HomeFragment());
                }
            });
            holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    List<Row> all = store.rows(Store.KEY_WORKSPACE);
                    for (Row x : all) {
                        if (x.title.equals(r.title)) {
                            x.ts = System.currentTimeMillis();
                        }
                    }
                    store.rows(Store.KEY_WORKSPACE, all);
                    reloadWorkspaces();
                    toast("已记为最近使用");
                    return true;
                }
            });
        }

        @Override
        public int getItemCount() {
            return wsShown.size();
        }
    }
}
