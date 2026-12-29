package com.car.welcome;

import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private SharedPreferences p;
    private FrameLayout root;
    private boolean replay;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { replay = true; }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("s", MODE_PRIVATE);
        root = new FrameLayout(this);
        setContentView(root);
        registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        welcome();
    }

    @Override protected void onDestroy() { unregisterReceiver(screenOff); handler.removeCallbacksAndMessages(null); super.onDestroy(); }
    @Override protected void onResume() {
        super.onResume();
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        if (replay) { replay = false; welcome(); }
    }
    @Override public void onBackPressed() { }

    private String get(String k, String d) { return p.getString(k, d); }
    private int accent() {
        try { return Color.parseColor(get("accent", "#2F80FF")); } catch (Exception e) { return 0xFF2F80FF; }
    }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER);
        return t;
    }

    private ImageView image(String file) {
        ImageView v = new ImageView(this);
        File f = new File(getFilesDir(), file);
        if (f.exists()) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getPath(), o);
            o.inSampleSize = 1;
            while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 1600) o.inSampleSize *= 2;
            o.inJustDecodeBounds = false;
            v.setImageBitmap(BitmapFactory.decodeFile(f.getPath(), o));
        }
        return v;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL); l.setGravity(Gravity.CENTER);
        return l;
    }

    // Logo glow -> light sweep -> car + greeting -> dashboard
    private void welcome() {
        handler.removeCallbacksAndMessages(null);
        root.removeAllViews();
        root.setBackgroundColor(0xFF05080F);

        FrameLayout stage = new FrameLayout(this);
        root.addView(stage, -1, -1);

        View logo = new File(getFilesDir(), "logo").exists() ? image("logo") : text(get("car", "MY CAR"), 40, Color.WHITE);
        stage.addView(logo, new FrameLayout.LayoutParams(dp(260), dp(180), Gravity.CENTER));
        logo.setAlpha(0f); logo.setScaleX(.7f); logo.setScaleY(.7f);
        logo.animate().alpha(1).scaleX(1).scaleY(1).setDuration(1800);

        View line = new View(this);
        line.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0, accent(), 0}));
        stage.addView(line, new FrameLayout.LayoutParams(dp(600), dp(3), Gravity.CENTER));
        line.setScaleX(0f);

        LinearLayout hello = column();
        hello.addView(image("car"), new LinearLayout.LayoutParams(dp(440), dp(230)));
        hello.addView(text(get("greet", "Welcome back") + ", " + get("name", "DRIVER"), 26, Color.WHITE));
        hello.addView(text(get("tag", "DRIVE SAFE"), 12, Color.GRAY));
        stage.addView(hello, -1, -1);
        hello.setAlpha(0f);

        TextView top = text(get("top", ""), 30, 0xFFD4AF37);
        stage.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        handler.postDelayed(() -> {
            logo.animate().alpha(0).setDuration(500);
            line.animate().scaleX(1).setDuration(900);
        }, 3000);
        handler.postDelayed(() -> {
            line.animate().alpha(0).setDuration(600);
            hello.animate().alpha(1).setDuration(1500);
        }, 4200);
        handler.postDelayed(this::dashboard, 7500);
        stage.setOnClickListener(v -> { handler.removeCallbacksAndMessages(null); dashboard(); });
    }

    private Button button(String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setTextColor(Color.WHITE);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF151B27); g.setCornerRadius(dp(14)); g.setStroke(dp(1), accent());
        b.setBackground(g);
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1);
        lp.setMargins(dp(6), dp(6), dp(6), dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    private void dashboard() {
        root.removeAllViews();
        LinearLayout row = new LinearLayout(this);
        row.setAlpha(0f);

        LinearLayout left = column();
        left.addView(button("Apps", this::apps));
        left.addView(button("Phone", () -> open(new Intent(Intent.ACTION_DIAL))));
        left.addView(button("Replay", this::welcome));
        left.addView(button("Customize", this::settings));
        row.addView(left, dp(130), -1);

        LinearLayout mid = column();
        mid.addView(text(get("car", "MY CAR"), 28, Color.WHITE));
        mid.addView(image("car"), new LinearLayout.LayoutParams(-1, 0, 1));
        row.addView(mid, new LinearLayout.LayoutParams(0, -1, 1));

        LinearLayout right = column();
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm\nEEE d MMM"); clock.setFormat24Hour("HH:mm\nEEE d MMM");
        clock.setTextSize(26); clock.setTextColor(Color.WHITE); clock.setGravity(Gravity.CENTER);
        right.addView(clock);
        right.addView(button("Maps", () -> open(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")))));
        right.addView(button("Play / Pause", () -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)));
        right.addView(button("Next track", () -> media(KeyEvent.KEYCODE_MEDIA_NEXT)));
        row.addView(right, dp(200), -1);

        root.addView(row, -1, -1);
        row.animate().alpha(1).setDuration(800);
    }

    private void open(Intent i) {
        try { startActivity(i); } catch (Exception e) { Toast.makeText(this, "No app found", Toast.LENGTH_SHORT).show(); }
    }

    private void media(int key) {
        AudioManager a = (AudioManager) getSystemService(AUDIO_SERVICE);
        a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    private void apps() {
        List<ResolveInfo> list = getPackageManager().queryIntentActivities(
            new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(list, new ResolveInfo.DisplayNameComparator(getPackageManager()));
        String[] names = new String[list.size()];
        for (int i = 0; i < names.length; i++) names[i] = list.get(i).loadLabel(getPackageManager()).toString();
        new AlertDialog.Builder(this).setTitle("Apps").setItems(names, (d, i) ->
            open(getPackageManager().getLaunchIntentForPackage(list.get(i).activityInfo.packageName))).show();
    }

    private void settings() {
        String[][] f = {{"name", "Your name", "DRIVER"}, {"car", "Car name", "MY CAR"},
            {"greet", "Greeting", "Welcome back"}, {"tag", "Tagline", "DRIVE SAFE"},
            {"top", "Top text (any language)", ""}, {"accent", "Accent color (#RRGGBB)", "#2F80FF"}};
        LinearLayout box = column();
        EditText[] e = new EditText[f.length];
        for (int i = 0; i < f.length; i++) {
            box.addView(text(f[i][1], 12, Color.GRAY));
            e[i] = new EditText(this);
            e[i].setSingleLine(); e[i].setText(get(f[i][0], f[i][2]));
            box.addView(e[i], -1, -2);
        }
        Button logo = new Button(this); logo.setText("Choose logo image"); logo.setOnClickListener(v -> pick(1));
        Button car = new Button(this); car.setText("Choose car image"); car.setOnClickListener(v -> pick(2));
        box.addView(logo); box.addView(car);
        ScrollView s = new ScrollView(this); s.addView(box);
        new AlertDialog.Builder(this).setTitle("Customize").setView(s).setPositiveButton("Save", (d, w) -> {
            SharedPreferences.Editor ed = p.edit();
            for (int i = 0; i < f.length; i++) ed.putString(f[i][0], e[i].getText().toString());
            ed.apply();
            welcome();
        }).show();
    }

    private void pick(int code) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*");
        try { startActivityForResult(i, code); } catch (Exception e) { Toast.makeText(this, "Install a file manager", Toast.LENGTH_LONG).show(); }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        try (InputStream in = getContentResolver().openInputStream(data.getData());
             OutputStream out = new FileOutputStream(new File(getFilesDir(), code == 1 ? "logo" : "car"))) {
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            Toast.makeText(this, "Image saved", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not load image", Toast.LENGTH_SHORT).show();
        }
    }
}
