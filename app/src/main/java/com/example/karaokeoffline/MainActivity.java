package com.example.karaokeoffline;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {
    private PlayerView playerView;
    private ExoPlayer player;
    private TextView songName, pitchValue, lyricsText, lyricsStatus;
    private Uri videoUri;
    private final List<LyricLine> lyricLines = new ArrayList<>();
    private int semitones = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable lyricTicker = new Runnable() {
        @Override public void run() {
            updateLyrics();
            handler.postDelayed(this, 100);
        }
    };

    private final ActivityResultLauncher<String[]> videoPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    keepPermission(uri);
                    videoUri = uri;
                    String name = getDisplayName(uri);
                    songName.setText(name);
                    player.setMediaItem(MediaItem.fromUri(uri));
                    player.prepare();
                    player.play();
                    semitones = 0;
                    applyPitch();
                    Toast.makeText(this, "Video cargado", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String[]> lyricsPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    keepPermission(uri);
                    loadLyrics(uri);
                }
            });

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        playerView = findViewById(R.id.playerView);
        songName = findViewById(R.id.songName);
        pitchValue = findViewById(R.id.pitchValue);
        lyricsText = findViewById(R.id.lyricsText);
        lyricsStatus = findViewById(R.id.lyricsStatus);

        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);
        findViewById(R.id.openVideo).setOnClickListener(v -> videoPicker.launch(new String[]{"video/*"}));
        findViewById(R.id.openLyrics).setOnClickListener(v -> lyricsPicker.launch(new String[]{"text/*", "application/octet-stream"}));
        findViewById(R.id.lowerPitch).setOnClickListener(v -> changePitch(-1));
        findViewById(R.id.raisePitch).setOnClickListener(v -> changePitch(1));
        findViewById(R.id.resetPitch).setOnClickListener(v -> { semitones = 0; applyPitch(); });
        handler.post(lyricTicker);
    }

    private void changePitch(int amount) {
        int next = semitones + amount;
        if (next < -6 || next > 6) {
            Toast.makeText(this, "El rango disponible es de −6 a +6", Toast.LENGTH_SHORT).show();
            return;
        }
        semitones = next;
        applyPitch();
    }

    private void applyPitch() {
        float pitch = (float) Math.pow(2.0, semitones / 12.0);
        if (player != null) player.setPlaybackParameters(new PlaybackParameters(1.0f, pitch));
        pitchValue.setText((semitones > 0 ? "+" : "") + semitones);
    }

    private void keepPermission(Uri uri) {
        try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
        catch (Exception ignored) { }
    }

    private String getDisplayName(Uri uri) {
        String result = "Video de karaoke";
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) result = c.getString(i);
            }
        } catch (Exception ignored) { }
        return result;
    }

    private void loadLyrics(Uri uri) {
        lyricLines.clear();
        Pattern pattern = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
        try (InputStream in = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                Matcher matcher = pattern.matcher(line);
                List<Long> times = new ArrayList<>();
                int end = 0;
                while (matcher.find()) {
                    long minutes = Long.parseLong(matcher.group(1));
                    long seconds = Long.parseLong(matcher.group(2));
                    String fraction = matcher.group(3);
                    long millis = 0;
                    if (fraction != null) {
                        if (fraction.length() == 1) millis = Long.parseLong(fraction) * 100;
                        else if (fraction.length() == 2) millis = Long.parseLong(fraction) * 10;
                        else millis = Long.parseLong(fraction.substring(0, 3));
                    }
                    times.add((minutes * 60 + seconds) * 1000 + millis);
                    end = matcher.end();
                }
                if (!times.isEmpty()) {
                    String text = line.substring(end).trim();
                    for (Long time : times) lyricLines.add(new LyricLine(time, text));
                }
            }
            Collections.sort(lyricLines, Comparator.comparingLong(a -> a.timeMs));
            if (lyricLines.isEmpty()) {
                lyricsText.setText("No se encontraron marcas de tiempo. Revisá que sea un archivo .LRC.");
                lyricsStatus.setText("Archivo cargado, pero sin líneas sincronizadas");
            } else {
                lyricsText.setText("Letra cargada. ¡A cantar!");
                lyricsStatus.setText(lyricLines.size() + " líneas sincronizadas cargadas");
            }
        } catch (Exception e) {
            lyricsText.setText("No se pudo leer el archivo de letras.");
            lyricsStatus.setText("Usá un archivo .LRC en texto UTF-8");
        }
    }

    private void updateLyrics() {
        if (lyricLines.isEmpty() || player == null) return;
        long position = player.getCurrentPosition();
        int active = -1;
        for (int i = 0; i < lyricLines.size(); i++) {
            if (lyricLines.get(i).timeMs <= position) active = i;
            else break;
        }
        if (active < 0) {
            lyricsText.setText("♪ ♪ ♪");
        } else {
            String current = lyricLines.get(active).text;
            String next = active + 1 < lyricLines.size() ? lyricLines.get(active + 1).text : "";
            lyricsText.setText(next.isEmpty() ? current : current + "\n\n" + next);
        }
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(lyricTicker);
        if (player != null) { playerView.setPlayer(null); player.release(); player = null; }
        super.onDestroy();
    }

    private static class LyricLine {
        final long timeMs; final String text;
        LyricLine(long timeMs, String text) { this.timeMs = timeMs; this.text = text; }
    }
}
