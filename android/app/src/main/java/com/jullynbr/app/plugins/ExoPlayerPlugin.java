package com.jullynbr.app.plugins;

import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.OptIn;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "ExoPlayer")
public class ExoPlayerPlugin extends Plugin {

    private Dialog dialog;
    private ExoPlayer player;

    @OptIn(markerClass = UnstableApi.class)
    @PluginMethod
    public void playStream(PluginCall call) {
        String url = call.getString("url");
        String title = call.getString("title", "Reproduzindo");
        String userAgent = call.getString("userAgent", "IPTVSmartersPro");

        if (url == null || url.trim().isEmpty()) {
            call.reject("URL do stream não informada.");
            return;
        }

        getActivity().runOnUiThread(() -> {
            try {
                releasePlayer();

                dialog = new Dialog(getActivity(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
                dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

                FrameLayout root = new FrameLayout(getActivity());
                root.setBackgroundColor(0xFF000000);
                root.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));

                PlayerView playerView = new PlayerView(getActivity());
                playerView.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));
                playerView.setUseController(true);

                TextView titleView = new TextView(getActivity());
                titleView.setText(title);
                titleView.setTextColor(0xFFFFFFFF);
                titleView.setTextSize(14f);
                titleView.setBackgroundColor(0x88000000);
                titleView.setPadding(24, 16, 24, 16);
                FrameLayout.LayoutParams titleParams = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                titleParams.gravity = Gravity.TOP | Gravity.END;
                titleParams.setMargins(24, 48, 24, 24);
                titleView.setLayoutParams(titleParams);

                ImageButton closeBtn = new ImageButton(getActivity());
                closeBtn.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
                closeBtn.setBackgroundColor(0xAA000000);
                FrameLayout.LayoutParams btnParams = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                btnParams.gravity = Gravity.TOP | Gravity.START;
                btnParams.setMargins(24, 48, 24, 24);
                closeBtn.setLayoutParams(btnParams);
                closeBtn.setOnClickListener(v -> releasePlayer());

                DefaultHttpDataSource.Factory httpDataSourceFactory = new DefaultHttpDataSource.Factory()
                        .setUserAgent(userAgent)
                        .setAllowCrossProtocolRedirects(true)
                        .setConnectTimeoutMs(15000)
                        .setReadTimeoutMs(15000);

                player = new ExoPlayer.Builder(getActivity())
                        .setMediaSourceFactory(new DefaultMediaSourceFactory(httpDataSourceFactory))
                        .build();

                playerView.setPlayer(player);
                root.addView(playerView);
                root.addView(titleView);
                root.addView(closeBtn);

                dialog.setContentView(root);
                dialog.setOnDismissListener(d -> releasePlayerInternal());
                dialog.show();

                player.addListener(new Player.Listener() {
                    @Override
                    public void onPlayerError(PlaybackException error) {
                        JSObject errObj = new JSObject();
                        errObj.put("error", error.getMessage());
                        notifyListeners("playerError", errObj);
                    }
                });

                MediaItem mediaItem = MediaItem.fromUri(Uri.parse(url));
                player.setMediaItem(mediaItem);
                player.prepare();
                player.play();

                call.resolve();
            } catch (Exception ex) {
                call.reject("Erro ao iniciar ExoPlayer: " + ex.getMessage());
            }
        });
    }

    @PluginMethod
    public void openExternal(PluginCall call) {
        String url = call.getString("url");
        if (url == null || url.trim().isEmpty()) {
            call.reject("URL inválida.");
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(Uri.parse(url), "video/*");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getActivity().startActivity(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Nenhum player externo encontrado.");
        }
    }

    @PluginMethod
    public void stop(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            releasePlayer();
            if (call != null) call.resolve();
        });
    }

    private void releasePlayer() {
        releasePlayerInternal();
        if (dialog != null) {
            if (dialog.isShowing()) {
                dialog.dismiss();
            }
            dialog = null;
        }
    }

    private void releasePlayerInternal() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    @Override
    protected void handleOnDestroy() {
        releasePlayer();
        super.handleOnDestroy();
    }
}
