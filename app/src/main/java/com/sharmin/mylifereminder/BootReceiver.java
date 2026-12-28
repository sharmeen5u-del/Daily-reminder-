package com.sharmin.mylifereminder;
import android.content.*;
public class BootReceiver extends BroadcastReceiver{
 public void onReceive(Context c,Intent i){Scheduler.restore(c);}
}
