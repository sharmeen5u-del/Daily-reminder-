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
    static int hour(Context c,int i){return prefs(c).getInt("rem_hour_"+i,HOURS[i]);}
    static int minute(Context c,int i){return prefs(c).getInt("rem_min_"+i,0);}
    static boolean enabled(Context c,int i){return prefs(c).getBoolean("rem_enabled_"+i,true);}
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
    private static PendingIntent pending(Context c,int i,long when,int flags){
        Intent intent=new Intent(c,KitchenReminderReceiver.class).setAction(ACTION).putExtra("slot",i).putExtra("when",when);
        return PendingIntent.getBroadcast(c,6000+i,intent,flags|PendingIntent.FLAG_IMMUTABLE);
    }
    static void scheduleAll(Context c){
        channel(c);
        for(int i=0;i<3;i++)schedule(c,i);
    }
    static void schedule(Context c,int i){
        AlarmManager a=c.getSystemService(AlarmManager.class);
        PendingIntent old=pending(c,i,0,PendingIntent.FLAG_NO_CREATE);
        if(old!=null){a.cancel(old);old.cancel();}
        if(!enabled(c,i)){prefs(c).edit().remove("rem_when_"+i).apply();return;}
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
    static String[] meals(Context c,LocalDate date){
        int row=MenuDates.row(date);String[] lines=asset(c,"menus.txt").split("\n");
        String[] values=row<lines.length?lines[row].split("\\|",-1):new String[0];
        String[] result=new String[6];
        for(int j=0;j<6;j++)result[j]=prefs(c).getString("menu_"+row+"_"+j,j<values.length?values[j]:"অ্যাপে মেনু দেখো");
        return result;
    }
    static String title(int slot){
        return slot==0?"নাস্তা ও দুপুরের মেনু":slot==1?"রাতের রান্না":"আগামীকালের রান্নার পরিকল্পনা";
    }
    static Intent detailIntent(Context c,int slot,LocalDate date,int notificationId){
        return new Intent(c,ReminderDetailActivity.class).setAction(OPEN_ACTION)
            .setData(Uri.parse("kitchen://menu/"+slot+"/"+date+"/"+notificationId))
            .putExtra(DATE_EXTRA,date.toString()).putExtra(SLOT_EXTRA,slot)
            .putExtra(NOTIFICATION_ID_EXTRA,notificationId);
    }
    private static String pair(String title,String[] m,int i){
        return title+"\nMe: "+m[i]+"\nHusband: "+m[i+1];
    }
    static void notifyMenu(Context c,int slot,LocalDate alarmDate,boolean test){
        channel(c);
        if(!notifications(c))return;
        LocalDate date=slot==2?alarmDate.plusDays(1):alarmDate;
        String[] m=meals(c,date);
        String title=title(slot);
        String detail=slot==0?pair("নাস্তা",m,0)+"\n\n"+pair("দুপুর",m,2):
            slot==1?pair("রাত",m,4):pair("নাস্তা",m,0)+"\n\n"+pair("দুপুর",m,2)+"\n\n"+pair("রাত",m,4)+"\n\nঅ্যাপে সাপ্তাহিক বাজারের তালিকা দেখো।";
        if(test)title="টেস্ট • "+title;
        int ident=test?6999:6100+slot;
        Intent open=detailIntent(c,slot,date,ident);
        PendingIntent content=TaskStackBuilder.create(c)
            .addNextIntent(new Intent(c,KitchenActivity.class).putExtra(DATE_EXTRA,date.toString()))
            .addNextIntent(open)
            .getPendingIntent(ident,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        if(!test)prefs(c).edit().putString("last_reminder_date",date.toString()).putInt("last_reminder_slot",slot).apply();
        Notification publicVersion=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_kitchen_notification)
            .setContentTitle(APP_NAME).setContentText("রান্নার মেনু দেখতে ট্যাপ করো।").build();
        Notification n=new Notification.Builder(c,CHANNEL)
            .setSmallIcon(R.drawable.ic_kitchen_notification).setColor(0xFFE77A4F)
            .setContentTitle(title).setContentText(slot==1?m[4]:"দুজনের মেনু দেখতে ট্যাপ করো")
            .setStyle(new Notification.BigTextStyle().bigText(detail))
            .setContentIntent(content)
            .addAction(new Notification.Action.Builder(R.drawable.ic_kitchen_notification,"মেনু দেখো",content).build())
            .setAutoCancel(false).setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(publicVersion).build();
        try{c.getSystemService(NotificationManager.class).notify(ident,n);}catch(SecurityException ignored){}
    }
}
