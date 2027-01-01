package com.sharmin.ajkiranna;
import android.content.*;
final class KitchenReminder {
 static SharedPreferences prefs(Context c){return c.prefs;}
 static String asset(Context c,String p){return p.equals("menus.txt")?c.menus:c.groceries;}
}
