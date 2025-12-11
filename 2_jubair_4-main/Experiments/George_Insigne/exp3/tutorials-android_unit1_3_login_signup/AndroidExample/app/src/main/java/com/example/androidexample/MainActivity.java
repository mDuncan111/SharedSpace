package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.EditText;
import java.util.Random;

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

/* George Insigne Experiment 3 */
public class MainActivity extends AppCompatActivity {

    private TextView messageText;   // define message textview variable
    private TextView usernameText;  // define username textview variable
    private TextView codespotText;  // define code spot textview variable
    private Button loginButton;     // define login button variable
    private Button signupButton;    // define signup button variable
    private Button logoutButton;    // define sign out button variable
    private EditText codeEditText;  // define code edittext variable
    private boolean loggingOut = false;     // boolean that determines if user is logging out
    private String secret = "code";         // string for showing secret code

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);             // link to Main activity XML

        /* initialize UI elements */
        messageText = findViewById(R.id.main_msg_txt);      // link to message textview in the Main activity XML
        usernameText = findViewById(R.id.main_username_txt);// link to username textview in the Main activity XML
        loginButton = findViewById(R.id.main_login_btn);    // link to login button in the Main activity XML
        signupButton = findViewById(R.id.main_signup_btn);  // link to signup button in the Main activity XML
        logoutButton = findViewById(R.id.main_logout_btn);  // link to logout button in the Main activity XML
        codeEditText = findViewById(R.id.code_edt);         // link to code edittext in the Main activity XML
        codespotText = findViewById(R.id.codespot_msg_txt); // link to code spot textview in the Main activity XML

        /* extract data passed into this activity from another activity */
        Bundle extras = getIntent().getExtras();
        if(extras == null) {
            messageText.setText("Home Page");
            usernameText.setVisibility(View.INVISIBLE);             // set username text invisible initially
            logoutButton.setVisibility(View.INVISIBLE);             // set logout button invisible initially
            codeEditText.setVisibility(View.INVISIBLE);             // set code edittext invisible initially
            codespotText.setText("");                               // set code spot text empty initially
        } else {
            messageText.setText("Welcome");
            usernameText.setText(extras.getString("USERNAME"));// this will come from LoginActivity
            loginButton.setVisibility(View.INVISIBLE);              // set login button invisible
            signupButton.setVisibility(View.INVISIBLE);             // set signup button invisible
            codeEditText.setVisibility(View.INVISIBLE);             // set code edittext invisible
            codespotText.setText("");                               // set code spot text empty

            Random rand = new Random();
            secret = "" + (rand.nextInt(900000) + 100000);   // generate code for logging out
        }

        /* click listener on login button pressed */
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                /* when login button is pressed, use intent to switch to Login Activity */
                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                startActivity(intent);
            }
        });

        /* click listener on signup button pressed */
        signupButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                /* when signup button is pressed, use intent to switch to Signup Activity */
                Intent intent = new Intent(MainActivity.this, SignupActivity.class);
                startActivity(intent);
            }
        });

        /* click listener on logout button pressed */
        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                /* when logout button is pressed, ask for code, logout if entered */
                loggingOut = true;

                if (loggingOut) {
                    messageText.setText("Enter code to log out");
                    codeEditText.setVisibility(View.VISIBLE);
                    codespotText.setText(secret);

                    /* grab code from user input */
                    String code = codeEditText.getText().toString();

                    /* when pressed and code is entered, bring Main activity to initial state */
                    if (code.equals(secret)) {
                        messageText.setText("Home Page");
                        usernameText.setVisibility(View.INVISIBLE);
                        logoutButton.setVisibility(View.INVISIBLE);
                        codeEditText.setVisibility(View.INVISIBLE);
                        loginButton.setVisibility(View.VISIBLE);
                        signupButton.setVisibility(View.VISIBLE);
                        codespotText.setText("");
                        loggingOut = false;
                    }
                }
            }
        });
    }
}