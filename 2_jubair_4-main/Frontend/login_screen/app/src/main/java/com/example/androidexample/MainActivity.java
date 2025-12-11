package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import org.w3c.dom.Text;

/*

1. To run this project, open the directory "Android Example", otherwise it may not recognize the file structure properly

2. Ensure you are using a compatible version of gradle, to do so you need to check 2 files.

    AndroidExample/Gradle Scripts/build.gradle
    Here, you will have this block of code. Ensure it is set to a compatible version,
    in this case 8.12.2 should be sufficient:
        plugins {
            id 'com.android.application' version '8.12.2' apply false
        }

    Gradle Scripts/gradle-wrapper.properties

3. This file is what actually determines the Gradle version used, 8.13 should be sufficient.
    "distributionUrl=https\://services.gradle.org/distributions/gradle-8.13-bin.zip" ---Edit the version if needed

4. You might be instructed by the plugin manager to upgrade plugins, accept it and you may execute the default selected options.

5. Press "Sync project with gradle files" located at the top right of Android Studio,
   once this is complete you will be able to run the app

   This version is compatible with both JDK 17 and 21. The Java version you want to use can be
   altered in Android Studio->Settings->Build, Execution, Deployment->Build Tools->Gradle

 */


/**
 * Main landing page activity.
 * Displays the app welcome screen and provides navigation to login/signup.
 * Automatically redirects to HomeScreen if a valid token exists.
 */
public class MainActivity extends AppCompatActivity {

    private TextView messageText;   // define message textview variable
    private TextView usernameText;  // define username textview variable
    private Button loginButton;     // define login button variable
    private Button signupButton;    // define signup button variable

    private TokenManager tokenManager;

    /**
     * Initializes the main activity, checks for existing valid tokens,
     * and sets up the welcome screen.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);             // We need to set content view first

        // Initialize UI elements
        messageText = findViewById(R.id.main_msg_txt);
        usernameText = findViewById(R.id.main_username_txt);
        loginButton = findViewById(R.id.main_login_btn);
        signupButton = findViewById(R.id.main_signup_btn);

        // Initialize TokenManager and check for existing valid token
        tokenManager = new TokenManager(this);
        if (tokenManager.isLoggedIn()) {
            tokenManager.validateToken(isValid -> {
                if (isValid) {
                    // If token is valid, redirect to HomeScreen
                    Intent intent = new Intent(MainActivity.this, HomeScreen.class);
                    intent.putExtra("EMAIL", tokenManager.getEmail());
                    intent.putExtra("NAME", tokenManager.getName());
                    intent.putExtra("ROLE", tokenManager.getRole());
                    startActivity(intent);
                    finish();
                } else {
                    // If token is invalid, show the main screen
                    setupMainScreen();
                }
            });
        } else {
            // No token, show the main screen
            setupMainScreen();
        }
    }

    /**
     * Sets up the main screen UI with styled text and button listeners.
     */
    private void setupMainScreen() {
        String firstPart = "Shared";
        String secondPart = "Space";

        SpannableStringBuilder builder = new SpannableStringBuilder();

        int firstColor = Color.parseColor("#00E6FF");
        ForegroundColorSpan colorSpan1 = new ForegroundColorSpan(firstColor);
        builder.append(firstPart, colorSpan1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        int desiredColor = Color.parseColor("#4C4D7D");
        ForegroundColorSpan colorSpan = new ForegroundColorSpan(desiredColor);
        builder.append(secondPart, colorSpan, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        messageText.setText(builder);
        usernameText.setVisibility(View.INVISIBLE);
        loginButton.setVisibility(View.VISIBLE);
        signupButton.setVisibility(View.VISIBLE);

        // Set up click listeners
        loginButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            startActivity(intent);
        });

        signupButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SignupActivity.class);
            startActivity(intent);
        });
    }
}