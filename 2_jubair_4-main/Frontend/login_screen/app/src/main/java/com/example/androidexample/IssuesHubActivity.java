package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

/**
 * Hub activity for issue-related actions.
 * Allows roommates to either report a new issue or view their existing issues.
 */
public class IssuesHubActivity extends AppCompatActivity {

    private Button btnReportIssue;
    private Button btnViewMyIssues;
    private Button btnBack;
    private TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_issues_hub);

        tokenManager = new TokenManager(this);

        if (!tokenManager.isLoggedIn()) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
        setupClickListeners();
    }

    private void initializeViews() {
        btnReportIssue = findViewById(R.id.btnReportIssue);
        btnViewMyIssues = findViewById(R.id.btnViewMyIssues);
        btnBack = findViewById(R.id.btnBackFromIssuesHub);
    }

    private void setupClickListeners() {
        btnReportIssue.setOnClickListener(v -> {
            Intent intent = new Intent(IssuesHubActivity.this, SubmitIssueActivity.class);
            startActivity(intent);
        });

        btnViewMyIssues.setOnClickListener(v -> {
            Intent intent = new Intent(IssuesHubActivity.this, MyIssuesActivity.class);
            startActivity(intent);
        });

        btnBack.setOnClickListener(v -> finish());
    }
}

