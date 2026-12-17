package com.neuhack.app;
import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import java.util.HashMap;
import java.util.Map;
import android.text.InputType;
import java.util.Random;

public class MainActivity extends Activity {
 private final int bg=Color.rgb(12,17,28), panel=Color.rgb(24,33,49), accent=Color.rgb(65,190,255);
 private EditText camera,ads,gyro; private TextView status,scoreText,captureStatus; private AimView aimView; private Spinner scopePicker,weaponPicker; private String selectedScope="No Scope",selectedWeapon="M416"; private boolean pickerReady=false; private final Map<String,int[]> scopeValues=new HashMap<>(); private android.content.SharedPreferences prefs; private static final int CAPTURE_REQUEST=704;
 private int hits=0,misses=0,headshots=0,shots=0; private long startedAt,lastTargetMove; private int bestAccuracy=0; private boolean running=false; private final Handler handler=new Handler();
 private final Runnable timer=new Runnable(){ public void run(){
  if(!running)return; long left=30000-(SystemClock.elapsedRealtime()-startedAt);
  if(left<=0){running=false;aimView.setActive(false);int total=hits+misses;int accuracy=total==0?0:Math.round(hits*100f/total);bestAccuracy=Math.max(bestAccuracy,accuracy);prefs.edit().putInt("best_"+profileKey(),bestAccuracy).putInt("last_shots_"+profileKey(),shots).putInt("last_hits_"+profileKey(),hits).putInt("last_headshots_"+profileKey(),headshots).putInt("last_misses_"+profileKey(),misses).apply();status.setText("Practice complete · Accuracy "+accuracy+"% · Headshots "+headshots+" · Best "+bestAccuracy+"%");scoreText.setText("Shots: "+shots+"    Hits: "+hits+"    Headshots: "+headshots+"    Misses: "+misses+"    Accuracy: "+accuracy+"%");return;}
  if(SystemClock.elapsedRealtime()-lastTargetMove>1100){aimView.moveTarget();lastTargetMove=SystemClock.elapsedRealtime();}status.setText("Training Ground running · "+(left/1000+1)+" sec");handler.postDelayed(this,250);
 }};
 @Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);buildScreen();}
 private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
 private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(18),dp(12),dp(18),dp(18));return l;}
 private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));p.topMargin=dp(8);b.setLayoutParams(p);return b;}
 private EditText field(LinearLayout root,String title,String initial){TextView t=label(title,13,Color.LTGRAY);t.setPadding(0,dp(8),0,dp(4));root.addView(t);EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(InputType.TYPE_CLASS_NUMBER);e.setText(initial);e.setTextColor(Color.WHITE);e.setPadding(dp(12),dp(8),dp(12),dp(8));e.setBackgroundColor(panel);root.addView(e,new LinearLayout.LayoutParams(-1,dp(48)));return e;}
 private int val(EditText e){try{return Math.max(0,Math.min(400,Integer.parseInt(e.getText().toString())));}catch(Exception x){return 0;}}
 private void buildScreen(){
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(bg);LinearLayout root=column();
  TextView title=label("-NEU-HACK",27,Color.WHITE);title.setGravity(Gravity.CENTER);title.setPadding(0,dp(14),0,dp(4));root.addView(title);
  TextView sub=label("SENSITIVITY & AIM TRAINER",12,accent);sub.setGravity(Gravity.CENTER);sub.setPadding(0,0,0,dp(18));root.addView(sub);
  TextView note=label("Offline practice and optional advice overlay. No automatic aim or game-control functions.",13,Color.LTGRAY);note.setPadding(dp(12),dp(12),dp(12),dp(12));note.setBackgroundColor(panel);root.addView(note);
  TextView h=label("MY SENSITIVITY",16,Color.WHITE);h.setPadding(0,dp(20),0,dp(8));root.addView(h);
  prefs=getSharedPreferences("weapon_scope_profiles",MODE_PRIVATE);
  TextView gunLabel=label("GUN",13,Color.LTGRAY);gunLabel.setPadding(0,dp(8),0,dp(4));root.addView(gunLabel);
  weaponPicker=new Spinner(this);String[] weapons={"M416","AKM","SCAR-L","M16A4","AUG","Groza","Beryl M762","ACE32","QBZ","G36C","FAMAS","UMP45","UZI","Vector","Thompson","MP5K","PP-19 Bizon","P90","AWM","M24","Kar98k","Win94","Mosin-Nagant","Mini14","SKS","SLR","QBU","Mk14","Mk12","VSS","DP-28","M249","MG3","S12K","S1897","S686","DBS","NS2000"};ArrayAdapter<String> wa=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,weapons);wa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);weaponPicker.setAdapter(wa);root.addView(weaponPicker,new LinearLayout.LayoutParams(-1,dp(48)));
  TextView scopeLabel=label("SCOPE / SIGHT",13,Color.LTGRAY);scopeLabel.setPadding(0,dp(8),0,dp(4));root.addView(scopeLabel);
  scopePicker=new Spinner(this);String[] scopes={"No Scope","Red Dot","Holographic","2x Scope","3x Scope","4x Scope","6x Scope","8x Scope"};ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,scopes);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);scopePicker.setAdapter(adapter);root.addView(scopePicker,new LinearLayout.LayoutParams(-1,dp(48)));
  
  camera=field(root,"Camera sensitivity (0–400)","120");ads=field(root,"ADS sensitivity (0–400)","100");gyro=field(root,"Gyroscope sensitivity (0–400)","300");
  Button saveProfile=button("SAVE SENSITIVITY PROFILE");saveProfile.setOnClickListener(v->{saveScopeValues();status.setText(selectedWeapon+" · "+selectedScope+" sensitivity saved.");});root.addView(saveProfile);
  weaponPicker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> parent,View view,int position,long id){if(pickerReady)saveScopeValues();selectedWeapon=weapons[position];loadScopeValues();}public void onNothingSelected(android.widget.AdapterView<?> parent){}});
  scopePicker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> parent,View view,int position,long id){if(pickerReady)saveScopeValues();selectedScope=scopes[position];loadScopeValues();}public void onNothingSelected(android.widget.AdapterView<?> parent){}});
  pickerReady=true;loadScopeValues();
  TextView overlayHead=label("BGMI TRAINING GROUND COACH",16,Color.WHITE);overlayHead.setPadding(0,dp(22),0,dp(8));root.addView(overlayHead);
  root.addView(label("Show a small movable advice panel over BGMI. It does not read enemy/game data or change game settings.",13,Color.LTGRAY));
  Button showCoach=button("SHOW FLOATING COACH");showCoach.setOnClickListener(v->{if(android.os.Build.VERSION.SDK_INT>=23&&!android.provider.Settings.canDrawOverlays(this)){Intent permission=new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName()));startActivity(permission);}else{startService(new Intent(this,FloatingCoachService.class));status.setText("Floating coach started. Switch to BGMI Training Ground.");}});root.addView(showCoach);
  Button hideCoach=button("HIDE FLOATING COACH");hideCoach.setOnClickListener(v->stopService(new Intent(this,FloatingCoachService.class)));root.addView(hideCoach);
  TextView capHead=label("LIVE SCREEN ANALYSIS",16,Color.WHITE);capHead.setPadding(0,dp(22),0,dp(8));root.addView(capHead);
  root.addView(label("Start screen capture, switch to Training Ground, fire normally, then return here to review the screen-motion measurement. No game control.",13,Color.LTGRAY));
  captureStatus=label("Screen capture is off.",13,Color.LTGRAY);captureStatus.setPadding(0,dp(8),0,dp(4));root.addView(captureStatus);
  Button capture=button("START SCREEN ANALYSIS");capture.setOnClickListener(v->{MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);startActivityForResult(m.createScreenCaptureIntent(),CAPTURE_REQUEST);});root.addView(capture);
  Button stopCapture=button("STOP SCREEN ANALYSIS");stopCapture.setOnClickListener(v->stopService(new Intent(this,ScreenAnalysisService.class)));root.addView(stopCapture);
  Button refreshCapture=button("REFRESH ANALYSIS RESULT");refreshCapture.setOnClickListener(v->refreshCaptureStatus());root.addView(refreshCapture);
  TextView a=label("TRAINING GROUND FEEDBACK",15,Color.WHITE);a.setPadding(0,dp(18),0,dp(8));root.addView(a);
  root.addView(label("Choose how your aim feels. Adjustments are suggestions only; test them manually in the game.",13,Color.LTGRAY));
  Button over=button("Aim goes past target · Suggest -5");over.setOnClickListener(v->adjust(-5));root.addView(over);
  Button under=button("Aim stops short · Suggest +5");under.setOnClickListener(v->adjust(5));root.addView(under);
  Button keep=button("Aim feels controlled · Keep settings");keep.setOnClickListener(v->status.setText("Recommendation: keep your current values and retest."));root.addView(keep);
  TextView th=label("TRAINING GROUND",16,Color.WHITE);th.setPadding(0,dp(22),0,dp(8));root.addView(th);
  status=label("Tap START, then tap anywhere in the range to fire one practice bullet.",13,Color.LTGRAY);root.addView(status);
  scoreText=label("Shots: 0    Hits: 0    Headshots: 0    Misses: 0",14,Color.WHITE);scoreText.setPadding(0,dp(8),0,dp(8));root.addView(scoreText);
  aimView=new AimView();root.addView(aimView,new LinearLayout.LayoutParams(-1,dp(230)));
  Button start=button("START TRAINING GROUND");start.setOnClickListener(v->startTest());root.addView(start);
  TextView statsHead=label("MATCH STATS & HISTORY",16,Color.WHITE);statsHead.setPadding(0,dp(22),0,dp(8));root.addView(statsHead);
  root.addView(label("Record your own match results. These values are entered by you; they are not read from BGMI.",13,Color.LTGRAY));
  EditText matchKills=field(root,"Kills","0");EditText matchDamage=field(root,"Damage","0");EditText matchSurvival=field(root,"Survival time (minutes)","0");
  TextView matchSummary=label("",13,Color.LTGRAY);matchSummary.setPadding(0,dp(8),0,dp(8));root.addView(matchSummary);
  android.content.SharedPreferences matchPrefs=getSharedPreferences("match_stats",MODE_PRIVATE);
  Button saveMatch=button("SAVE MATCH RESULT");saveMatch.setOnClickListener(v->{int k=parseStat(matchKills),d=parseStat(matchDamage),m=parseStat(matchSurvival);int count=matchPrefs.getInt("count",0)+1;int totalKills=matchPrefs.getInt("kills",0)+k;int totalDamage=matchPrefs.getInt("damage",0)+d;String entry="Match "+count+" · "+k+" kills · "+d+" damage · "+m+" min";String history=entry+"\\n"+matchPrefs.getString("history","");String[] lines=history.split("\\n");StringBuilder recent=new StringBuilder();for(int i=0;i<Math.min(5,lines.length);i++){if(i>0)recent.append("\\n");recent.append(lines[i]);}matchPrefs.edit().putInt("count",count).putInt("kills",totalKills).putInt("damage",totalDamage).putString("history",recent.toString()).apply();matchSummary.setText("Saved matches: "+count+" · Total kills: "+totalKills+" · Total damage: "+totalDamage+"\\nRecent results:\\n"+recent);status.setText("Match result saved on this device.");});root.addView(saveMatch);
  matchSummary.setText("Saved matches: "+matchPrefs.getInt("count",0)+" · Total kills: "+matchPrefs.getInt("kills",0)+" · Total damage: "+matchPrefs.getInt("damage",0)+"\\nRecent results:\\n"+matchPrefs.getString("history","No match saved yet."));
  TextView foot=label("This is an offline aim simulator. Each tap is one practice bullet; it does not control PUBG/BGMI or guarantee the same in-game recoil.",12,Color.LTGRAY);foot.setPadding(0,dp(14),0,dp(10));root.addView(foot);
  scroll.addView(root);setContentView(scroll);
 }
 private int parseStat(EditText e){try{return Math.max(0,Math.min(100000,Integer.parseInt(e.getText().toString().trim())));}catch(Exception x){return 0;}}
 private String profileKey(){return selectedWeapon+"|"+selectedScope;}
 private void saveScopeValues(){if(camera!=null&&ads!=null&&gyro!=null){String k=profileKey();int[] v={val(camera),val(ads),val(gyro)};scopeValues.put(k,v);prefs.edit().putInt(k+"_camera",v[0]).putInt(k+"_ads",v[1]).putInt(k+"_gyro",v[2]).apply();}}
 private void loadScopeValues(){String k=profileKey();int[] v=scopeValues.get(k);if(v==null){v=new int[]{prefs.getInt(k+"_camera",120),prefs.getInt(k+"_ads",100),prefs.getInt(k+"_gyro",300)};scopeValues.put(k,v);}camera.setText(""+v[0]);ads.setText(""+v[1]);gyro.setText(""+v[2]);if(status!=null)status.setText(selectedWeapon+" · "+selectedScope+" profile loaded.");}
 private void refreshCaptureStatus(){android.content.SharedPreferences p=getSharedPreferences("screen_analysis",MODE_PRIVATE);captureStatus.setText("Capture: "+(p.getBoolean("active",false)?"ON":"OFF")+" · Frames: "+p.getLong("frames",0)+" · Screen motion: "+p.getInt("motion",0)+"/100");}
 @Override protected void onResume(){super.onResume();if(captureStatus!=null)refreshCaptureStatus();}
 @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode==CAPTURE_REQUEST&&resultCode==RESULT_OK&&data!=null){Intent i=new Intent(this,ScreenAnalysisService.class);i.putExtra("resultCode",resultCode);i.putExtra("data",data);if(android.os.Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);captureStatus.setText("Screen capture started. Switch to Training Ground.");}}
 private void adjust(int d){camera.setText(""+Math.max(0,Math.min(400,val(camera)+d)));ads.setText(""+Math.max(0,Math.min(400,val(ads)+d)));gyro.setText(""+Math.max(0,Math.min(400,val(gyro)+d)));saveScopeValues();status.setText(selectedWeapon+" · "+selectedScope+": suggested "+(d>0?"+5":"-5")+" on all three values. Test manually before keeping.");}
 private void startTest(){hits=0;misses=0;headshots=0;shots=0;bestAccuracy=prefs.getInt("best_"+profileKey(),0);running=true;startedAt=SystemClock.elapsedRealtime();lastTargetMove=startedAt;scoreText.setText("Shots: 0    Hits: 0    Headshots: 0    Misses: 0");aimView.setActive(true);aimView.moveTarget();status.setText("Training Ground running · 30 sec");handler.removeCallbacks(timer);handler.post(timer);}
 private class AimView extends View{
  private final Paint p=new Paint(3);private final Random random=new Random();private float x=.5f,y=.5f,radius=dp(28),lastShotX=-100,lastShotY=-100;private boolean active=false,lastShotHit=false;
  AimView(){super(MainActivity.this);setBackgroundColor(Color.rgb(17,25,39));}
  void setActive(boolean b){active=b;invalidate();}
  void moveTarget(){x=.12f+random.nextFloat()*.76f;y=.16f+random.nextFloat()*.68f;invalidate();}
  @Override protected void onDraw(Canvas c){super.onDraw(c);if(!active){p.setColor(Color.LTGRAY);p.setTextSize(dp(14));c.drawText("Your practice area",dp(16),getHeight()/2f,p);return;}float cx=x*getWidth(),cy=y*getHeight();p.setColor(accent);c.drawCircle(cx,cy,radius,p);p.setColor(Color.WHITE);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawCircle(cx,cy,radius*.48f,p);p.setStyle(Paint.Style.FILL);p.setColor(Color.rgb(255,190,70));c.drawCircle(cx,cy-radius*.55f,radius*.24f,p);if(lastShotX>=0){p.setColor(lastShotHit?Color.GREEN:Color.RED);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawCircle(lastShotX,lastShotY,dp(7),p);p.setStyle(Paint.Style.FILL);}}
  @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN&&active){shots++;lastShotX=e.getX();lastShotY=e.getY();float dx=e.getX()-x*getWidth(),dy=e.getY()-y*getHeight();float d2=dx*dx+dy*dy;lastShotHit=d2<=radius*radius;if(lastShotHit){hits++;float headY=dy+radius*.55f;if(d2<=radius*radius*.18f && Math.abs(headY)<=radius*.24f)headshots++;}else misses++;moveTarget();int accuracy=shots==0?0:Math.round(hits*100f/shots);scoreText.setText("Shots: "+shots+"    Hits: "+hits+"    Headshots: "+headshots+"    Misses: "+misses+"    Accuracy: "+accuracy+"%");status.setText("Practice running · "+(d2<=radius*radius?"HIT":"MISS")+" · "+accuracy+"% accuracy");return true;}return true;}
 }
 @Override protected void onDestroy(){running=false;handler.removeCallbacksAndMessages(null);super.onDestroy();}
}