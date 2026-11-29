package com.example.vibra;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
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

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        auth = FirebaseAuth.getInstance();
        sessions = FirebaseDatabase.getInstance(DB_URL).getReference("sessions");
        buildUi();
        if (auth.getCurrentUser() == null) signIn(); else status.setText("Signed in. Create a room or join a room.");
    }
    private void buildUi() {
        LinearLayout root = new LinearLayout(this); root.setOrientation(1); root.setPadding(28,36,28,24); root.setGravity(Gravity.CENTER_HORIZONTAL); root.setBackgroundColor(0xFF17151F);
        TextView title = new TextView(this); title.setText("V I B R A"); title.setTextSize(30); title.setTextColor(0xFFFFFFFF); title.setGravity(Gravity.CENTER); root.addView(title,new LinearLayout.LayoutParams(-1,90));
        TextView sub = new TextView(this); sub.setText("Pair two phones. Tap the floating button to send a vibration."); sub.setTextColor(0xFFCBC5DC); sub.setTextSize(16); sub.setGravity(Gravity.CENTER); root.addView(sub);
        status = new TextView(this); status.setText("Connecting to Firebase…"); status.setTextColor(0xFFB8A8FF); status.setPadding(0,24,0,24); root.addView(status);
        Button create = button("CREATE PAIRING CODE"); root.addView(create,params()); create.setOnClickListener(v->createRoom());
        codeInput = new EditText(this); codeInput.setSingleLine(true); codeInput.setHint("Enter 8-digit pairing code"); codeInput.setHintTextColor(0xFF8D879B); codeInput.setTextColor(0xFFFFFFFF); codeInput.setTextSize(18); root.addView(codeInput,params());
        Button join = button("JOIN PHONE"); root.addView(join,params()); join.setOnClickListener(v->joinRoom());
        TextView note = new TextView(this); note.setText("Keep VIBRA open on both phones. Allow display-over-other-apps when prompted."); note.setTextColor(0xFF8D879B); note.setPadding(0,28,0,0); root.addView(note); setContentView(root);
    }
    private LinearLayout.LayoutParams params(){ LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,58); p.setMargins(0,10,0,10); return p; }
    private Button button(String s){ Button b=new Button(this); b.setText(s); b.setTextColor(-1); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF7856FF)); return b; }
    private void signIn(){ auth.signInAnonymously().addOnSuccessListener(r->status.setText("Firebase connected. Create a room or join a room.")).addOnFailureListener(e->status.setText("Sign-in failed: "+e.getMessage())); }
    private void createRoom(){
        if(auth.getCurrentUser()==null){signIn();toast("Signing in. Try again.");return;}
        String code=String.format(java.util.Locale.US,"%08d",new SecureRandom().nextInt(100000000)); String uid=auth.getCurrentUser().getUid();
        Map<String,Object> room=new HashMap<>(); room.put("hostUid",uid); room.put("guestUid",""); room.put("createdAt",System.currentTimeMillis());
        sessions.child(code).setValue(room).addOnSuccessListener(x->{codeInput.setText(code);activate(code);status.setText("Pairing code: "+code+"\nShare it with the other phone.");}).addOnFailureListener(e->toast("Could not create room: "+e.getMessage()));
    }
    private void joinRoom(){
        String code=codeInput.getText().toString().trim(); if(!code.matches("\\d{8}")){toast("Enter the 8-digit code.");return;}
        if(auth.getCurrentUser()==null){signIn();toast("Signing in. Try again.");return;}
        String uid=auth.getCurrentUser().getUid(); DatabaseReference room=sessions.child(code);
        room.get().addOnSuccessListener(s->{if(!s.exists()){toast("Pairing code not found.");return;} String host=s.child("hostUid").getValue(String.class); String guest=s.child("guestUid").getValue(String.class);
            if(uid.equals(host)){activate(code);return;} if(guest!=null&&!guest.isEmpty()&&!uid.equals(guest)){toast("Room already paired.");return;}
            room.child("guestUid").setValue(uid).addOnSuccessListener(x->{status.setText("Paired. Floating button enabled.");activate(code);}).addOnFailureListener(e->toast("Join failed: "+e.getMessage()));
        }).addOnFailureListener(e->toast("Could not check code: "+e.getMessage()));
    }
    private void activate(String code){
        if(!Settings.canDrawOverlays(this)){status.setText("Grant Display over other apps, then return.");startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}
        Intent i=new Intent(this,VibraService.class);i.putExtra("code",code);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("VIBRA active for room "+code);
    }
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
}
