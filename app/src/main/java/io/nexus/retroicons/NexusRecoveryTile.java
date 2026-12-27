package io.nexus.retroicons;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
/** Explicit opt-in Quick Settings shortcut. The tile always restores the launcher entry first. */
public class NexusRecoveryTile extends TileService {
 @Override public void onTileAdded(){super.onTileAdded();AdaptiveBrandEngine.state(this).edit().putBoolean("tile_added",true).putBoolean("tile_tested",false).apply();}
 @Override public void onTileRemoved(){super.onTileRemoved();AdaptiveBrandEngine.state(this).edit().putBoolean("tile_added",false).putBoolean("tile_tested",false).apply();if(AdaptiveBrandEngine.hidden(this))AdaptiveBrandEngine.switchTo(this,AdaptiveBrandEngine.target(this,AppearancePrefs.load(this)),false);}
 @Override public void onStartListening(){super.onStartListening();Tile t=getQsTile();if(t!=null){t.setState(Tile.STATE_ACTIVE);t.updateTile();}}
 @Override public void onClick(){super.onClick();AdaptiveBrandEngine.state(this).edit().putBoolean("tile_added",true).putBoolean("tile_tested",true).apply();AdaptiveBrandEngine.switchTo(this,AdaptiveBrandEngine.target(this,AppearancePrefs.load(this)),false);
  Intent intent=new Intent(this,MainActivity.class).setAction("io.nexus.retroicons.OPEN_RECOVERY").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(PendingIntent.getActivity(this,99,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));else startActivityAndCollapse(intent);
 }
}
