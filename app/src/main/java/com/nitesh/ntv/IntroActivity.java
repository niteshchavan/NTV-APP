package com.nitesh.ntv;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class IntroActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_intro);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        // Ensure the status bar is visible


        ImageButton tvButton = findViewById(R.id.live_tv);
        ImageButton ytButton = findViewById(R.id.youtube_dl);
        ImageButton yt_download = findViewById(R.id.yt_download);
        ImageButton musicPlayerButton = findViewById(R.id.music_player);

        tvButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Navigate to MainActivity
                Intent intent = new Intent(IntroActivity.this, MainActivity.class);
                startActivity(intent);
                finish(); // Close IntroActivity so the user can't go back to it
            }

        });
        ytButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Navigate to MainActivity
                Intent intent = new Intent(IntroActivity.this, YoutubeDLP.class);
                startActivity(intent);
                finish(); // Close IntroActivity so the user can't go back to it
            }

        });
        yt_download.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Navigate to MainActivity
                Intent intent = new Intent(IntroActivity.this, YTDownloads.class);
                startActivity(intent);
                finish(); // Close IntroActivity so the user can't go back to it
            }

        });

        musicPlayerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Explicitly launch the main activity of HeyTap Music
                Intent intent = new Intent();
                intent.setClassName("com.heytap.music", "com.allsaints.music.MainActivity");

                try {
                    startActivity(intent);
                } catch (Exception e) {
                    // Handle the case where the app or activity is not available
                    Toast.makeText(IntroActivity.this, "HeyTap Music app is not installed or cannot be opened", Toast.LENGTH_SHORT).show();
                    e.printStackTrace();
                }
            }
        });



    }
}
