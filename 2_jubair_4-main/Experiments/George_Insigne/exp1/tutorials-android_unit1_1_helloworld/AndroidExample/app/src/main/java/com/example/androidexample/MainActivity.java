package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.graphics.Color;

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

/* George Insigne Experiment 1 */
public class MainActivity extends AppCompatActivity {

    private TextView messageText; // define message textview variable
    private TextView nextText;
    private Button mainButton;
    private Button resetButton;
    private String manyIs = "i";
    private String leftPart = "H";
    private String rightPart = " World";
    private int messageSize = 80;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);             // link to Main activity XML

        /* initialize UI elements */
        messageText = findViewById(R.id.main_msg_txt);      // link to message textview in the Main activity XML
        messageText.setText("Hi World");
        messageText.setTextColor(Color.MAGENTA);
        messageText.setTextSize(messageSize);

        nextText = findViewById(R.id.next_msg_txt);         // link to message textview in the Main activity XML
        nextText.setText("what's going on");
        nextText.setTextColor(Color.BLUE);

        mainButton = findViewById(R.id.main_button);        // link to button in the Main activity XML
        mainButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                manyIs = manyIs + "i";
                --messageSize;
                messageText.setTextSize(messageSize);
                messageText.setText(leftPart.concat(manyIs).concat(rightPart));
                if (messageSize < 1) {
                    nextText.setText("now it's gone");
                } else {
                    nextText.setText("");
                }
            }
        });

        resetButton = findViewById(R.id.reset_button);      // link to button in the Main activity XML
        resetButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                messageText.setTextColor(Color.GREEN);
                messageText.setText("Pineapple!");
                leftPart = "P";
                manyIs = "i";
                rightPart = "neapple!";
                messageSize = 70;
                messageText.setTextSize(messageSize);
                nextText.setText("");
                resetButton.setText("Fix it?");
            }
        });
    }
}