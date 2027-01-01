package com.sharmin.ajkiranna;

import android.content.*;
import java.time.*;
import java.time.temporal.ChronoUnit;

/** One editable plan: existing Personal data + optional generated defaults. */
final class PlanStore {
    static final String PLAN_NAME="My Personal Plan";
    static final String CLEAR_STALE="single_plan_clear_alerts_v3";
    private static final String MIGRATED="single_plan_v3";
    private static final String GENERATED="personal_generated_v3";
    private static final int[] DEFAULT_HOURS={10,18,22};
    static SharedPreferences prefs(Context c){return KitchenReminder.prefs(c);}
    static synchronized void ensureState(Context c){
        SharedPreferences p=prefs(c);if(p.getBoolean(MIGRATED,false))return;
        SharedPreferences.Editor e=p.edit();
        // Earlier Smart Plan was optional; keep Personal menus, edits, and times.
        // Old separate Smart data is never read by the planner or scheduler.
        e.putBoolean(MIGRATED,true).putBoolean(CLEAR_STALE,true)
         .remove("last_reminder_date").remove("plan_follow_smart_v2").remove("plan_view_smart_v2")
         .remove("smart_active_v1");
        for(int i=0;i<3;i++)e.remove("rem_plan_"+i).remove("rem_when_"+i);
        e.commit();
    }
    static synchronized void ensureCarryState(Context c){
        ensureState(c);SharedPreferences p=prefs(c);
        if(!p.getBoolean("carry_upgrade_v4",false)){
            SharedPreferences.Editor e=p.edit();
            // Upgrade the existing Husband dinner if a user previously saved a
            // roti-based dinner; keep the curry/side dishes and all Me edits.
            // Respect explicit rice exclusions in a previously generated profile.
            if(groups(c)==2&&label(c,1).equalsIgnoreCase("Husband")){
                boolean riceExcluded=false;
                for(String term:RulePlanner.customTerms(p.getString("personal_custom_1",""))){
                    if("চাল".contains(term)||"ভাত".contains(term))riceExcluded=true;
                }
                if(!riceExcluded){
                    for(int row=0;row<28;row++){
                        String editKey=menuKey(row,5),baseKey="personal_base_menu_"+row+"_5";
                        String edited=p.getString(editKey,null);
                        if(edited!=null)e.putString(editKey,riceDinner(edited));
                        if(generated(c)){
                            String base=p.getString(baseKey,null);
                            if(base!=null)e.putString(baseKey,riceDinner(base));
                        }
                    }
                    if(generated(c)){
                        e.putInt("personal_staple_1",1);
                        for(int w=0;w<4;w++){
                            for(String key:new String[]{groceryKey(w),"personal_base_grocery_"+w}){
                                String list=p.getString(key,null);
                                if(list!=null&&!list.contains("চাল"))e.putString(key,"চাল, "+list);
                            }
                        }
                    }
                }
            }
            e.putBoolean("carry_upgrade_v4",true).putBoolean(CLEAR_STALE,true)
             .remove("last_reminder_date").commit();
        }
    }
    private static String riceDinner(String value){
        if(value.isEmpty())return value;
        String rice=value.replace("আটার রুটি","ভাত").replace("রুটি","ভাত");
        return rice.contains("ভাত")?rice:"ভাত + "+rice;
    }
    static boolean generated(Context c){return prefs(c).getBoolean(GENERATED,false);}
    static int reminderHour(Context c,int slot){ensureState(c);return prefs(c).getInt("rem_hour_"+slot,DEFAULT_HOURS[slot]);}
    static int reminderMinute(Context c,int slot){ensureState(c);return prefs(c).getInt("rem_min_"+slot,0);}
    static boolean reminderEnabled(Context c,int slot){ensureState(c);return prefs(c).getBoolean("rem_enabled_"+slot,true);}
    static boolean saveReminderSettings(Context c,int[] hours,int[] minutes,boolean[] enabled){
        ensureState(c);if(hours.length!=3||minutes.length!=3||enabled.length!=3)return false;
        SharedPreferences.Editor e=prefs(c).edit();
        for(int i=0;i<3;i++){
            if(hours[i]<0||hours[i]>23||minutes[i]<0||minutes[i]>59)return false;
            e.putInt("rem_hour_"+i,hours[i]).putInt("rem_min_"+i,minutes[i]).putBoolean("rem_enabled_"+i,enabled[i]);
        }
        return e.commit();
    }
    static boolean shouldDeliver(Context c,int slot){return slot>=0&&slot<3&&reminderEnabled(c,slot);}
    static int rowForDate(Context c,LocalDate date){
        if(!generated(c))return MenuDates.row(date);
        LocalDate anchor;
        try{anchor=LocalDate.parse(prefs(c).getString("personal_anchor_date","2026-12-28"));}
        catch(Exception e){anchor=LocalDate.of(2026,12,28);}
        return (int)Math.floorMod(ChronoUnit.DAYS.between(anchor,date),28L);
    }
    static int groups(Context c){return generated(c)?Math.max(1,Math.min(2,prefs(c).getInt("personal_group_count",2))):2;}
    static String label(Context c,int group){return generated(c)?prefs(c).getString("personal_label_"+group,group==0?"Me":"Husband"):group==0?"Me":"Husband";}
    static boolean linkedLunch(Context c,int group){
        if(group<0||group>=groups(c))return false;
        boolean defaultLink=group==1&&(!generated(c)||label(c,group).equalsIgnoreCase("Husband"));
        return generated(c)?prefs(c).getBoolean("personal_carry_"+group,defaultLink):defaultLink;
    }
    static int previousRow(int row){return Math.floorMod(row-1,28);}
    static String menuKey(int row,int index){return "menu_"+row+"_"+index;}
    static String groceryKey(int week){return "grocery_"+week;}
    private static String[] rawMeals(Context c,int row){
        String[] result=new String[6];SharedPreferences p=prefs(c);
        String[] lines=KitchenReminder.asset(c,"menus.txt").split("\n");
        String[] defaults=row>=0&&row<lines.length?lines[row].split("\\|",-1):new String[0];
        for(int j=0;j<6;j++){
            String base=generated(c)?p.getString("personal_base_menu_"+row+"_"+j,""):j<defaults.length?defaults[j]:"রান্নার পরিকল্পনা Edit করো";
            result[j]=p.getString(menuKey(row,j),base);
        }
        return result;
    }
    static String[] meals(Context c,int row){
        String[] result=rawMeals(c,row);
        for(int group=0;group<groups(c);group++){
            if(linkedLunch(c,group))result[2+group]=rawMeals(c,previousRow(row))[4+group];
        }
        return result;
    }
    static String grocery(Context c,int week){
        SharedPreferences p=prefs(c);
        String[] lines=KitchenReminder.asset(c,"groceries.txt").split("\n");
        String base=generated(c)?p.getString("personal_base_grocery_"+week,""):week>=0&&week<lines.length?lines[week]:"চাল, ডাল, ডিম, মাছ, মুরগি, সবজি, ফল";
        return p.getString(groceryKey(week),base);
    }
    /** Called only after the user confirms replacing the current menu. */
    static boolean save(Context c,RulePlanner.Result plan){
        ensureState(c);SharedPreferences.Editor e=prefs(c).edit();
        for(int row=0;row<28;row++)for(int j=0;j<6;j++)e.remove(menuKey(row,j)).putString("personal_base_menu_"+row+"_"+j,plan.menus[row][j]);
        for(int w=0;w<4;w++)e.remove(groceryKey(w)).putString("personal_base_grocery_"+w,plan.groceries[w]);
        e.putInt("personal_group_count",plan.preferences.length).putString("personal_anchor_date",LocalDate.now().with(DayOfWeek.MONDAY).toString());
        for(int i=0;i<plan.preferences.length;i++){
            RulePlanner.Preference p=plan.preferences[i];
            e.putString("personal_label_"+i,p.label).putInt("personal_diet_"+i,p.diet).putInt("personal_style_"+i,p.style)
             .putInt("personal_staple_"+i,p.staple).putInt("personal_budget_"+i,p.budget).putInt("personal_time_"+i,p.maxMinutes)
             .putBoolean("personal_carry_"+i,p.carryDinner).putInt("personal_exclude_"+i,p.excluded).putString("personal_custom_"+i,p.custom);
        }
        e.putBoolean(GENERATED,true).putBoolean(CLEAR_STALE,true).remove("last_reminder_date");
        return e.commit();
    }
}
