package com.sharmin.ajkiranna;

import android.content.*;
import java.util.*;
import java.time.*;
import java.time.temporal.ChronoUnit;

/** Existing Personal Plan keys never change. Smart Plan has an independent namespace. */
final class PlanStore {
    static final String SMART_ACTIVE="smart_active_v1";
    static final String SMART_READY="smart_ready_v1";
    static SharedPreferences prefs(Context c){return KitchenReminder.prefs(c);}
    static boolean hasSmart(Context c){return prefs(c).getBoolean(SMART_READY,false);}
    static boolean activeSmart(Context c){return hasSmart(c)&&prefs(c).getBoolean(SMART_ACTIVE,false);}
    static boolean setActive(Context c,boolean smart){
      if(smart&&!hasSmart(c))return false;
      return prefs(c).edit().putBoolean(SMART_ACTIVE,smart).commit();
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
      SharedPreferences.Editor e=prefs(c).edit();
      for(int row=0;row<28;row++)for(int j=0;j<6;j++)e.remove(menuKey(true,row,j)).putString("smart_base_menu_"+row+"_"+j,plan.menus[row][j]);
      for(int w=0;w<4;w++)e.remove(groceryKey(true,w)).putString("smart_base_grocery_"+w,plan.groceries[w]);
      e.putInt("smart_group_count",plan.preferences.length).putString("smart_anchor_date",LocalDate.now().with(DayOfWeek.MONDAY).toString());
      for(int i=0;i<plan.preferences.length;i++){
        RulePlanner.Preference p=plan.preferences[i];
        e.putString("smart_label_"+i,p.label).putInt("smart_diet_"+i,p.diet).putInt("smart_style_"+i,p.style)
        .putInt("smart_staple_"+i,p.staple).putInt("smart_budget_"+i,p.budget).putInt("smart_time_"+i,p.maxMinutes)
        .putInt("smart_exclude_"+i,p.excluded).putString("smart_custom_"+i,p.custom);
      }
      e.putBoolean(SMART_READY,true).putBoolean(SMART_ACTIVE,true);
      return e.commit();
    }
}
