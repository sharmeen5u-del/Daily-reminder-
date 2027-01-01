package com.sharmin.ajkiranna;

import android.content.*;
import java.util.*;
import java.time.*;
import java.time.temporal.ChronoUnit;

/** Existing Personal Plan keys never change. Smart Plan has an independent namespace. */
final class PlanStore {
    static final String SMART_READY="smart_ready_v1";
    private static final String VIEW_SMART="plan_view_smart_v2";
    private static final String FOLLOW_SMART="plan_follow_smart_v2";
    private static final String MIGRATED="plan_reminders_split_v2";
    static final String CLEAR_STALE="plan_clear_stale_alerts_v2";
    private static final int[] DEFAULT_HOURS={10,18,22};
    static SharedPreferences prefs(Context c){return KitchenReminder.prefs(c);}
    static boolean hasSmart(Context c){return prefs(c).getBoolean(SMART_READY,false);}
    /**
     * One-time upgrade from v1.4's shared reminder controls. With an existing test
     * Smart Plan, keep its shared time/toggle snapshot, restore the three Personal
     * defaults, and follow Personal. Original times and menu edits are untouched.
     */
    static synchronized void ensureState(Context c){
      SharedPreferences p=prefs(c);if(p.getBoolean(MIGRATED,false))return;
      SharedPreferences.Editor e=p.edit();
      boolean hadSmart=hasSmart(c);
      for(int i=0;i<3;i++){
        int h=p.getInt("rem_hour_"+i,DEFAULT_HOURS[i]),m=p.getInt("rem_min_"+i,0);
        boolean on=p.getBoolean("rem_enabled_"+i,true);
        e.putInt("smart_rem_hour_"+i,h).putInt("smart_rem_min_"+i,m).putBoolean("smart_rem_enabled_"+i,hadSmart?on:true);
        if(hadSmart)e.putBoolean("rem_enabled_"+i,true);
      }
      e.putBoolean(VIEW_SMART,false).putBoolean(FOLLOW_SMART,false)
        .putBoolean(CLEAR_STALE,true).remove("last_reminder_date").putBoolean(MIGRATED,true).commit();
    }
    static boolean activeSmart(Context c){ensureState(c);return hasSmart(c)&&prefs(c).getBoolean(FOLLOW_SMART,false);}
    static boolean viewSmart(Context c){ensureState(c);return hasSmart(c)&&prefs(c).getBoolean(VIEW_SMART,false);}
    static String planName(boolean smart){return smart?"Smart Plan":"My Personal Plan";}
    static boolean setView(Context c,boolean smart){
      ensureState(c);if(smart&&!hasSmart(c))return false;
      return prefs(c).edit().putBoolean(VIEW_SMART,smart).commit();
    }
    static boolean setActive(Context c,boolean smart){
      ensureState(c);if(smart&&!hasSmart(c))return false;
      SharedPreferences.Editor e=prefs(c).edit().putBoolean(FOLLOW_SMART,smart).putBoolean(VIEW_SMART,smart);
      if(smart!=activeSmart(c))e.putBoolean(CLEAR_STALE,true).remove("last_reminder_date");
      return e.commit();
    }
    static String reminderKey(boolean smart,String field,int slot){return(smart?"smart_rem_":"rem_")+field+"_"+slot;}
    static int reminderHour(Context c,boolean smart,int slot){ensureState(c);return prefs(c).getInt(reminderKey(smart,"hour",slot),DEFAULT_HOURS[slot]);}
    static int reminderMinute(Context c,boolean smart,int slot){ensureState(c);return prefs(c).getInt(reminderKey(smart,"min",slot),0);}
    static boolean reminderEnabled(Context c,boolean smart,int slot){ensureState(c);return prefs(c).getBoolean(reminderKey(smart,"enabled",slot),true);}
    static boolean saveReminderSettings(Context c,boolean smart,int[] hours,int[] minutes,boolean[] enabled){
      ensureState(c);if(hours.length!=3||minutes.length!=3||enabled.length!=3)return false;
      SharedPreferences.Editor e=prefs(c).edit();
      for(int i=0;i<3;i++){
        if(hours[i]<0||hours[i]>23||minutes[i]<0||minutes[i]>59)return false;
        e.putInt(reminderKey(smart,"hour",i),hours[i]).putInt(reminderKey(smart,"min",i),minutes[i])
          .putBoolean(reminderKey(smart,"enabled",i),enabled[i]);
      }
      return e.commit();
    }
    static boolean shouldDeliver(Context c,boolean smart,int slot){
      return slot>=0&&slot<3&&activeSmart(c)==smart&&reminderEnabled(c,smart,slot);
    }
    static int rowForDate(Context c,LocalDate date,boolean smart){
      if(!smart)return MenuDates.row(date);
      LocalDate anchor;
      try{anchor=LocalDate.parse(prefs(c).getString("smart_anchor_date","2026-12-28"));}
      catch(Exception e){anchor=LocalDate.of(2026,12,28);}
      return (int)Math.floorMod(ChronoUnit.DAYS.between(anchor,date),28L);
    }
    static int groups(Context c,boolean smart){return smart?Math.max(1,Math.min(2,prefs(c).getInt("smart_group_count",1))):2;}
    static String label(Context c,boolean smart,int group){
      if(!smart)return group==0?"Me":"Husband";
      return prefs(c).getString("smart_label_"+group,group==0?"Me":"Family");
    }
    static String menuKey(boolean smart,int row,int index){return(smart?"smart_menu_":"menu_")+row+"_"+index;}
    static String groceryKey(boolean smart,int week){return(smart?"smart_grocery_":"grocery_")+week;}
    static String[] meals(Context c,int row,boolean smart){
      String[] result=new String[6];SharedPreferences p=prefs(c);
      if(smart){
        for(int j=0;j<6;j++)result[j]=p.getString(menuKey(true,row,j),p.getString("smart_base_menu_"+row+"_"+j,""));
      }else{
        String[] lines=KitchenReminder.asset(c,"menus.txt").split("\n");
        String[] defaults=row<lines.length?lines[row].split("\\|",-1):new String[0];
        for(int j=0;j<6;j++)result[j]=p.getString(menuKey(false,row,j),j<defaults.length?defaults[j]:"রান্নার পরিকল্পনা Edit করো");
      }return result;
    }
    static String grocery(Context c,int week,boolean smart){
      SharedPreferences p=prefs(c);
      if(smart)return p.getString(groceryKey(true,week),p.getString("smart_base_grocery_"+week,""));
      String[] lines=KitchenReminder.asset(c,"groceries.txt").split("\n");
      return p.getString(groceryKey(false,week),week<lines.length?lines[week]:"চাল, ডাল, ডিম, মাছ, মুরগি, সবজি, ফল");
    }
    /** Atomic replacement of the Smart Plan only; personal preferences, edits and reminder times untouched. */
    static boolean save(Context c,RulePlanner.Result plan){
      ensureState(c);SharedPreferences.Editor e=prefs(c).edit();
      for(int row=0;row<28;row++)for(int j=0;j<6;j++)e.remove(menuKey(true,row,j)).putString("smart_base_menu_"+row+"_"+j,plan.menus[row][j]);
      for(int w=0;w<4;w++)e.remove(groceryKey(true,w)).putString("smart_base_grocery_"+w,plan.groceries[w]);
      e.putInt("smart_group_count",plan.preferences.length).putString("smart_anchor_date",LocalDate.now().with(DayOfWeek.MONDAY).toString());
      for(int i=0;i<plan.preferences.length;i++){
        RulePlanner.Preference p=plan.preferences[i];
        e.putString("smart_label_"+i,p.label).putInt("smart_diet_"+i,p.diet).putInt("smart_style_"+i,p.style)
        .putInt("smart_staple_"+i,p.staple).putInt("smart_budget_"+i,p.budget).putInt("smart_time_"+i,p.maxMinutes)
        .putInt("smart_exclude_"+i,p.excluded).putString("smart_custom_"+i,p.custom);
      }
      e.putBoolean(SMART_READY,true).putBoolean(VIEW_SMART,true);
      return e.commit();
    }
}
