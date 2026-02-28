package com.nitesh.ntv;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.PowerManager;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.DividerItemDecoration;


import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


public class YTDownloads extends AppCompatActivity {

    private static final String TAG = "Downloads";
    private RecyclerView recyclerView;
    private PlayerView playerView;
    private ExoPlayer player;
    private PowerManager.WakeLock wakeLock;
    private static MediaSession mediaSession;
    private VideoAdapter videoAdapter;
    PlaybackState.Builder stateBuilder;
    private List<File> videoList = new ArrayList<>();
    private int currentPlayingIndex = -1;
    private static final String PREF_NAME = "player_prefs";
    private static final String KEY_INDEX = "last_index";
    private static final String KEY_POSITION = "last_position";
    private static final String KEY_PLAY_WHEN_READY = "last_play_when_ready";
    private File currentDirectory;

    public void onFullscreenClicked(View view) {
        int orientation = getResources().getConfiguration().orientation;
        if (orientation == Configuration.ORIENTATION_PORTRAIT) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            // Set PlayerView to fullscreen size
            ViewGroup.LayoutParams params = playerView.getLayoutParams();
            params.width = ViewGroup.LayoutParams.MATCH_PARENT;
            params.height = ViewGroup.LayoutParams.MATCH_PARENT;
            playerView.setLayoutParams(params);
            // Hide system bars for a more immersive experience (optional)
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            // Hide the RecyclerView
            findViewById(R.id.recycler_view).setVisibility(View.GONE);
            hideSystemUI();
        } else {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            // Reset PlayerView to original size (optional)
            ViewGroup.LayoutParams params = playerView.getLayoutParams();
            // Set your original width and height here (based on your layout)
            params.width = ViewGroup.LayoutParams.MATCH_PARENT;
            params.height = 700;

            playerView.setLayoutParams(params);
            // Show system bars again
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);

            // Show the RecyclerView
            findViewById(R.id.recycler_view).setVisibility(View.VISIBLE);
            showSystemUI();
        }
        // Acquire wake lock to keep screen on during playback
        //PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        //wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyApp:AudioPlayback");
    }

    private int uiOptions;
    private void hideSystemUI() {
        View decorView = getWindow().getDecorView();
        uiOptions = decorView.getSystemUiVisibility();
        int newUiOptions = uiOptions;
        newUiOptions |= View.SYSTEM_UI_FLAG_LOW_PROFILE;
        newUiOptions |= View.SYSTEM_UI_FLAG_FULLSCREEN;
        newUiOptions |= View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
        newUiOptions |= View.SYSTEM_UI_FLAG_IMMERSIVE;
        newUiOptions |= View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        decorView.setSystemUiVisibility(newUiOptions);
    }
    private void showSystemUI() {
        View decorView = getWindow().getDecorView();
        uiOptions = decorView.getSystemUiVisibility();
        int newUiOptions = uiOptions;
        newUiOptions &= ~View.SYSTEM_UI_FLAG_LOW_PROFILE;
        newUiOptions &= ~View.SYSTEM_UI_FLAG_FULLSCREEN;
        newUiOptions &= ~View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
        newUiOptions &= ~View.SYSTEM_UI_FLAG_IMMERSIVE;
        newUiOptions &= ~View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        decorView.setSystemUiVisibility(newUiOptions);
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_yt_downloads);

        // Initialize RecyclerView
        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        playerView = findViewById(R.id.video_view);
        player = new ExoPlayer.Builder(this).build(); // Ensure player is initialized here
        playerView.setPlayer(player); // Attach the player to the PlayerView
// In onCreate(), after creating the player:
        player.addListener(new Player.Listener() {

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (mediaSession != null) {
                    int state;
                    if (playbackState == Player.STATE_READY) {
                        state = player.getPlayWhenReady() ?
                                PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED;
                    } else if (playbackState == Player.STATE_BUFFERING) {
                        state = PlaybackState.STATE_BUFFERING;
                    } else if (playbackState == Player.STATE_ENDED) {
                        state = PlaybackState.STATE_STOPPED;
                    } else {
                        state = PlaybackState.STATE_NONE;
                    }

                    stateBuilder.setState(state, player.getCurrentPosition(), 1.0f);
                    mediaSession.setPlaybackState(stateBuilder.build());
                }
            }

            @Override
            public void onMediaItemTransition(MediaItem mediaItem, int reason) {
                int newIndex = player.getCurrentMediaItemIndex();
                updateCurrentPlayingItem(newIndex);
            }
        });
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(PlaybackException error) {

                Toast.makeText(YTDownloads.this,
                        "Video format not supported. Skipping...",
                        Toast.LENGTH_SHORT).show();

                int nextIndex = player.getCurrentMediaItemIndex() + 1;

                if (nextIndex < videoList.size()) {

                    player.seekTo(nextIndex, 0);
                    player.prepare();                 // 🔥 VERY IMPORTANT
                    player.setPlayWhenReady(true);    // 🔥 Restart playback

                    updateCurrentPlayingItem(nextIndex);

                } else {
                    Toast.makeText(YTDownloads.this,
                            "No more supported videos",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        mediasessions();
        mediaSession.setActive(true);

        // Move permission check here
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 1001);
        } else {
            loadPlaylist();
        }

        // Add back button handling
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Start MainActivity when back is pressed
                Intent intent = new Intent(YTDownloads.this, IntroActivity.class);
                // Set flags to avoid going back to YTDownloads after navigating to MainActivity
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish(); // Optional: Finish current activity if you don't want it in the back stack
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadPlaylist();
            } else {
                Toast.makeText(this, "Storage permission required to view downloads",
                        Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void updateCurrentPlayingItem(int newIndex) {

        if (newIndex == RecyclerView.NO_POSITION || videoAdapter == null)
            return;

        currentPlayingIndex = newIndex;

        videoAdapter.setCurrentPlayingIndex(newIndex);

        LinearLayoutManager layoutManager =
                (LinearLayoutManager) recyclerView.getLayoutManager();

        if (layoutManager != null) {
            layoutManager.scrollToPositionWithOffset(
                    newIndex,
                    recyclerView.getHeight() / 3
            );
        }
    }

    private void savePlayerState() {
        if (player == null) return;

        SharedPreferences.Editor editor =
                getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();

        editor.putInt(KEY_INDEX, player.getCurrentMediaItemIndex());
        editor.putLong(KEY_POSITION, player.getCurrentPosition());
        editor.putBoolean(KEY_PLAY_WHEN_READY, player.getPlayWhenReady());
        editor.apply();
    }

    private void loadPlaylist() {

        if (currentDirectory == null) {
            currentDirectory = new File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "youtubedl-android"
            );
        }

        if (!currentDirectory.exists()) {
            currentDirectory.mkdirs();
        }

        File[] files = currentDirectory.listFiles();
        //File[] files = currentDirectory.listFiles(file -> true);

        if (files == null || files.length == 0) {
            Toast.makeText(this, "Folder is empty", Toast.LENGTH_SHORT).show();
            return;
        }

        Arrays.sort(files, (f1, f2) -> {
            if (f1.isDirectory() && !f2.isDirectory()) return -1;
            if (!f1.isDirectory() && f2.isDirectory()) return 1;
            return Long.compare(f2.lastModified(), f1.lastModified());
        });

        videoList.clear();
        videoList.addAll(Arrays.asList(files));

        videoAdapter = new VideoAdapter(videoList, this);
        recyclerView.setAdapter(videoAdapter);

        videoAdapter.setOnItemClickListener(position -> {
            File clickedFile = videoList.get(position);

            if (clickedFile.isDirectory()) {
                // 🔥 Enter folder
                currentDirectory = clickedFile;
                loadPlaylist();
            } else {
                // 🔥 Play video
                playVideo(clickedFile.getAbsolutePath());
            }
        });
    }


    private VideoAdapter.OnItemClickListener listener;

    public void setOnItemClickListener(VideoAdapter.OnItemClickListener listener) {
        this.listener = listener;
    }


    private void restorePlayerState() {

        if (player == null || videoList.isEmpty()) return;

        SharedPreferences prefs =
                getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        int savedIndex = prefs.getInt(KEY_INDEX, -1);
        long savedPosition = prefs.getLong(KEY_POSITION, 0);
        boolean playWhenReady =
                prefs.getBoolean(KEY_PLAY_WHEN_READY, false);

        if (savedIndex >= 0 && savedIndex < videoList.size()) {

            player.seekTo(savedIndex, savedPosition);
            player.setPlayWhenReady(playWhenReady);

            updateCurrentPlayingItem(savedIndex);
        }
    }

    public void playVideo(String videoPath) {

        if (TextUtils.isEmpty(videoPath) || videoList == null || player == null) {
            Toast.makeText(this, "Cannot play video", Toast.LENGTH_SHORT).show();
            return;
        }

        for (int i = 0; i < videoList.size(); i++) {

            if (videoList.get(i).getAbsolutePath().equals(videoPath)) {

                player.seekTo(i, 0);
                player.setPlayWhenReady(true);   // 🔥 ADD THIS

                updateCurrentPlayingItem(i);

                acquireWakeLock();
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

                break;
            }
        }
    }
    private void acquireWakeLock() {
        if (wakeLock == null) {
            PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyApp:AudioPlayback");
        }
        if (!wakeLock.isHeld()) {
            wakeLock.acquire();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (player != null) {
            player.release(); // Release the player to free up resources
            player = null;
            releaseWakeLock();
        }

        if (mediaSession != null) {
            mediaSession.setActive(false);
            mediaSession.release();
            mediaSession = null;
        }
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();

        }
    }
    protected void mediasessions(){
        mediaSession = new MediaSession(this, TAG);
        mediaSession.setFlags(
                MediaSession.FLAG_HANDLES_MEDIA_BUTTONS |
                        MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        mediaSession.setMediaButtonReceiver(null);
        stateBuilder = new PlaybackState.Builder()
                .setActions(
                        PlaybackState.ACTION_PLAY |
                                PlaybackState.ACTION_PAUSE);
        mediaSession.setPlaybackState(stateBuilder.build());
        mediaSession.setCallback(new YTDownloads.MySessionCallback());
    }

    private class MySessionCallback extends MediaSession.Callback {
        @Override
        public void onPlay() {
            updatePlayerState(true);
        }
        @Override
        public void onPause() {
            updatePlayerState(false);
        }
    }
    // In onPause() - add this method override
    @Override
    protected void onPause() {
        super.onPause();
        savePlayerState();
        // Release wake lock when activity is paused, regardless of play state
        player.setWakeMode(C.WAKE_MODE_LOCAL);

    }
    @Override
    protected void onResume() {
        super.onResume();
        // Re-acquire wake lock if player was playing
        if (player != null && player.getPlayWhenReady()) {
            acquireWakeLock();
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void updatePlayerState(boolean playWhenReady) {
        if (player == null) return;

        if (playWhenReady) {
            player.play();
            stateBuilder.setState(PlaybackState.STATE_PLAYING,
                            player.getCurrentPosition(), 1.0f)
                    .setActions(PlaybackState.ACTION_PAUSE |
                            PlaybackState.ACTION_STOP |
                            PlaybackState.ACTION_SKIP_TO_NEXT |
                            PlaybackState.ACTION_SKIP_TO_PREVIOUS);
        } else {
            player.pause();
            stateBuilder.setState(PlaybackState.STATE_PAUSED,
                            player.getCurrentPosition(), 1.0f)
                    .setActions(PlaybackState.ACTION_PLAY |
                            PlaybackState.ACTION_STOP |
                            PlaybackState.ACTION_SKIP_TO_NEXT |
                            PlaybackState.ACTION_SKIP_TO_PREVIOUS);
        }

        if (mediaSession != null) {
            mediaSession.setPlaybackState(stateBuilder.build());
        }
    }

    public void deleteVideo(int position) {
        if (position < 0 || position >= videoList.size()) {
            Toast.makeText(this, "Invalid video selection", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show confirmation dialog before deleting
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Delete Video")
                .setMessage("Are you sure you want to delete this video?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    // User confirmed, proceed with deletion
                    File fileToDelete = videoList.get(position);

                    // Stop playback if this file is currently playing
                    if (currentPlayingIndex == position) {
                        player.stop();
                        currentPlayingIndex = -1;
                    }

                    // Delete the file
                    boolean deleted = fileToDelete.delete();
                    if (deleted) {
                        Toast.makeText(this, "Deleted: " + fileToDelete.getName(), Toast.LENGTH_SHORT).show();

                        // Remove from list and update adapter
                        videoList.remove(position);
                        videoAdapter.notifyItemRemoved(position);

                        // Rebuild media items for the player
                        List<MediaItem> mediaItems = new ArrayList<>();
                        for (File file : videoList) {
                            mediaItems.add(new MediaItem.Builder().setUri(Uri.fromFile(file)).build());
                        }
                        player.setMediaItems(mediaItems);
                        player.prepare();

                        // Adjust current playing index if needed
                        if (position < currentPlayingIndex) {
                            currentPlayingIndex--;
                        }
                    } else {
                        Toast.makeText(this, "Failed to delete file", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("No", null) // Do nothing if user cancels
                .show();
    }

    @Override
    public void onBackPressed() {
        File rootFolder = new File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "youtubedl-android"
        );

        if (currentDirectory != null && !currentDirectory.equals(rootFolder)) {
            currentDirectory = currentDirectory.getParentFile();
            loadPlaylist();
        } else {
            super.onBackPressed();
        }
    }

}
