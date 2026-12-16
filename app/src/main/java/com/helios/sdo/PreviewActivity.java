package com.helios.sdo;
import android.app.Activity;
import android.os.Bundle;
import android.view.*;
@androidx.media3.common.util.UnstableApi
public class PreviewActivity extends Activity {
 private SolarGrid grid;
 @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); getWindow().getDecorView().setSystemUiVisibility(5894); grid=new SolarGrid(this); setContentView(grid);}
 @Override protected void onStart(){super.onStart();grid.start();}
 @Override protected void onStop(){grid.stop();super.onStop();}
 @Override public boolean dispatchKeyEvent(KeyEvent e){if(e.getAction()==KeyEvent.ACTION_DOWN){finish();return true;}return super.dispatchKeyEvent(e);}
 @Override public boolean dispatchTouchEvent(android.view.MotionEvent e){if(e.getAction()==0)finish();return true;}
}
