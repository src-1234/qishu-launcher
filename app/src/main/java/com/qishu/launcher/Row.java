package com.qishu.launcher;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 一条本地数据：工作区 / 插件 / 自动化任务 / 反馈。全部只存本机。 */
public class Row {

    public String id = "";
    public String title = "";
    public String sub = "";
    public String body = "";
    public boolean on = true;
    public long ts = 0L;

    public Row() {
    }

    public Row(String id, String title, String sub, String body) {
        this.id = id;
        this.title = title;
        this.sub = sub;
        this.body = body;
        this.ts = System.currentTimeMillis();
    }

    public JSONObject toJson() throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("title", title);
        o.put("sub", sub);
        o.put("body", body);
        o.put("on", on);
        o.put("ts", ts);
        return o;
    }

    public static Row fromJson(JSONObject o) {
        Row r = new Row();
        r.id = o.optString("id");
        r.title = o.optString("title");
        r.sub = o.optString("sub");
        r.body = o.optString("body");
        r.on = o.optBoolean("on", true);
        r.ts = o.optLong("ts");
        return r;
    }

    public static String pack(List<Row> rows) {
        try {
            JSONArray a = new JSONArray();
            for (Row r : rows) {
                a.put(r.toJson());
            }
            return a.toString();
        } catch (Exception e) {
            return "[]";
        }
    }

    public static List<Row> unpack(String json) {
        List<Row> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(json == null || json.isEmpty() ? "[]" : json);
            for (int i = 0; i < a.length(); i++) {
                out.add(fromJson(a.getJSONObject(i)));
            }
        } catch (Exception e) {
            // 数据损坏时返回空列表，不崩溃
        }
        return out;
    }
}
