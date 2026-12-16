package com.frostether.graysons;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.frostether.frostchain.Api;
import com.frostether.frostchain.Json;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Read-only local explorer. No wallet bridge, signing, or mining controls. */
public final class ExplorerActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private TextView result;
    private Button refresh;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Core.init(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad,pad,pad,pad);
        TextView title = new TextView(this);
        title.setText("Qoin Explorer");
        title.setTextSize(26);
        layout.addView(title);
        TextView note = new TextView(this);
        note.setText("Legacy Frostchain QNR · local node view · new QOIN network not live");
        layout.addView(note);
        refresh = new Button(this);
        refresh.setText("Refresh blocks");
        layout.addView(refresh);
        ScrollView scroll = new ScrollView(this);
        result = new TextView(this);
        result.setTextIsSelectable(true);
        result.setTextSize(16);
        scroll.addView(result);
        layout.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(layout);
        refresh.setOnClickListener(v -> load());
        load();
    }
    private void load() {
        refresh.setEnabled(false);
        worker.execute(() -> {
            String display;
            try {
                Api api = Core.api();
                if (api == null) throw new IllegalStateException("Local node unavailable");
                Map<String,Object> reply = Json.obj(api.call("node.blocks", "{\"count\":25}"));
                Object rows = reply.get("result");
                if (!(rows instanceof List)) throw new IllegalStateException("Invalid node reply");
                StringBuilder out = new StringBuilder();
                for (Object item : (List<?>) rows) {
                    if (!(item instanceof Map)) continue;
                    Map<?,?> b = (Map<?,?>) item;
                    out.append("Block #").append(b.get("height")).append("\n")
                       .append("Hash: ").append(b.get("hash")).append("\n")
                       .append("Transactions: ").append(b.get("txs")).append("\n")
                       .append("Reward: ").append(b.get("paid")).append(" QNR\n")
                       .append("Timestamp (UTC epoch): ").append(b.get("time")).append("\n\n");
                }
                display = out.length() == 0 ? "No mined blocks in the local node." : out.toString();
            } catch (Exception e) { display = "Unable to read blocks. Try refreshing."; }
            final String value = display;
            runOnUiThread(() -> { if (!isFinishing() && !isDestroyed()) { result.setText(value); refresh.setEnabled(true); } });
        });
    }
    @Override protected void onDestroy() { worker.shutdownNow(); super.onDestroy(); }
}
