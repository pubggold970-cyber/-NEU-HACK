package com.neuhack.app;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class FloatingCoachService extends Service {
 private static final String CHANNEL="neu_hack_coach";\n private WindowManager wm; private View panel; private TextView advice;
 private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
 private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);return t;}
 private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextSize(11);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(35,57,78)));return b;}
 @Override public void onCreate(){super.onCreate();if(!Settings.canDrawOverlays(this)){stopSelf();return;}if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel(CHANNEL,"Training coach",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);startForeground(705,new Notification.Builder(this,CHANNEL).setContentTitle("NEU-HACK training coach").setContentText("Floating advice panel is active").setSmallIcon(android.R.drawable.ic_menu_info_details).build());}else{startForeground(705,new Notification.Builder(this).setContentTitle("NEU-HACK training coach").setContentText("Floating advice panel is active").setSmallIcon(android.R.drawable.ic_menu_info_details).build());}wm=(WindowManager)getSystemService(WINDOW_SERVICE);build();}
 private void build(){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(10),dp(8),dp(10),dp(8));box.setBackgroundColor(Color.rgb(18,27,42));
  TextView head=text("NEU-HACK · TRAINING COACH   ⋮",13);head.setPadding(0,0,0,dp(6));box.addView(head);
  advice=text("Choose the symptom you feel. Advice only — BGMI settings are not changed.",11);box.addView(advice);
  Button up=button("RECOIL GOES UP · GYRO +5");up.setOnClickListener(v->advice.setText("Try Gyroscope +5 for this weapon/scope, then test a short spray. If you do not use gyro, adjust ADS +5 instead. This is a suggestion, not a live measurement."));
  box.addView(up);
  Button over=button("AIM OVERSHOOTS · SENSITIVITY -5");over.setOnClickListener(v->advice.setText("Try reducing the sensitivity used for that action by 5. Change only one value, test again, and keep it only if control improves."));
  box.addView(over);
  Button steady=button("AIM CONTROLLED · KEEP");steady.setOnClickListener(v->advice.setText("Keep the current weapon/scope profile. No change recommended."));
  box.addView(steady);
  Button close=button("HIDE PANEL");close.setOnClickListener(v->stopSelf());box.addView(close);
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(dp(252),WindowManager.LayoutParams.WRAP_CONTENT,Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
  p.gravity=Gravity.TOP|Gravity.RIGHT;p.x=dp(10);p.y=dp(130);
  head.setOnTouchListener(new View.OnTouchListener(){int sx,sy;float tx,ty;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){sx=p.x;sy=p.y;tx=e.getRawX();ty=e.getRawY();return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){p.x=sx-(int)(e.getRawX()-tx);p.y=sy+(int)(e.getRawY()-ty);wm.updateViewLayout(panel,p);return true;}return e.getAction()==MotionEvent.ACTION_UP;}});
  panel=box;wm.addView(panel,p);
 }
 @Override public int onStartCommand(Intent i,int f,int id){return START_NOT_STICKY;}
 @Override public void onDestroy(){if(panel!=null&&wm!=null){try{wm.removeView(panel);}catch(Exception ignored){}panel=null;}super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}
