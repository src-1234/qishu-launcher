package com.qishu.launcher;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

/** 设置页：入口地址与本机行为偏好。 */
public class SettingsFragment extends Fragment {

    private Store store;
    private EditText url;
    private EditText loginUrl;
    private SwitchCompat sideOpen;
    private SwitchCompat confirmSend;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle saved) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(View v, Bundle saved) {
        store = Store.get(requireContext());
        url = v.findViewById(R.id.set_url);
        loginUrl = v.findViewById(R.id.set_login_url);
        sideOpen = v.findViewById(R.id.set_auto_open);
        confirmSend = v.findViewById(R.id.set_confirm);

        url.setText(store.harnessUrl());
        loginUrl.setText(store.loginUrl());
        sideOpen.setChecked(store.getBool("side_open", true));
        confirmSend.setChecked(store.getBool("confirm_send", false));

        v.findViewById(R.id.save_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                String u = url.getText().toString().trim();
                String l = loginUrl.getText().toString().trim();
                if (!u.startsWith("http") || !l.startsWith("http")) {
                    ((MainActivity) requireActivity()).toast("地址要以 http:// 或 https:// 开头");
                    return;
                }
                store.setStr("url", u);
                store.setStr("login_url", l);
                store.setBool("side_open", sideOpen.isChecked());
                store.setBool("confirm_send", confirmSend.isChecked());
                ((MainActivity) requireActivity()).toast("已保存到本机");
            }
        });
    }
}
