package com.sharmin.mylifereminder;
import android.content.*;import android.os.*;
public class AlarmReceiver extends BroadcastReceiver{
 public void onReceive(Context c,Intent i){long id=i.getLongExtra("id",-1);Db db=new Db(c);Reminder r=db.get(id);if(r==null)return;boolean snooze=i.getBooleanExtra("snooze",false);if(!snooze&&!r.active)return;if(!snooze){if(!"once".equals(r.repeat)){r.nextAt=Scheduler.next(r.nextAt,r.repeat,System.currentTimeMillis());db.save(r);Scheduler.schedule(c,r);}else{r.active=false;db.save(r);}}
 Intent s=new Intent(c,AlarmService.class);s.setAction("START");s.putExtra("id",id);try{if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s);else c.startService(s);}catch(Exception e){AlarmService.alert(c,r);}
 }
}
