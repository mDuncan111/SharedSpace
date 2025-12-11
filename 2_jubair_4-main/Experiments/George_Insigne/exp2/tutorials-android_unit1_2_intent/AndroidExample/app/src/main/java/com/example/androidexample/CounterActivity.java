package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.graphics.Color;
import java.util.Random;

public class CounterActivity extends AppCompatActivity {

    private TextView numberTxt; // define number textview variable
    private TextView attemptTxt;// define attempt textview variable
    private Button increaseBtn; // define increase button variable
    private Button decreaseBtn; // define decrease button variable
    private Button ruleBtn;     // define rule button variable
    private Button backBtn;     // define back button variable

    private int counter = 0;    // counter variable
    private int ruleConstant;   // number used in rule
    private int ruleAction;     // operation used in rule
    private int attemptsLeft = 3;   // amount of attempts left
    private String ruleStatement;   // text which has the rule

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_counter);

        /* generate random values and rule statement */
        Random rand = new Random();
        ruleConstant = rand.nextInt(10) + 1; //number from 1 to 10
        ruleAction = rand.nextInt(3); //+, -, or *
        if (ruleAction == 0) {
            ruleStatement = "x + " + ruleConstant;
        } else if (ruleAction == 1) {
            ruleStatement = "x - " + ruleConstant;
        } else {
            ruleStatement = "x * " + ruleConstant;
        }

        /* initialize UI elements */
        numberTxt = findViewById(R.id.number);
        attemptTxt = findViewById(R.id.attemptText);
        increaseBtn = findViewById(R.id.counter_increase_btn);
        decreaseBtn = findViewById(R.id.counter_decrease_btn);
        ruleBtn = findViewById(R.id.rule_btn);
        backBtn = findViewById(R.id.counter_back_btn);

        /* when increase btn is pressed, counter++, reset number textview */
        increaseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                numberTxt.setText(String.valueOf(++counter));
            }
        });

        /* when decrease btn is pressed, counter--, reset number textview */
        decreaseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                numberTxt.setText(String.valueOf(--counter));
            }
        });

        /* when rule btn is pressed, apply rule if there are attempts,
        --attemptsLeft, reset number textview */
        ruleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (attemptsLeft > 0) {
                    --attemptsLeft;
                    if (ruleAction == 0) {
                        counter = counter + ruleConstant;
                        numberTxt.setText(String.valueOf(counter));
                    } else if (ruleAction == 1) {
                        counter = counter - ruleConstant;
                        numberTxt.setText(String.valueOf(counter));
                    } else {
                        counter = counter * ruleConstant;
                        numberTxt.setText(String.valueOf(counter));
                    }
                    attemptTxt.setText(attemptsLeft + " attempts left!");
                } else {
                    attemptTxt.setTextColor(Color.RED);
                    ruleBtn.setText("-");
                }
            }
        });

        /* when back btn is pressed, switch back to MainActivity */
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(CounterActivity.this, MainActivity.class);
                intent.putExtra("NUM", ruleStatement);  // key-value to pass to the MainActivity
                startActivity(intent);
            }
        });

    }
}