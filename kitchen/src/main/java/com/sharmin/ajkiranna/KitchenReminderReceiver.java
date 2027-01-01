package com.sharmin.ajkiranna;
import android.content.*;
import java.time.*;

public class KitchenReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        if(KitchenReminder.ACTION.equals(intent.getAction())){
            int s=intent.getIntExtra("slot",-1);
            long target=intent.getLongExtra("when",0);
            if(!intent.hasExtra(KitchenReminder.PLAN_EXTRA))return; // old v1.4 alarms cannot deliver
            boolean smart=intent.getBooleanExtra(KitchenReminder.PLAN_EXTRA,false);
            if(target<=0||!PlanStore.shouldDeliver(context,smart,s))return;
            if(KitchenReminder.prefs(context).getLong("rem_when_"+s,-1)!=target||
               KitchenReminder.prefs(context).getBoolean("rem_plan_"+s,!smart)!=smart)return;
            KitchenReminder.schedule(context,s);
            // Do not deliver obsolete reminders after a long shutdown or clock jump.
            long delta=System.currentTimeMillis()-target;
            if(delta>=-60000 && delta<=6L*60*60*1000){
                LocalDate d=Instant.ofEpochMilli(target).atZone(ZoneId.systemDefault()).toLocalDate();
                KitchenReminder.notifyMenu(context,s,d,false,smart);
            }
        }else{
            KitchenReminder.scheduleAll(context);
        }
    }
}
