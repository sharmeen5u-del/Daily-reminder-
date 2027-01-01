package com.sharmin.ajkiranna;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;
import android.net.Uri;
import java.io.*;
import java.time.*;

final class KitchenReminder {
    static final String ACTION="com.sharmin.ajkiranna.DAILY_MENU_REMINDER";
    static final String CHANNEL="daily_cooking_menu_v2";
    static final String DATE_EXTRA="menu_date";
    static final String SLOT_EXTRA="menu_slot";
    static final String NOTIFICATION_ID_EXTRA="menu_notification_id";
    static final String OPEN_ACTION="com.sharmin.ajkiranna.OPEN_MENU_DETAIL";
    static final String APP_NAME="আজ কি রান্না করবো?";
    static final String PREFS="kitchen_plan_v1";
    static final String[] LABELS={"সকাল • নাস্তা ও দুপুর","সন্ধ্যা • রাতের রান্না","রাত • আগামীকালের পরিকল্পনা"};
    static final int[] HOURS={10,18,22};

    static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);}
    static int hour(Context c,int i){return PlanStore.reminderHour(c,i);}
    static int minute(Context c,int i){return PlanStore.reminderMinute(c,i);}
    static boolean enabled(Context c,int i){return PlanStore.reminderEnabled(c,i);}
    static boolean exact(Context c){
        AlarmManager a=c.getSystemService(AlarmManager.class);
        return Build.VERSION.SDK_INT<31 || a.canScheduleExactAlarms();
    }
    static boolean notifications(Context c){
        if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return false;
        NotificationManager n=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=n.getNotificationChannel(CHANNEL);
        return n.areNotificationsEnabled() && (ch==null||ch.getImportance()!=NotificationManager.IMPORTANCE_NONE);
    }
    static void channel(Context c){
        NotificationManager n=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=new NotificationChannel(CHANNEL,"দৈনিক রান্নার রিমাইন্ডার",NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("আজকের রান্না ও আগামীকালের পরিকল্পনার জন্য তিনটি নোটিফিকেশন");
        ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
        ch.enableVibration(true);ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        n.createNotificationChannel(ch);
    }
    static final String ALARM_VERSION="single_plan_alarm_v3";
    private static PendingIntent pending(Context c,int i,long when,int flags){
        Intent intent=new Intent(c,KitchenReminderReceiver.class).setAction(ACTION).putExtra("slot",i).putExtra("when",when).putExtra(ALARM_VERSION,true);
        return PendingIntent.getBroadcast(c,6000+i,intent,flags|PendingIntent.FLAG_IMMUTABLE);
    }
    static void scheduleAll(Context c){
        PlanStore.ensureCarryState(c);channel(c);
        if(prefs(c).getBoolean(PlanStore.CLEAR_STALE,false)){
            NotificationManager manager=c.getSystemService(NotificationManager.class);
            for(int i=0;i<3;i++)manager.cancel(6100+i);manager.cancel(6999);
            prefs(c).edit().putBoolean(PlanStore.CLEAR_STALE,false).apply();
        }
        for(int i=0;i<3;i++)schedule(c,i);
    }
    static void schedule(Context c,int i){
        AlarmManager a=c.getSystemService(AlarmManager.class);
        PendingIntent old=pending(c,i,0,PendingIntent.FLAG_NO_CREATE);
        if(old!=null){a.cancel(old);old.cancel();}
        if(!enabled(c,i)){
            prefs(c).edit().remove("rem_when_"+i).apply();
            c.getSystemService(NotificationManager.class).cancel(6100+i);return;
        }
        long when=MenuDates.nextAlarm(ZonedDateTime.now(),hour(c,i),minute(c,i));
        prefs(c).edit().putLong("rem_when_"+i,when).apply();
        PendingIntent p=pending(c,i,when,PendingIntent.FLAG_UPDATE_CURRENT);
        try{
            if(exact(c))a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,p);
            else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,p);
        }catch(SecurityException e){a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,p);}
    }
    static String asset(Context c,String path){
        StringBuilder b=new StringBuilder();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getAssets().open(path),"UTF-8"))){
            String line;while((line=r.readLine())!=null)b.append(line).append("\n");
        }catch(IOException e){}
        return b.toString();
    }
    static String[] meals(Context c,LocalDate date){return PlanStore.meals(c,PlanStore.rowForDate(c,date));}
    static String[] labels(Context c){
        String[] names=new String[PlanStore.groups(c)];
        for(int i=0;i<names.length;i++)names[i]=PlanStore.label(c,i);
        return names;
    }
    static final String MENUS_EXTRA="menu_snapshot";
    static final String LABELS_EXTRA="menu_labels";
    static String title(int slot){
        return slot==0?"নাস্তা ও দুপুরের মেনু":slot==1?"রাতের রান্না":"আগামীকালের রান্নার পরিকল্পনা";
    }
    static Intent detailIntent(Context c,int slot,LocalDate date,int notificationId){
        return new Intent(c,ReminderDetailActivity.class).setAction(OPEN_ACTION)
            .setData(Uri.parse("kitchen://menu/"+slot+"/"+date+"/"+notificationId))
            .putExtra(DATE_EXTRA,date.toString()).putExtra(SLOT_EXTRA,slot)
            .putExtra(NOTIFICATION_ID_EXTRA,notificationId)
            .putExtra(MENUS_EXTRA,meals(c,date)).putExtra(LABELS_EXTRA,labels(c));
    }
    static Intent lastDetailIntent(Context c){
        SharedPreferences p=prefs(c);String saved=p.getString("last_reminder_date",null);
        if(saved==null)return null;
        try{
          int slot=Math.max(0,Math.min(2,p.getInt("last_reminder_slot",0)));
          Intent intent=detailIntent(c,slot,LocalDate.parse(saved),-1);
          int n=p.getInt("last_reminder_groups",0);
          if(n>=1&&n<=2){
            String[] names=new String[n], menus=new String[6];
            for(int i=0;i<n;i++)names[i]=p.getString("last_reminder_label_"+i,i==0?"Me":"Husband");
            for(int i=0;i<6;i++)menus[i]=p.getString("last_reminder_menu_"+i,"");
            intent.putExtra(MENUS_EXTRA,menus).putExtra(LABELS_EXTRA,names);
          }
          return intent;
        }catch(Exception e){return null;}
    }
    private static String pair(String title,String[] m,String[] names,int i){
        StringBuilder out=new StringBuilder(title);
        for(int j=0;j<names.length;j++)out.append("\n").append(names[j]).append(": ").append(m[i+j]);
        return out.toString();
    }
    static void notifyMenu(Context c,int slot,LocalDate alarmDate,boolean test){
        if(!test&&!PlanStore.shouldDeliver(c,slot))return;
        channel(c);
        if(!notifications(c))return;
        LocalDate date=slot==2?alarmDate.plusDays(1):alarmDate;
        String[] m=meals(c,date);String[] names=labels(c);
        String title=title(slot);
        String detail=slot==0?pair("নাস্তা",m,names,0)+"\n\n"+pair("দুপুর",m,names,2):
            slot==1?pair("রাত",m,names,4):pair("নাস্তা",m,names,0)+"\n\n"+pair("দুপুর",m,names,2)+"\n\n"+pair("রাত",m,names,4)+"\n\nঅ্যাপে সাপ্তাহিক বাজারের তালিকা দেখো।";
        if(PlanStore.linkedLunch(c,0)||PlanStore.linkedLunch(c,1)){
            if(slot==0)detail+="\n\nদুপুরে: গত রাতের রাখা খাবার (যাদের জন্য প্রযোজ্য)।";
            if(slot==1||slot==2)detail+="\n\nরাতে আগামীকাল দুপুরের জন্যও রান্না রাখো।";
        }
        if(test)title="টেস্ট • "+title;
        int ident=test?6999:6100+slot;
        Intent open=detailIntent(c,slot,date,ident).putExtra(MENUS_EXTRA,m).putExtra(LABELS_EXTRA,names);
        PendingIntent content=TaskStackBuilder.create(c)
            .addNextIntent(new Intent(c,KitchenActivity.class).putExtra(DATE_EXTRA,date.toString()))
            .addNextIntent(open)
            .getPendingIntent(ident,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        if(!test){
            SharedPreferences.Editor e=prefs(c).edit().putString("last_reminder_date",date.toString()).putInt("last_reminder_slot",slot).putInt("last_reminder_groups",names.length);
            for(int j=0;j<names.length;j++)e.putString("last_reminder_label_"+j,names[j]);
            for(int j=0;j<6;j++)e.putString("last_reminder_menu_"+j,m[j]);e.apply();
        }
        Notification publicVersion=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_kitchen_notification)
            .setContentTitle(APP_NAME).setContentText("রান্নার মেনু দেখতে ট্যাপ করো।").build();
        Notification n=new Notification.Builder(c,CHANNEL)
            .setSmallIcon(R.drawable.ic_kitchen_notification).setColor(0xFFE77A4F)
            .setContentTitle(title).setContentText(slot==1?m[4]:"মেনু দেখতে ট্যাপ করো")
            .setStyle(new Notification.BigTextStyle().bigText(detail))
            .setContentIntent(content)
            .addAction(new Notification.Action.Builder(R.drawable.ic_kitchen_notification,"মেনু দেখো",content).build())
            .setAutoCancel(false).setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(publicVersion).build();
        try{c.getSystemService(NotificationManager.class).notify(ident,n);}catch(SecurityException ignored){}
    }
}
