package me.qoin.preview;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.*;
import java.util.Locale;

public final class Wallet extends Activity {
    private LinearLayout view;

    private TextView label(String text, int size) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setPadding(0,24,0,16);
        view.addView(t);
        return t;
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        view.addView(b);
        return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll = new ScrollView(this);
        view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        view.setPadding(48,100,48,96);
        view.setBackgroundColor(0xff090e12);
        scroll.addView(view);
        setContentView(scroll);
        label("My.Qoin",36).setTextColor(0xff67f3dc);
        label("Wallet preview  /  Mainnet blocked",17);
        label("Local handle only. No name registration, funds or spend keys. This device encrypts your profile. Never paste keys here.",16);
        EditText name = new EditText(this);
        name.setHint("username");
        name.setSingleLine();
        name.setSaveEnabled(false);
        view.addView(name);
        TextView status = label("",16);
        Button save = button("Save local profile");
        Button studio = button("Open QoinWave Studio");
        try {
            String handle = Profile.read(this);
            if (handle != null) {
                name.setText(handle);
                status.setText(handle + ".qoin.me.wav");
            }
        } catch (Exception error) {
            status.setText("Cannot decrypt this profile. Existing data is preserved.");
            save.setEnabled(false);
            studio.setEnabled(false);
        }
        save.setOnClickListener(v -> {
            String handle = name.getText().toString().trim().toLowerCase(Locale.ROOT);
            if (!handle.matches("[a-z0-9](?:[a-z0-9-]{0,30}[a-z0-9])?")) {
                status.setText("Enter 1–32 letters, digits or internal hyphens.");
                return;
            }
            try {
                Profile.write(this,handle);
                status.setText(handle + ".qoin.me.wav");
            } catch (Exception error) {
                status.setText("Profile could not be saved.");
            }
        });
        label("Studio opens in your browser with the saved public name. Sharing a WAV may identify your profile.",15);
        studio.setOnClickListener(v -> {
            try {
                String saved = Profile.read(this);
                Uri url = Uri.parse("https://qoin.finux.tech/" + (saved == null ? "#studio" : "#name=" + Uri.encode(saved)));
                startActivity(new Intent(Intent.ACTION_VIEW,url));
            } catch (Exception error) {
                status.setText("Unable to open the studio.");
            }
        });
        label("SoundCloud  /  public tracks only",20);
        EditText link = new EditText(this);
        link.setHint("https://soundcloud.com/artist/track");
        link.setSingleLine();
        view.addView(link);
        button("Load SoundCloud player").setOnClickListener(v -> {
            String track = link.getText().toString().trim();
            if (!ListeningRoom.valid(track)) {
                link.setError("Enter a public track URL without a token or query.");
                return;
            }
            startActivity(new Intent(this, ListeningRoom.class).putExtra("track",track));
        });
    }
}
