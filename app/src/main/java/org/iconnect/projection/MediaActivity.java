package org.iconnect.projection;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.VideoView;

public final class MediaActivity extends Activity {
    private VideoView player;
    private TextView status;
    private int position;
    private boolean playing = true;
    private Uri media;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        media = getIntent().getData();
        if (media == null || !("https".equalsIgnoreCase(media.getScheme())
            || "content".equalsIgnoreCase(media.getScheme()))) {
            finish();
            return;
        }
        if (state != null) {
            position = state.getInt("position");
            playing = state.getBoolean("playing");
        }
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(0xff111517);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button back = new Button(this);
        back.setText("Volver");
        back.setOnClickListener(view -> finish());
        header.addView(back);
        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(18);
        header.addView(status);
        layout.addView(header);
        FrameLayout body = new FrameLayout(this);
        player = new VideoView(this);
        body.addView(player, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        layout.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        MediaController controls = new MediaController(this);
        controls.setAnchorView(player);
        player.setMediaController(controls);
        player.setOnPreparedListener(source -> {
            status.setText("Medio listo");
            if (position > 0) player.seekTo(position);
            if (playing) player.start();
            controls.show(4000);
        });
        player.setOnCompletionListener(source -> {
            playing = false;
            status.setText("Reproducción finalizada");
        });
        player.setOnErrorListener((source, what, extra) -> {
            status.setText("IConnect no pudo reproducir este archivo o enlace.");
            return true;
        });
        setContentView(layout);
    }

    @Override protected void onStart() {
        super.onStart();
        if (player != null) {
            status.setText("Cargando medio…");
            player.setVideoURI(media);
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("position", player == null ? position : player.getCurrentPosition());
        state.putBoolean("playing", player == null ? playing : player.isPlaying());
    }

    @Override protected void onStop() {
        if (player != null) {
            position = player.getCurrentPosition();
            playing = player.isPlaying();
            player.stopPlayback();
        }
        super.onStop();
    }
}
