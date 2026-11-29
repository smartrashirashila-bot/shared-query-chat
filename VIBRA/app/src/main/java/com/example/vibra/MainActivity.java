package com.example.vibra;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private FirebaseAuth auth;
    private DatabaseReference sessions;
    private EditText codeInput;
    private TextView status;
    private static final String DB_URL = "https://vibe-4d01d-default-rtdb.asia-southeast1.firebasedatabase.app";
    private String pendingRoomCode;
    private boolean waitingForOverlay = false;

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        auth = FirebaseAuth.getInstance();
        sessions = FirebaseDatabase.getInstance(DB_URL).getReference("sessions");
        buildUi();
        if (auth.getCurrentUser() == null) signIn();
        else status.setText("Signed in. Create a room or join a room.");
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(20));
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.rgb(23,21,31));

        TextView title = new TextView(this);
        title.setText("V I B R A");
        title.setTextSize(30);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(58)));

        TextView sub = new TextView(this);
        sub.setText("Pair two phones. Tap the floating button to send a vibration.");
        sub.setTextColor(0xFFCBC5DC);
        sub.setTextSize(16);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub, new LinearLayout.LayoutParams(-1, -2));

        status = new TextView(this);
        status.setText("Connecting to Firebase…");
        status.setTextColor(0xFFB8A8FF);
        status.setTextSize(16);
        status.setPadding(0, dp(18), 0, dp(18));
        root.addView(status, new LinearLayout.LayoutParams(-1, -2));

        Button create = makeButton("CREATE PAIRING CODE");
        root.addView(create, buttonParams());
        create.setOnClickListener(v -> createRoom());

        codeInput = new EditText(this);
        codeInput.setSingleLine(true);
        codeInput.setHint("Enter 8-digit pairing code");
        codeInput.setHintTextColor(0xFFAAA3B8);
        codeInput.setTextColor(Color.WHITE);
        codeInput.setTextSize(18);
        codeInput.setPadding(dp(14), 0, dp(14), 0);
        codeInput.setBackgroundTintList(ColorStateList.valueOf(0xFFB8A8FF));
        root.addView(codeInput, buttonParams());

        Button join = makeButton("JOIN PHONE");
        root.addView(join, buttonParams());
        join.setOnClickListener(v -> joinRoom());

        TextView note = new TextView(this);
        note.setText("Keep VIBRA open on both phones. Allow display-over-other-apps when prompted.");
        note.setTextColor(0xFFAAA3B8);
        note.setTextSize(14);
        note.setPadding(0, dp(20), 0, 0);
        root.addView(note);

        setContentView(root);
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(56));
        p.setMargins(0, dp(7), 0, dp(7));
        return p;
    }

    private Button makeButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(15);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF7856FF);
        bg.setCornerRadius(dp(10));
        b.setBackground(bg);
        b.setMinHeight(dp(56));
        b.setPadding(dp(12), 0, dp(12), 0);
        return b;
    }

    private void signIn() {
        auth.signInAnonymously()
            .addOnSuccessListener(r -> status.setText("Firebase connected. Create a room or join a room."))
            .addOnFailureListener(e -> status.setText("Sign-in failed: " + e.getMessage()));
    }

    private void createRoom() {
        if (auth.getCurrentUser() == null) { signIn(); toast("Signing in. Try again."); return; }
        String code = String.format(java.util.Locale.US, "%08d", new SecureRandom().nextInt(100000000));
        String uid = auth.getCurrentUser().getUid();
        Map<String,Object> room = new HashMap<>();
        room.put("hostUid", uid); room.put("guestUid", ""); room.put("createdAt", System.currentTimeMillis());
        sessions.child(code).setValue(room)
            .addOnSuccessListener(x -> {
                codeInput.setText(code);
                status.setText("Pairing code: " + code + "\nShare it with the other phone.");
                activate(code);
            })
            .addOnFailureListener(e -> toast("Could not create room: " + e.getMessage()));
    }

    private void joinRoom() {
        String code = codeInput.getText().toString().trim();
        if (!code.matches("\\d{8}")) { toast("Enter the 8-digit pairing code."); return; }
        if (auth.getCurrentUser() == null) { signIn(); toast("Signing in. Try again."); return; }
        String uid = auth.getCurrentUser().getUid();
        DatabaseReference room = sessions.child(code);
        room.get().addOnSuccessListener(s -> {
            if (!s.exists()) { toast("Pairing code not found."); return; }
            String host = s.child("hostUid").getValue(String.class);
            String guest = s.child("guestUid").getValue(String.class);
            if (uid.equals(host) || uid.equals(guest)) { activate(code); return; }
            if (guest != null && !guest.isEmpty()) { toast("Room already paired."); return; }
            room.child("guestUid").setValue(uid)
                .addOnSuccessListener(x -> { status.setText("Paired. Floating button enabled."); activate(code); })
                .addOnFailureListener(e -> toast("Join failed: " + e.getMessage()));
        }).addOnFailureListener(e -> toast("Could not check code: " + e.getMessage()));
    }

    @Override protected void onResume() {
        super.onResume();
        if (waitingForOverlay && pendingRoomCode != null && Settings.canDrawOverlays(this)) {
            waitingForOverlay = false;
            startVibraService(pendingRoomCode);
        }
    }

    private void activate(String code) {
        pendingRoomCode = code;
        if (!Settings.canDrawOverlays(this)) {
            waitingForOverlay = true;
            status.setText("Grant Display over other apps, then return.");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            return;
        }
        startVibraService(code);
    }

    private void startVibraService(String code) {
        Intent i = new Intent(this, VibraService.class);
        i.putExtra("code", code);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        status.setText("VIBRA active for room " + code + ". Floating V should now appear.");
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}