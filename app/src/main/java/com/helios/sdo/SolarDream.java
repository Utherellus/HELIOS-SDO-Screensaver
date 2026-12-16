package com.helios.sdo;
import android.service.dreams.DreamService;
@androidx.media3.common.util.UnstableApi
public class SolarDream extends DreamService {
 private SolarGrid grid;
 @Override public void onAttachedToWindow(){super.onAttachedToWindow();setInteractive(false);setFullscreen(true);setScreenBright(true);grid=new SolarGrid(this);setContentView(grid);}
 @Override public void onDreamingStarted(){super.onDreamingStarted();if(grid!=null)grid.start();}
 @Override public void onDreamingStopped(){if(grid!=null)grid.stop();super.onDreamingStopped();}
 @Override public void onDetachedFromWindow(){if(grid!=null)grid.stop();grid=null;super.onDetachedFromWindow();}
}
