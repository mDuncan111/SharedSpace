package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import java.util.Random;

public class CounterActivity extends AppCompatActivity {

    private TextView numberTxt; // define number textview variable
    private Button increaseBtn; // define increase button variable
    private Button decreaseBtn; // define decrease button variable
    private Button backBtn;     // define back button variable

    private TextView correct; // higher/lower/correct text

    private int counter = 0;    // counter variable
    private int rando; // random number for game

    private int numOfTries = 3; //tries to guess

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // random number for game
        Random rand = new Random();
        rando = rand.nextInt(20); // bounded to 20 or lower
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_counter);

        /* initialize UI elements */
        numberTxt = findViewById(R.id.number);
        correct = findViewById(R.id.correcter);
        increaseBtn = findViewById(R.id.counter_increase_btn);
        decreaseBtn = findViewById(R.id.counter_decrease_btn);
        backBtn = findViewById(R.id.counter_back_btn);

        // text gradient
        Shader shader = new LinearGradient(
                0, 0, 0, numberTxt.getTextSize(),
                new int[]{ Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW },
                null,
                Shader.TileMode.MIRROR
        );
        numberTxt.getPaint().setShader(shader);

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

        /* when back btn is pressed, switch back to MainActivity */
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                numOfTries--; // lowers number of tries
                if (rando > counter){
                    correct.setText("Too Low!");
                }
                else if (rando < counter){
                    correct.setText("Too High!");
                }
                else {
                    correct.setText("You guessed correctly!");
                    Intent intent = new Intent(CounterActivity.this, MainActivity.class);
                    intent.putExtra("NUM", String.valueOf(rando));  // key-value to pass to the MainActivity
                    intent.putExtra("YOU", String.valueOf(counter)); // key-value for secondary text on MainActivity
                    startActivity(intent);
                }
                if (numOfTries == 0){
                    Intent intent = new Intent(CounterActivity.this, MainActivity.class);
                    intent.putExtra("NUM", String.valueOf(rando));  // key-value to pass to the MainActivity
                    intent.putExtra("YOU", String.valueOf(counter)); // key-value for secondary text on MainActivity
                    startActivity(intent);
            }}
        });

    }
}