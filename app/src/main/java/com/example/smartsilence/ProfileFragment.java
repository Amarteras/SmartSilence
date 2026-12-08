package com.example.smartsilence;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;

public class ProfileFragment extends Fragment {

    TextView tvName, tvMatric, tvEmail, tvPhone, tvCourse;
    View btnSettings, btnEdit, btnLogout;
    DatabaseHelper db;
    String email;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_profile, container, false);

        tvName = v.findViewById(R.id.name);
        tvMatric = v.findViewById(R.id.matric);
        tvEmail = v.findViewById(R.id.email);
        tvPhone = v.findViewById(R.id.phone);
        tvCourse = v.findViewById(R.id.course);

        // DO NOT redeclare with View again
        btnSettings = v.findViewById(R.id.btnSettings);
        btnEdit = v.findViewById(R.id.btnEditProfile);
        btnLogout = v.findViewById(R.id.logoutBtn);

        db = new DatabaseHelper(requireContext());

        SharedPreferences prefs = requireActivity().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        email = prefs.getString("email", null);

        if (email == null) {
            Toast.makeText(requireContext(), "User not logged in", Toast.LENGTH_LONG).show();
        } else {
            loadProfile();
        }

        btnEdit.setOnClickListener(x -> openEditDialog());

        btnLogout.setOnClickListener(x -> {
            prefs.edit().clear().apply();
            startActivity(new Intent(requireContext(), LoginActivity.class));
            requireActivity().finish();
        });

        btnSettings.setOnClickListener(vv -> {
            NavHostFragment.findNavController(ProfileFragment.this)
                    .navigate(R.id.settingsFragment);
        });

        return v;
    }

    private void loadProfile() {
        Cursor c = db.getStudentByEmail(email);

        if (c != null && c.moveToFirst()) {
            tvName.setText(getSafe(c, "name"));
            tvMatric.setText(getSafe(c, "matric_no"));
            tvEmail.setText(getSafe(c, "email"));
            tvPhone.setText(getSafe(c, "phone"));
            tvCourse.setText(getSafe(c, "course"));
            c.close();
        }
    }

    private String getSafe(Cursor c, String col) {
        int i = c.getColumnIndex(col);
        if (i == -1 || c.isNull(i)) return "-";
        return c.getString(i);
    }


    private void openEditDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_profile, null);
        dialog.setContentView(v);

        EditText etName = v.findViewById(R.id.et_name);
        EditText etMatric = v.findViewById(R.id.et_matric);
        EditText etPhone = v.findViewById(R.id.et_phone);
        EditText etCourse = v.findViewById(R.id.et_course);
        EditText etPassword = v.findViewById(R.id.et_password);
        Button btnSave = v.findViewById(R.id.btn_save);
        Button btnCancel = v.findViewById(R.id.btn_cancel);

        Cursor c = db.getStudentByEmail(email);
        if (c != null && c.moveToFirst()) {
            etName.setText(getSafe(c, "name"));
            etMatric.setText(getSafe(c, "matric_no"));
            etPhone.setText(getSafe(c, "phone"));
            etCourse.setText(getSafe(c, "course"));
            c.close();
        }

        btnSave.setOnClickListener(x -> {
            db.updateStudentProfile(
                    email,
                    etName.getText().toString(),
                    etMatric.getText().toString(),
                    etPhone.getText().toString(),
                    etCourse.getText().toString()
            );

            if (!etPassword.getText().toString().isEmpty()) {
                db.updatePassword(email, etPassword.getText().toString());
            }

            loadProfile();
            dialog.dismiss();
            Toast.makeText(requireContext(), "Profile updated", Toast.LENGTH_SHORT).show();
        });

        btnCancel.setOnClickListener(x -> dialog.dismiss());
        dialog.show();
    }
}
