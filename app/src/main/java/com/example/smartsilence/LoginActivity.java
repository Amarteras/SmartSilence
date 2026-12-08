package com.example.smartsilence;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import android.os.Bundle;
import android.widget.*;
import android.content.*;
import android.database.Cursor;

public class LoginActivity extends AppCompatActivity {

    EditText emailField, passwordField;
    Button loginBtn, signinBtn;
    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        
        setContentView(R.layout.activity_login);

        emailField = findViewById(R.id.emailField);
        passwordField = findViewById(R.id.passwordField);
        loginBtn = findViewById(R.id.loginBtn);
        signinBtn = findViewById(R.id.signinBtn);
        db = new DatabaseHelper(this);

        loginBtn.setOnClickListener(v -> {
            String inputEmail = emailField.getText().toString().trim();
            String inputPassword = passwordField.getText().toString().trim();

            if (inputEmail.isEmpty() || inputPassword.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // ===== Dummy login for testing =====
            String dummyEmail = "test@gmail.com";
            String dummyPassword = "123456";

            if (inputEmail.equals(dummyEmail) && inputPassword.equals(dummyPassword)) {
                saveUserSession(inputEmail);
                Toast.makeText(this, "Logged in as test user", Toast.LENGTH_SHORT).show();
                startMainActivity();
                return;
            }

            // ===== Real login from SQLite =====
            Cursor cursor = db.loginStudent(inputEmail, inputPassword);
            if (cursor != null && cursor.moveToFirst()) {
                saveUserSession(inputEmail);
                Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
                cursor.close();
                startMainActivity();
            } else {
                Toast.makeText(this, "Invalid email or password", Toast.LENGTH_SHORT).show();
            }
        });

        signinBtn.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, SignupActivity.class);
            startActivity(intent);
        });
    }

    private void saveUserSession(String email) {
        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        prefs.edit().putString("email", email).apply();
    }

    private void startMainActivity() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
