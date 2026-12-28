package com.sharmin.mylifereminder;
import android.app.*;
import android.content.*;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
public final class AlarmService {
 static final String CHANNEL="reminder_notification_tone_v2";
 static final String SILENT_CHANNEL="reminder_silent_v2";
 static final int ID=44000;
 static int notificationId(long id){return ID+(int)(id%100000);}
 static void createChannels(Context c){
  if(Build.VERSION.SDK_INT<26)return;
  NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
  if(nm.getNotificationChannel(CHANNEL)==null){
   NotificationChannel ch=new NotificationChannel(CHANNEL,"Reminder notifications (sound)",NotificationManager.IMPORTANCE_HIGH);
   ch.setDescription("Phone's default notification tone, once per reminder");
   Uri uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
   AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
   ch.setSound(uri,attrs);
   ch.enableVibration(true);
   ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
   nm.createNotificationChannel(ch);
  }
  if(nm.getNotificationChannel(SILENT_CHANNEL)==null){
   NotificationChannel ch=new NotificationChannel(SILENT_CHANNEL,"Silent reminders",NotificationManager.IMPORTANCE_HIGH);
   ch.setSound(null,null);
   ch.enableVibration(false);
   ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
   nm.createNotificationChannel(ch);
  }
 }
 static void alert(Context c,Reminder r){
  createChannels(c);
  NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
  Intent i=new Intent(c,AlarmActivity.class);
  i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  i.putExtra("id",r.id);
  PendingIntent open=PendingIntent.getActivity(c,(int)(r.id%100000),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,r.sound?CHANNEL:SILENT_CHANNEL):new Notification.Builder(c);
  String body=r.details==null||r.details.trim().length()==0?"Tap to see your reminder":r.details;
  b.setSmallIcon(android.R.drawable.ic_popup_reminder)
   .setContentTitle(r.title)
   .setContentText(body.replace('\n',' '))
   .setStyle(new Notification.BigTextStyle().bigText(body))
   .setCategory(Notification.CATEGORY_ALARM)
   .setPriority(Notification.PRIORITY_MAX)
   .setContentIntent(open)
   .setAutoCancel(true)
   .setVisibility(Notification.VISIBILITY_PUBLIC)
   .setShowWhen(true);
  if(Build.VERSION.SDK_INT<26){
   if(r.sound)b.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
   if(r.vibration)b.setVibrate(new long[]{0,350,180,350});
  }
  if(r.fullScreen){b.setFullScreenIntent(open,true);}
  try{nm.notify(notificationId(r.id),b.build());}catch(SecurityException ignored){}
 }
}