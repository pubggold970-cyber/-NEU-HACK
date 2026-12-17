package com.neuhack.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.nio.ByteBuffer;

public class ScreenAnalysisService extends Service {
 private static final String CHANNEL="neu_hack_capture";
 private MediaProjection projection;
 private VirtualDisplay virtualDisplay;
 private ImageReader reader;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private int width,height,density,motion=0;
 private int[] previous;
 private long frames=0,lastSample=0;
 private android.content.SharedPreferences prefs;

 @Override public void onCreate(){
  super.onCreate();
  prefs=getSharedPreferences("screen_analysis",MODE_PRIVATE);
  createChannel();
 }
 private void createChannel(){
  if(Build.VERSION.SDK_INT>=26){
   NotificationChannel c=new NotificationChannel(CHANNEL,"Screen analysis",NotificationManager.IMPORTANCE_LOW);
   ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
  }
 }
 private Notification notification(){
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
  return b.setContentTitle("NEU-HACK screen analysis").setContentText("Measuring screen movement locally").setSmallIcon(android.R.drawable.ic_menu_camera).setOngoing(true).build();
 }
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  if(intent==null||!intent.hasExtra("data")){stopSelf();return START_NOT_STICKY;}
  if(Build.VERSION.SDK_INT>=29)startForeground(704,notification(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
  else startForeground(704,notification());
  int result=intent.getIntExtra("resultCode",0);
  Intent data=intent.getParcelableExtra("data");
  try{
   MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
   projection=m.getMediaProjection(result,data);
   if(projection==null){stopSelf();return START_NOT_STICKY;}
   DisplayMetrics dm=new DisplayMetrics();
   ((WindowManager)getSystemService(WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(dm);
   width=dm.widthPixels;height=dm.heightPixels;density=dm.densityDpi;
   reader=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,2);
   reader.setOnImageAvailableListener(r->analyzeFrame(r),handler);
   projection.registerCallback(new MediaProjection.Callback(){@Override public void onStop(){stopSelf();}},handler);
   virtualDisplay=projection.createVirtualDisplay("NEU-HACK-analysis",width,height,density,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);
   prefs.edit().putBoolean("active",true).putLong("frames",0).putInt("motion",0).apply();
  }catch(Exception e){prefs.edit().putBoolean("active",false).putString("error",e.getClass().getSimpleName()).apply();stopSelf();}
  return START_NOT_STICKY;
 }
 private void analyzeFrame(ImageReader source){
  Image image=null;
  try{
   image=source.acquireLatestImage();
   if(image==null)return;
   long now=android.os.SystemClock.elapsedRealtime();
   if(now-lastSample<350)return;
   lastSample=now;
   Image.Plane plane=image.getPlanes()[0];
   ByteBuffer buffer=plane.getBuffer();
   int row=plane.getRowStride(),pixel=plane.getPixelStride();
   final int cols=12,rows=12;
   int[] sample=new int[cols*rows];
   int[] zoneMotion=new int[9];
   int n=0;
   for(int gy=0;gy<rows;gy++)for(int gx=0;gx<cols;gx++){
    int x=(gx*width/cols)+width/(cols*2);
    int y=(gy*height/rows)+height/(rows*2);
    int index=y*row+x*pixel;
    if(index+2>=buffer.limit()){sample[n++]=0;continue;}
    int rr=buffer.get(index)&255,gg=buffer.get(index+1)&255,bb=buffer.get(index+2)&255;
    sample[n++]=(rr*30+gg*59+bb*11)/100;
   }
   int moving=0;
   if(previous!=null){
    long diff=0;
    for(int i=0;i<sample.length;i++){
     int delta=Math.abs(sample[i]-previous[i]);
     diff+=delta;
     if(delta>=22){
      moving++;
      int gx=i%cols,gy=i/cols;
      int zone=(gy<4?0:gy<8?1:2)*3+(gx<4?0:gx<8?1:2);
      zoneMotion[zone]++;
     }
    }
    int instant=(int)Math.min(100,(diff/(sample.length*255.0))*500.0);
    motion=(motion*3+instant)/4;
   }
   previous=sample;frames++;
   String[] names={"Top-left","Top","Top-right","Left","Center","Right","Bottom-left","Bottom","Bottom-right"};
   int best=-1,bestCount=0;
   for(int i=0;i<zoneMotion.length;i++)if(zoneMotion[i]>bestCount){bestCount=zoneMotion[i];best=i;}
   String zoneSummary="No clear movement";
   if(best>=0&&bestCount>=2)zoneSummary=names[best]+" ("+bestCount+" moving samples)";
   prefs.edit().putLong("frames",frames).putInt("motion",motion)
    .putInt("moving_cells",moving).putString("motion_zone",zoneSummary)
    .putBoolean("active",true).apply();
  }catch(Exception ignored){}finally{if(image!=null)image.close();}
 }
 @Override public void onDestroy(){
  prefs.edit().putBoolean("active",false).apply();
  if(virtualDisplay!=null)virtualDisplay.release();
  if(reader!=null)reader.close();
  if(projection!=null)projection.stop();
  stopForeground(true);
  super.onDestroy();
 }
 @Override public IBinder onBind(Intent intent){return null;}
}