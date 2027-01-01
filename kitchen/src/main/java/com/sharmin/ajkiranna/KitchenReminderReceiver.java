package com.sharmin.ajkiranna;
import android.content.*;
import java.time.*;

public class KitchenReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        if(KitchenReminder.ACTION.equals(intent.getAction())){
            int s=intent.getIntExtra("slot",-1);
            long target=intent.getLongExtra("when",0);
            // Reject stale broadcasts from the previous two-plan versions.
            if(!intent.getBooleanExtra(KitchenReminder.ALARM_VERSION,false))return;
            if(target<=0||!PlanStore.shouldDeliver(context,s))return;
            if(KitchenReminder.prefs(context).getLong("rem_when_"+s,-1)!=target)return;
            KitchenReminder.schedule(context,s);
            // Do not deliver obsolete reminders after a long shutdown or clock jump.
            long delta=System.currentTimeMillis()-target;
            if(delta>=-60000 && delta<=6L*60*60*1000){
                LocalDate d=Instant.ofEpochMilli(target).atZone(ZoneId.systemDefault()).toLocalDate();
                KitchenReminder.notifyMenu(context,s,d,false);
            }
        }else{
            KitchenReminder.scheduleAll(context);
        }
    }
}
