package com.qishu.launcher;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 首页：入口 + 本机整理。不代你对话。 */
public class HomeFragment extends Fragment {

    private static final String[] MODES = {"标准模式", "PTC 模式", "极简模式", "创造模式"};

    private Store store;
    private TextView loginState;
    private TextView wsLabel;
    private TextView modeLabel;
    private EditText input;
    private View attachRow;
    private TextView attachText;
    private String attachPath = "";

    private ActivityResultLauncher<String> imagePicker;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle saved) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(View v, Bundle saved) {
        store = Store.get(requireContext());
        loginState = v.findViewById(R.id.login_state);
        wsLabel = v.findViewById(R.id.pick_workspace);
        modeLabel = v.findViewById(R.id.pick_mode);
        input = v.findViewById(R.id.input_box);
        attachRow = v.findViewById(R.id.attach_row);
        attachText = v.findViewById(R.id.attach_text);

        imagePicker = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                saveAttachment(uri);
            }
        });

        v.findViewById(R.id.btn_attach).setOnClickListener(x -> imagePicker.launch("image/*"));

        v.findViewById(R.id.btn_send).setOnClickListener(x -> send());
        v.findViewById(R.id.btn_open_official).setOnClickListener(x ->
                act().openOfficial(store.harnessUrl()));
        v.findViewById(R.id.btn_clear_login).setOnClickListener(x -> {
            act().markLogin(0L);
            refresh();
            act().toast("已清除本机登录标记");
        });

        wsLabel.setOnClickListener(x -> pickWorkspace());
        modeLabel.setOnClickListener(x -> pickMode());

        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private MainActivity act() {
        return (MainActivity) requireActivity();
    }

    private void refresh() {
        String ws = store.currentWorkspace();
        wsLabel.setText(ws == null || ws.isEmpty() ? "选择工作区" : ws);
        modeLabel.setText(store.currentMode());
        long ts = store.getLng("login_ts", 0L);
        if (ts > 0L) {
            String when = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date(ts));
            loginState.setText("本机登录标记：" + when + "（你自己确认的时间）");
        } else {
            loginState.setText("本机登录标记：无");
        }
    }

    private void pickWorkspace() {
        final List<Row> all = store.rows(Store.KEY_WORKSPACE);
        if (all.isEmpty()) {
            act().toast("还没有工作区，先去工作区页新建");
            return;
        }
        String[] names = new String[all.size()];
        for (int i = 0; i < all.size(); i++) {
            names[i] = all.get(i).title;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("选择工作区")
                .setItems(names, (d, w) -> {
                    store.currentWorkspace(names[w]);
                    refresh();
                })
                .show();
    }

    private void pickMode() {
        new AlertDialog.Builder(requireContext())
                .setTitle("运行模式")
                .setItems(MODES, (d, w) -> {
                    store.currentMode(MODES[w]);
                    refresh();
                })
                .show();
    }

    private void send() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            act().toast("先写点什么");
            return;
        }
        String ws = store.currentWorkspace();
        StringBuilder sb = new StringBuilder();
        if (ws != null && !ws.isEmpty()) {
            sb.append("【工作区：").append(ws).append("】\n");
        }
        sb.append(text);
        if (!attachPath.isEmpty()) {
            sb.append("\n（附件已存本机：").append(attachPath).append("，请在官方页面上传）");
        }
        final String payload = sb.toString();
        if (store.getBool("confirm_send", false)) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("确认发送内容")
                    .setMessage(payload)
                    .setPositiveButton("复制并打开官方页面", (d, w) -> act().copyThenOpen(payload))
                    .setNegativeButton("取消", null)
                    .show();
        } else {
            act().copyThenOpen(payload);
        }
    }

    /** 把选中的图片复制进应用私有目录，仅本机留存。 */
    private void saveAttachment(Uri uri) {
        try {
            File dir = new File(requireContext().getFilesDir(), "attach");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String name = "img_" + System.currentTimeMillis() + ".jpg";
            File out = new File(dir, name);
            InputStream in = requireContext().getContentResolver().openInputStream(uri);
            if (in == null) {
                act().toast("读取图片失败");
                return;
            }
            OutputStream os = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                os.write(buf, 0, n);
            }
            os.flush();
            os.close();
            in.close();
            attachPath = out.getAbsolutePath();
            attachRow.setVisibility(View.VISIBLE);
            attachText.setText("已保存：" + name + "（" + out.length() / 1024 + " KB）");
            act().toast("图片只留在本机，上传请在官方页面完成");
        } catch (Exception e) {
            act().toast("保存失败：" + e.getMessage());
        }
    }
}
