package me.qoin.preview;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;

public final class ListeningRoom extends Activity {
    private WebView player;
    static boolean valid(String url) {
        return url != null && url.length() <= 400 &&
            url.matches("https://soundcloud[.]com/[a-zA-Z0-9_-]+/(?![sS]-)[a-zA-Z0-9_-]+/?");
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        String url = getIntent().getStringExtra("track");
        if (!valid(url)) { finish(); return; }
        player = new WebView(this);
        setContentView(player);
        WebSettings s = player.getSettings();
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setJavaScriptEnabled(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(player,false);
        player.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                return req.isForMainFrame();
            }
        });
        player.loadUrl("https://w.soundcloud.com/player/?auto_play=false&show_user=true&url=" + Uri.encode(url));
    }
    @Override protected void onPause() { if (player != null) player.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); if (player != null) player.onResume(); }
    @Override protected void onDestroy() { if (player != null) player.destroy(); super.onDestroy(); }
}
