package com.example.smartsilence;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import android.os.Bundle;
import android.widget.*;
import android.content.Intent;

public class SignupActivity extends AppCompatActivity {

    EditText emailField, passwordField;
    Button signupBtn;
    TextView txtLoginLink;
    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        
        setContentView(R.layout.activity_signup);

        emailField = findViewById(R.id.emailField);
        passwordField = findViewById(R.id.passwordField);
        signupBtn = findViewById(R.id.signupBtn);
        txtLoginLink = findViewById(R.id.txtLoginLink);
        db = new DatabaseHelper(this);

        txtLoginLink.setOnClickListener(v -> {
            startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            finish();
        });

        signupBtn.setOnClickListener(v -> {
            String email = emailField.getText().toString().trim();
            String password = passwordField.getText().toString().trim();

            if (db.registerStudent(email, password)) {
                Toast.makeText(this, "Registered successfully", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Email already registered", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
