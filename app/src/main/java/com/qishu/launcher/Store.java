package com.qishu.launcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** 本机存储。不联网、不上传，所有条目都留在应用私有目录。 */
public class Store {

    public static final String PREF = "qishu_store";

    public static final String KEY_WORKSPACE = "workspaces";
    public static final String KEY_PLUGIN = "plugins";
    public static final String KEY_TASK = "tasks";
    public static final String KEY_FEEDBACK = "feedback";
    public static final String KEY_SESSION = "sessions";

    public static final String DEF_URL = "https://www.deepseek.com/harness/";
    public static final String DEF_LOGIN_URL = "https://www.deepseek.com/harness/";

    private static Store instance;

    private final SharedPreferences sp;

    public static Store get(Context c) {
        if (instance == null) {
            instance = new Store(c.getApplicationContext());
        }
        return instance;
    }

    private Store(Context c) {
        sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public String getStr(String k, String def) {
        return sp.getString(k, def);
    }

    public void setStr(String k, String v) {
        sp.edit().putString(k, v).apply();
    }

    public boolean getBool(String k, boolean def) {
        return sp.getBoolean(k, def);
    }

    public void setBool(String k, boolean v) {
        sp.edit().putBoolean(k, v).apply();
    }

    public long getLng(String k, long def) {
        return sp.getLong(k, def);
    }

    public void setLng(String k, long v) {
        sp.edit().putLong(k, v).apply();
    }

    public List<Row> rows(String key) {
        return Row.unpack(getStr(key, "[]"));
    }

    public void rows(String key, List<Row> list) {
        setStr(key, Row.pack(list));
    }

    public String harnessUrl() {
        String u = getStr("url", DEF_URL);
        return u == null || u.trim().isEmpty() ? DEF_URL : u.trim();
    }

    public String loginUrl() {
        String u = getStr("login_url", DEF_LOGIN_URL);
        return u == null || u.trim().isEmpty() ? DEF_LOGIN_URL : u.trim();
    }

    public String currentWorkspace() {
        return getStr("current_ws", "");
    }

    public void currentWorkspace(String name) {
        setStr("current_ws", name);
    }

    public String currentMode() {
        return getStr("mode", "标准模式");
    }

    public void currentMode(String m) {
        setStr("mode", m);
    }

    /** 首次运行时写入内置内容，之后不再覆盖用户改动。 */
    public void seed() {
        if (getBool("seeded", false)) {
            return;
        }

        List<Row> ws = new ArrayList<>();
        ws.add(new Row("ws_default", "默认工作区", "日常问答与资料整理", "整理资料、分析表格、写汇报"));
        ws.add(new Row("ws_code", "代码项目", "仓库重构与调试", "读代码、改问题、跑测试"));
        ws.add(new Row("ws_data", "数据分析", "表格与报表", "补同比环比、出汇总视图"));
        rows(KEY_WORKSPACE, ws);

        List<Row> pl = new ArrayList<>();
        pl.add(new Row("p_search", "联网检索", "会话内搜索资料并附来源链接", "搜索前先确认口径，结论必须可溯源"));
        pl.add(new Row("p_fs", "文件读写", "在工作区内读写文档与代码文件", "改动前建议先要求它列出计划"));
        pl.add(new Row("p_sheet", "表格分析", "透视、汇总、同比环比", "数值口径要写清楚，避免混用"));
        pl.add(new Row("p_timer", "定时任务", "把重复工作排成计划任务", "真正的定时执行在官方 Harness 侧完成"));
        pl.add(new Row("p_vision", "图片解读", "用多模态模型看图说明", "图片由你在官方页面上传"));
        pl.add(new Row("p_shell", "代码执行", "运行脚本并回收结果", "涉及删除类命令务必人工确认"));
        pl.add(new Row("p_sub", "子代理", "拆分任务并行处理", "适合批量、可并行的机械活"));
        pl.add(new Row("p_market", "插件市场", "安装与替换社区插件", "第三方插件自行评估风险"));
        rows(KEY_PLUGIN, pl);

        List<Row> tk = new ArrayList<>();
        Row t1 = new Row("t_week", "每周 AI 动态周报", "每周四 16:00",
                "整理上周四到本周四的 AI 行业要点，分模型、产品、开源生态三节，"
                        + "每条附来源链接，传闻类标注可信度，无实质进展的小节直接说明。交付用 Markdown。");
        Row t2 = new Row("t_daily", "每日待办汇总", "每天 08:30",
                "把昨天的完成项和今天的重点列成清单，按重要度排序，"
                        + "超过 8 项时合并同类项，末尾给一句今天最该先做的事。");
        Row t3 = new Row("t_month", "每月用量整理", "每月 1 日 09:00",
                "汇总上月各工作区的产出与用量，指出重复劳动的环节，"
                        + "给出两个可以省下来的步骤，不要泛泛建议。");
        tk.add(t1);
        tk.add(t2);
        tk.add(t3);
        rows(KEY_TASK, tk);

        List<Row> se = new ArrayList<>();
        se.add(new Row("s_hello", "启枢已就绪", "入口与整理，不代你对话", ""));
        rows(KEY_SESSION, se);

        setBool("seeded", true);
    }
}
