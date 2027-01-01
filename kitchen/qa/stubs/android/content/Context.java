package android.content;
public class Context {
 public final SharedPreferences prefs;public final String menus,groceries;
 public Context(SharedPreferences p,String m,String g){prefs=p;menus=m;groceries=g;}
}
