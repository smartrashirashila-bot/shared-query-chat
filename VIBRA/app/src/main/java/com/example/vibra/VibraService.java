package com.example.vibra;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.os.*;
import android.view.*;
import android.widget.TextView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;
import java.util.HashMap;
import java.util.Map;

public class VibraService extends Service {
    private WindowManager wm; private View bubble; private DatabaseReference room; private ValueEventListener listener; private String uid; private long lastSeen=0;
    @Override public void onCreate(){super.onCreate();startForeground(41,notification());wm=(WindowManager)getSystemService(WINDOW_SERVICE);uid=FirebaseAuth.getInstance().getCurrentUser().getUid();}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        String code=intent==null?null:intent.getStringExtra("code");if(code==null)return START_NOT_STICKY;showBubble();
        room=FirebaseDatabase.getInstance("https://vibe-4d01d-default-rtdb.asia-southeast1.firebasedatabase.app").getReference("sessions").child(code);
        if(listener!=null)room.child("command").removeEventListener(listener);
        listener=new ValueEventListener(){public void onDataChange(DataSnapshot s){Long ts=s.child("timestamp").getValue(Long.class);String sender=s.child("sender").getValue(String.class);if(ts!=null&&ts>lastSeen){lastSeen=ts;if(sender!=null&&!sender.equals(uid))vibrate();}}public void onCancelled(DatabaseError e){}};
        room.child("command").addValueEventListener(listener);return START_STICKY;
    }
    private Notification notification(){String channel="vibra_status";if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(channel,"VIBRA connection",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}return new Notification.Builder(this,channel).setContentTitle("VIBRA is active").setContentText("Paired-phone listener is running").setSmallIcon(android.R.drawable.ic_dialog_info).build();}
    private void showBubble(){if(bubble!=null)return;TextView b=new TextView(this);b.setText("V");b.setTextColor(-1);b.setTextSize(22);b.setGravity(Gravity.CENTER);b.setBackgroundColor(0xFF7856FF);b.setElevation(12);b.setOnClickListener(v->sendPulse());bubble=b;
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(62,62,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.RIGHT|Gravity.CENTER_VERTICAL;p.x=18;wm.addView(bubble,p);}
    private void sendPulse(){if(room==null)return;Map<String,Object> cmd=new HashMap<>();cmd.put("sender",uid);cmd.put("timestamp",System.currentTimeMillis());room.child("command").setValue(cmd);}
    private void vibrate(){Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE);if(v==null)return;if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createOneShot(450,VibrationEffect.DEFAULT_AMPLITUDE));else v.vibrate(450);}
    @Override public void onDestroy(){if(room!=null&&listener!=null)room.child("command").removeEventListener(listener);if(bubble!=null)wm.removeView(bubble);super.onDestroy();}
    @Override public android.os.IBinder onBind(Intent i){return null;}
}
