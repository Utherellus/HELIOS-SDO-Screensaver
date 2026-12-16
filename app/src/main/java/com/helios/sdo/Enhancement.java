package com.helios.sdo;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
final class Enhancement {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("enhancement",0);}
 static boolean enabled(Context c){return prefs(c).getInt("strength",0)>0;}
 static int strength(Context c){return prefs(c).getInt("strength",0);}
 static void show(Activity a){
 if(android.os.Build.VERSION.SDK_INT<26){new AlertDialog.Builder(a).setMessage("Enhancement requires Android 8 or newer.").setPositiveButton("OK",null).show();return;}
 int[] levels={0,15,30,50,75,100}; String[] names={"Off (original)","15%", "30% (recommended)","50%", "75%", "100%"}; int selected=0;
 for(int i=0;i<levels.length;i++)if(levels[i]==strength(a))selected=i;
 new AlertDialog.Builder(a).setTitle("Solar sharpening").setSingleChoiceItems(names,selected,(d,i)->{prefs(a).edit().putInt("strength",levels[i]).apply();d.dismiss();}).setNegativeButton("Cancel",null).show();
 }
}
