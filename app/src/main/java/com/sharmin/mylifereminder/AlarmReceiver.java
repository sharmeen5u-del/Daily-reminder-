package com.sharmin.mylifereminder;
import android.content.*;
public class AlarmReceiver extends BroadcastReceiver{
 @Override public void onReceive(Context c,Intent i){
  long id=i.getLongExtra("id",-1L);if(id<0)return;
  Db db=new Db(c);Reminder r=db.get(id);if(r==null)return;
  boolean snooze=i.getBooleanExtra("snooze",false);
  if(!snooze&&!r.active)return;
  if(!snooze){
   if(!"once".equals(r.repeat)){
    r.nextAt=Scheduler.next(r.nextAt,r.repeat,System.currentTimeMillis());
    db.save(r);Scheduler.schedule(c,r);
   }else{
    r.active=false;db.save(r);
   }
  }
  AlarmService.alert(c,r);
 }
}