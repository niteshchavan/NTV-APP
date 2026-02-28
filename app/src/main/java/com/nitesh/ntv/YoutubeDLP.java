package com.nitesh.ntv;

import static android.content.ContentValues.TAG;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.PowerManager;
import android.text.TextUtils;
import android.util.Log;
import android.util.Pair;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;

import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.hls.HlsMediaSource;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.MergingMediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.ui.PlayerView;

import com.yausername.aria2c.Aria2c;
import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLException;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.youtubedl_android.mapper.VideoInfo;

import java.io.ByteArrayInputStream;
import java.io.File;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

import android.media.session.MediaSession;
import android.media.session.PlaybackState;

import com.yausername.youtubedl_android.mapper.*;



public class YoutubeDLP extends AppCompatActivity {

    private boolean updating = false;
    private static ExoPlayer player;
    private WebView webView;
    private String matchedUrl;
    private PlayerView playerView;
    private ImageButton BtnStartStream;
    private ImageButton showPlayer;
    private ImageButton hidePlayer;
    private ImageButton BtnUpdate;
    private final CompositeDisposable compositeDisposable = new CompositeDisposable();
    private PowerManager.WakeLock wakeLock;
    private ImageButton BtnStartDownload;
    private ImageButton BtnStopDownload;
    private ImageButton hd_Play;
    private ImageButton audioplayer;
    private ProgressBar pbLoading;
    private ProgressBar dwLoading;
    private boolean downloading = false;
    private final String processId = "MyDlProcess";
    private int uiOptions;
    private static MediaSession mediaSession;
    PlaybackState.Builder stateBuilder;
    private static final String LOG_TAG = "YoutubeDLP";

    @OptIn(markerClass = UnstableApi.class)
    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_youtube_dl);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        //library initialization
        try {
            YoutubeDL.getInstance().init(this);
            FFmpeg.getInstance().init(this);
            Aria2c.getInstance().init(this);
        } catch (YoutubeDLException e) {
            Log.e(TAG, "failed to initialize youtubedl-android", e);
        }


        //Initialize the wake lock in the
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        playerView = findViewById(R.id.player_view);
        BtnStartStream = findViewById(R.id.btnStartStream);
        BtnUpdate = findViewById(R.id.btnUpdate);
        hidePlayer = findViewById(R.id.hideplayer);
        showPlayer = findViewById(R.id.showplayer);
        webView = findViewById(R.id.webview);
        BtnStartDownload = findViewById(R.id.btnStartDownload);
        BtnStopDownload = findViewById(R.id.btnStopDownload);
        hd_Play = findViewById(R.id.hd_play);
        audioplayer = findViewById(R.id.audioplayer);
        dwLoading = findViewById(R.id.dw_status);
        pbLoading = findViewById(R.id.pb_status);
        BtnStopDownload.setVisibility(View.GONE);


        // ===================================================================
        // PLAYER INITIALIZATION WITH BUFFER CONTROL
        // ===================================================================
        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                        15000,   // minBufferMs (15 sec)
                        60000,   // maxBufferMs (60 sec)
                        3000,    // bufferForPlaybackMs
                        5000     // bufferForPlaybackAfterRebufferMs
                )
                .build();

        player = new ExoPlayer.Builder(this)
                //.setLoadControl(loadControl)  // Apply buffer configuration
                .build();
        // ===================================================================


        playerView.setVisibility(View.GONE);

        playerView.setPlayer(player);

        webView.getSettings().setJavaScriptEnabled(true);

        getyoutube();
        handleIncomingLink();
        backbuttonpress();
        updatebtn();
        mediasessions();
    }

    private void getyoutube(){

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String head = request.getRequestHeaders().toString();
                String regex = "\\bhttps?://m\\.youtube\\.com/watch\\?v=[a-zA-Z0-9_-]{11}\\b";
                Pattern pattern = Pattern.compile(regex);
                Matcher matcher = pattern.matcher(head);

                if (matcher.find()) {
                    matchedUrl = matcher.group();

                }

                String url = request.getUrl().toString();

                if ( url.contains("youtube.com") || url.contains("i.ytimg.com") || url.contains("accounts.google.com") ||
                        url.contains("gstatic.com") || url.contains("ggpht.com") || url.contains("googleapis.com") || url.contains("google.com") || url.contains("m.youtube.com"))  {
                    return super.shouldInterceptRequest(view, request);
                }
                return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream("".getBytes()));
            }
        });
        webView.loadUrl("https://m.youtube.com/");

    }
    public void btnStartStream(View view) {
        startStream(matchedUrl);
        playerView.setVisibility(View.VISIBLE);
    }

    public void audioplayer(View view) {
        new AlertDialog.Builder(this)
                .setTitle("Start Download")
                .setMessage("Do you want to start the download or play?")
                .setPositiveButton("Download", (dialog, which) -> {
                    // User clicked "Yes"
                    dwLoading.setVisibility(View.VISIBLE);
                    BtnStartDownload.setVisibility(View.GONE);
                    BtnStopDownload.setVisibility(View.VISIBLE);
                    AudioDownload(matchedUrl);

                })
                .setNegativeButton("Play", (dialog, which) -> {
                    // User clicked "No", dismiss the dialog
                    dialog.dismiss();
                    audiostream(matchedUrl);
                })
                .show();


        Toast.makeText(YoutubeDLP.this, "Audio button", Toast.LENGTH_LONG).show();
        playerView.setVisibility(View.VISIBLE);
    }

    private void audiostream(String url) {
        Log.d(TAG, "startStream " + url);

        if (TextUtils.isEmpty(url)) {
            Toast.makeText(this, "Invalid URL", Toast.LENGTH_SHORT).show();
            return;
        }

        pbLoading.setVisibility(View.VISIBLE);

        // Create an Observable to fetch the streaming information
        Disposable disposable = Observable.fromCallable(() -> {
                    YoutubeDLRequest request = new YoutubeDLRequest(url);
                    // Use the best format containing both video and audio
                    //request.addOption("-f", "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best");
                    request.addOption("-f", "140");
                    return YoutubeDL.getInstance().getInfo(request);
                })
                .subscribeOn(Schedulers.newThread())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(streamInfo -> {
                    pbLoading.setVisibility(View.GONE);
                    String videoUrl = streamInfo.getUrl();

                    if (TextUtils.isEmpty(videoUrl)) {
                        Toast.makeText(this, "Failed to get streaming URL", Toast.LENGTH_LONG).show();
                    } else {
                        setupVideoView(videoUrl); // Set up and start the video stream
                    }
                }, e -> {
                    Log.e(TAG, "Failed to fetch stream info", e);
                    pbLoading.setVisibility(View.GONE);
                    Toast.makeText(this, "Streaming failed", Toast.LENGTH_LONG).show();
                });

        // Add to CompositeDisposable to manage the subscription
        compositeDisposable.add(disposable);
    }


    private void backbuttonpress(){
        // Set up back button handling
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {

            @Override
            public void handleOnBackPressed() {

                if (webView.canGoBack()) {
                    // Go back in the web view history
                    playerView.setVisibility(View.GONE);
                    webView.goBack();
                }else {
                    player.release();
                    Intent intent = new Intent(YoutubeDLP.this, IntroActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                }


            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }

    private void updatebtn() {
        BtnUpdate.setOnClickListener(v -> updateYoutubeDL());

    }

    private void updateYoutubeDL() {
        if (updating) {
            Toast.makeText(YoutubeDLP.this, "Update is already in progress", Toast.LENGTH_LONG).show();
            return;
        }

        updating = true;

        Disposable disposable = Observable.fromCallable(() -> YoutubeDL.getInstance().updateYoutubeDL(this, YoutubeDL.UpdateChannel._STABLE))
                .subscribeOn(Schedulers.newThread())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(status -> {
                    updating = false;
                    switch (status) {
                        case DONE:
                            Toast.makeText(YoutubeDLP.this, "Update successful", Toast.LENGTH_LONG).show();
                            break;
                        case ALREADY_UP_TO_DATE:
                            Toast.makeText(YoutubeDLP.this, "Already up to date", Toast.LENGTH_LONG).show();
                            break;
                        default:
                            Toast.makeText(YoutubeDLP.this, status.toString(), Toast.LENGTH_LONG).show();
                            break;
                    }
                }, e -> {
                    Log.e(TAG, "Failed to update YouTubeDL", e);
                    Toast.makeText(YoutubeDLP.this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    updating = false;
                });
        compositeDisposable.add(disposable);
    }

    private static final int MAX_VIDEO_WIDTH = 854;
    private static final int MAX_VIDEO_HEIGHT = 480;

    @Nullable
    private VideoFormat selectBestVideoFormat(List<VideoFormat> formats) {
        for (VideoFormat format : formats) {
            if (format.getUrl() == null || format.getUrl().contains(".m3u8")) continue;
            if (!"mp4".equals(format.getExt())) continue;
            if (format.getVcodec() == null) continue;

            int width = format.getWidth();
            int height = format.getHeight();
            String note = format.getFormatNote();

            // ✅ Log for debugging
            Log.d(TAG, "Checking format: " + format.getFormatId() + " Ext:" + format.getExt()
                    + " Res:" + width + "x" + height + " TBR:" + format.getTbr()
                    + " Vcodec:" + format.getVcodec() + " Acodec:" + format.getAcodec()
                    + " Notes:" + note + " Url:" + format.getUrl());

            // ✅ Select only 480p
            if ((note != null && note.toLowerCase().contains("480p")) || (width == 854 && height == 480)) {
                return format;
            }
        }
        return null;
    }



    @Nullable
    private VideoFormat selectBestAudioFormat(List<VideoFormat> formats) {
        VideoFormat fallback = null;

        for (VideoFormat format : formats) {
            if (!"m4a".equals(format.getExt())) continue;
            if (format.getAcodec() == null || "none".equals(format.getAcodec())) continue;

            String note = format.getFormatNote();
            if (note != null && note.toLowerCase().contains("original (default)")) {
                return format;
            }

            if (fallback == null) {
                fallback = format;
            }
        }
        return fallback;
    }

    private void startStream(String url) {
        if (TextUtils.isEmpty(url)) {
            Toast.makeText(this, "Invalid URL", Toast.LENGTH_SHORT).show();
            return;
        }

        pbLoading.setVisibility(View.VISIBLE);

        Disposable disposable = Observable.fromCallable(() -> {
                    YoutubeDLRequest request = new YoutubeDLRequest(url);
                    request.addOption("-f", "best");

                    return YoutubeDL.getInstance().getInfo(request);

                }).subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(result -> {
                    pbLoading.setVisibility(View.GONE);
                    String videoUrl = result.getUrl();

                    if (TextUtils.isEmpty(videoUrl)) {
                        Toast.makeText(YoutubeDLP.this, "failed to get stream url", Toast.LENGTH_LONG).show();
                    } else {
                        setupVideoView(videoUrl);
                    }


                }, error -> {
                    pbLoading.setVisibility(View.GONE);
                    Log.e(TAG, "Stream extraction failed", error);
                    Toast.makeText(this, "Streaming failed", Toast.LENGTH_LONG).show();
                });

        compositeDisposable.add(disposable);
    }

    @OptIn(markerClass = UnstableApi.class)
    private void mergeVideoAndAudio(String videoUrl, String audioUrl) {

        // Release previous media sources
        player.stop();
        player.clearMediaItems();

        Log.d(TAG, "startStream " + videoUrl);
        Log.d(TAG, "startStream " + audioUrl);

        // MediaItems
        MediaItem videoItem = MediaItem.fromUri(videoUrl);
        MediaItem audioItem = MediaItem.fromUri(audioUrl);


        DefaultHttpDataSource.Factory httpDataSourceFactory =
                new DefaultHttpDataSource.Factory()
                        .setAllowCrossProtocolRedirects(true)
                        .setConnectTimeoutMs(15000)
                        .setReadTimeoutMs(15000);

        DefaultMediaSourceFactory mediaSourceFactory =
                new DefaultMediaSourceFactory(this)
                        .setDataSourceFactory(httpDataSourceFactory);

        // Create MediaSources from the items
        MediaSource videoSource = mediaSourceFactory.createMediaSource(videoItem);
        MediaSource audioSource = mediaSourceFactory.createMediaSource(audioItem);

        // Merge audio and video
        MergingMediaSource mergedSource = new MergingMediaSource(videoSource, audioSource);


        // Step 5: Set the merged media source to the player
        player.setMediaSource(mergedSource);
        //commented due to no effect on buffer or playback

        player.prepare();
        player.setPlayWhenReady(true);

    }

    private void setupVideoView(String videoUrl) {

        playerView.setPlayer(player);
        MediaItem mediaItem = MediaItem.fromUri(videoUrl);
        player.setMediaItem(mediaItem);
        player.prepare();
        player.setPlayWhenReady(true);

        player.addListener(new Player.Listener() {
            @Override
            public void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {
                updatePlayerState(playWhenReady);
            }
        });
        updatePlayerState(true);
    }

    public void btnStartDownload(View view) {
        dwLoading.setVisibility(View.VISIBLE);
        BtnStartDownload.setVisibility(View.GONE);
        BtnStopDownload.setVisibility(View.VISIBLE);
        startDownload(matchedUrl);

    }

    public void btnStopDownload(View view) {
        BtnStartDownload.setVisibility(View.VISIBLE);
        BtnStopDownload.setVisibility(View.GONE);
        dwLoading.setVisibility(View.GONE);
        try {
            YoutubeDL.getInstance().destroyProcessById(processId);
            Toast.makeText(YoutubeDLP.this, "Stopped", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.e(TAG, e.toString());
        }
    }

    private void updatePlayerState(boolean playWhenReady) {
        if (playWhenReady) {
            player.play();
        } else {
            player.pause();
        }
    }



    public boolean isStoragePermissionGranted() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.READ_MEDIA_VIDEO)
                    == PackageManager.PERMISSION_GRANTED;

        } else {
            return ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
    }



    private void startDownload(String url) {
        if (downloading) {
            Toast.makeText(YoutubeDLP.this, "cannot start download. a download is already in progress", Toast.LENGTH_LONG).show();
            return;
        }

        if (!isStoragePermissionGranted()) {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityCompat.requestPermissions(this,
                        new String[]{
                                android.Manifest.permission.READ_MEDIA_VIDEO,
                                android.Manifest.permission.READ_MEDIA_AUDIO
                        }, 101);

            } else {
                ActivityCompat.requestPermissions(this,
                        new String[]{
                                android.Manifest.permission.READ_EXTERNAL_STORAGE
                        }, 101);
            }
        }

        YoutubeDLRequest request = getYoutubeDLRequest(url);

        downloading = true;
        Disposable disposable = Observable.fromCallable(() -> YoutubeDL.getInstance().execute(request, processId))
                .subscribeOn(Schedulers.newThread())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(youtubeDLResponse -> {
                    dwLoading.setVisibility(View.GONE);
                    BtnStartDownload.setVisibility(View.VISIBLE);
                    BtnStopDownload.setVisibility(View.GONE);
                    Toast.makeText(YoutubeDLP.this, "Download successful", Toast.LENGTH_LONG).show();
                    downloading = false;
                }, e -> {
                    downloading = false;
                    Toast.makeText(YoutubeDLP.this, "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show();

                });
        compositeDisposable.add(disposable);

    }

    private @NonNull YoutubeDLRequest getYoutubeDLRequest(String url) {
        YoutubeDLRequest request = new YoutubeDLRequest(url);
        File youtubeDLDir = getDownloadLocation();

        request.addOption("--no-mtime");
        //request.addOption("--external-downloader-args", "aria2c:\"--summary-interval=1\"");
        request.addOption("--downloader", "libaria2c.so");
        request.addOption("--concurrent-fragments", "8");
        request.addOption("--external-downloader-args",
                "aria2c:\"-x 16 -s 16 -k 1M --summary-interval=1\"");
        request.addOption("-f",
                "bestvideo[ext=mp4][height<=720]+bestaudio[ext=m4a]/best[ext=mp4][height<=720]");
        request.addOption("--merge-output-format", "mp4");
        request.addOption("-o", youtubeDLDir.getAbsolutePath() + "/%(title)s.%(ext)s");
        return request;
    }

    @NonNull
    private File getDownloadLocation() {
        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File youtubeDLDir = new File(downloadsDir, "youtubedl-android");
        if (!youtubeDLDir.exists()) youtubeDLDir.mkdirs();
        return youtubeDLDir;
    }

    private void AudioDownload(String url) {
        if (downloading) {
            Toast.makeText(YoutubeDLP.this, "cannot start download. a download is already in progress", Toast.LENGTH_LONG).show();
            return;
        }

        if (!isStoragePermissionGranted()) {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityCompat.requestPermissions(this,
                        new String[]{
                                android.Manifest.permission.READ_MEDIA_VIDEO,
                                android.Manifest.permission.READ_MEDIA_AUDIO
                        }, 101);

            } else {
                ActivityCompat.requestPermissions(this,
                        new String[]{
                                android.Manifest.permission.READ_EXTERNAL_STORAGE
                        }, 101);
            }
        }

        YoutubeDLRequest request = AudioDLRequest(url);

        downloading = true;
        Disposable disposable = Observable.fromCallable(() -> YoutubeDL.getInstance().execute(request, processId))
                .subscribeOn(Schedulers.newThread())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(youtubeDLResponse -> {
                    dwLoading.setVisibility(View.GONE);
                    BtnStartDownload.setVisibility(View.VISIBLE);
                    BtnStopDownload.setVisibility(View.GONE);
                    Toast.makeText(YoutubeDLP.this, "Download successful", Toast.LENGTH_LONG).show();
                    downloading = false;
                }, e -> {
                    downloading = false;
                    Toast.makeText(YoutubeDLP.this, "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show();

                });
        compositeDisposable.add(disposable);

    }

    private @NonNull YoutubeDLRequest AudioDLRequest(String url) {
        YoutubeDLRequest request = new YoutubeDLRequest(url);
        File youtubeDLDir = audioDownloadLocation();
        request.addOption("--no-mtime");
        request.addOption("--downloader", "libaria2c.so");
        request.addOption("--external-downloader-args", "aria2c:\"--summary-interval=1\"");
        request.addOption("-f", "140");
        request.addOption("-o", youtubeDLDir.getAbsolutePath() + "/%(title)s.%(ext)s");
        return request;
    }


    @NonNull
    private File audioDownloadLocation() {

        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File youtubeDLDir = new File(downloadsDir, "Audio");
        if (!youtubeDLDir.exists()) youtubeDLDir.mkdirs();
        return youtubeDLDir;
    }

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

            // Hide the RecyclerView
            findViewById(R.id.webview).setVisibility(View.GONE);
            findViewById(R.id.btnStartStream).setVisibility(View.GONE);
            findViewById(R.id.btnUpdate).setVisibility(View.GONE);
            findViewById(R.id.showplayer).setVisibility(View.VISIBLE);
            findViewById(R.id.audioplayer).setVisibility(View.GONE);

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
            findViewById(R.id.webview).setVisibility(View.VISIBLE);
            findViewById(R.id.btnStartStream).setVisibility(View.VISIBLE);
            findViewById(R.id.btnUpdate).setVisibility(View.VISIBLE);
            findViewById(R.id.showplayer).setVisibility(View.VISIBLE);
            findViewById(R.id.audioplayer).setVisibility(View.VISIBLE);
            showSystemUI();
        }
        // Acquire wake lock to keep screen on during playback
        PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyApp:AudioPlayback");
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            webView.setVisibility(View.GONE);
            playerView.setVisibility(View.VISIBLE);

            //SHOW Hide Image Buttons
            showPlayer.setVisibility(View.GONE);
            BtnStartStream.setVisibility(View.GONE);
            BtnUpdate.setVisibility(View.GONE);
            BtnStartDownload.setVisibility(View.GONE);
            BtnStopDownload.setVisibility(View.GONE);
            hd_Play.setVisibility(View.GONE);
            hidePlayer.setVisibility(View.GONE);

            ViewGroup.LayoutParams layoutParams = playerView.getLayoutParams();
            layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
            layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT;
            if (layoutParams instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams marginLayoutParams = (ViewGroup.MarginLayoutParams) layoutParams;
                marginLayoutParams.topMargin = 0;
                playerView.setLayoutParams(marginLayoutParams);
            }
            hideSystemUI();
        } else if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
            webView.setVisibility(View.VISIBLE);
            //SHOW Hide Image Buttons
            showPlayer.setVisibility(View.VISIBLE);
            hidePlayer.setVisibility(View.VISIBLE);
            BtnStartStream.setVisibility(View.VISIBLE);
            BtnUpdate.setVisibility(View.VISIBLE);
            BtnStartDownload.setVisibility(View.VISIBLE);
            hd_Play.setVisibility(View.VISIBLE);
            BtnStopDownload.setVisibility(View.GONE);

            ViewGroup.LayoutParams layoutParams = playerView.getLayoutParams();
            layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
            layoutParams.height = 700; // Set an appropriate height for portrait mode
            if (layoutParams instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams marginLayoutParams = (ViewGroup.MarginLayoutParams) layoutParams;
                marginLayoutParams.topMargin = 100;
                playerView.setLayoutParams(marginLayoutParams);
            }
            showSystemUI();
        }
    }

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

    public void showplayer(View view) {
        if (playerView.getVisibility() == View.VISIBLE) {
            playerView.setVisibility(View.GONE);
            showPlayer.setVisibility(View.GONE);
            hidePlayer.setVisibility(View.VISIBLE);
        } else if (playerView.getVisibility() == View.GONE) {
            playerView.setVisibility(View.VISIBLE);
            hidePlayer.setVisibility(View.GONE);
            showPlayer.setVisibility(View.VISIBLE);
        }
    }

    public void hideplayer(View view) {
        if (playerView.getVisibility() == View.VISIBLE) {
            playerView.setVisibility(View.GONE);
            showPlayer.setVisibility(View.GONE);
            hidePlayer.setVisibility(View.VISIBLE);
        } else if (playerView.getVisibility() == View.GONE) {
            playerView.setVisibility(View.VISIBLE);
            hidePlayer.setVisibility(View.GONE);
            showPlayer.setVisibility(View.VISIBLE);
        }
    }

    private void handleIncomingLink() {
        Intent intent = getIntent();
        if (Intent.ACTION_VIEW.equals(intent.getAction())) {
            Uri uri = intent.getData();
            if (uri != null) {
                String fullUrl = uri.toString();
                playerView.setVisibility(View.VISIBLE);
                startStream(fullUrl);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (player != null) {
            player.release();
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();

        }
    }

    protected void mediasessions(){
        mediaSession = new MediaSession(this, LOG_TAG);
        mediaSession.setFlags(
                MediaSession.FLAG_HANDLES_MEDIA_BUTTONS |
                        MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        mediaSession.setMediaButtonReceiver(null);
        stateBuilder = new PlaybackState.Builder()
                .setActions(
                        PlaybackState.ACTION_PLAY |
                                PlaybackState.ACTION_PAUSE);
        mediaSession.setPlaybackState(stateBuilder.build());
        mediaSession.setCallback(new MySessionCallback());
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

}
