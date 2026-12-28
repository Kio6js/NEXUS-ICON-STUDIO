package io.nexus.retroicons;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.Intent;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Space;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.util.LruCache;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;

public class MainActivity extends Activity {
    private static final int SAVE_ICON=41, SAVE_BACKUP=42, IMPORT_FONT=43, IMPORT_PROFILE=44, EXPORT_PROFILE=45;
    private static final String VERSION="2.0.2 Borealis";
    private AppearancePrefs prefs;private FontEngine fontEngine;private UiStrings txt;private String locale="en";
    private String tr(String s){return txt==null?s:txt.get(s);}
    private String formatNumber(int n){return java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag(locale)).format(n);}
    private void toast(String text){Toast.makeText(this,tr(text),Toast.LENGTH_SHORT).show();}
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(AppearancePrefs.configured(base));}
    private final ExecutorService catalogWorker=Executors.newSingleThreadExecutor();
    private final Handler startupHandler=new Handler(Looper.getMainLooper());
    private boolean ready=false;
    private boolean legacyRoute=false;private String legacyRoot="";
    private String pendingLegacyIcon="";
    private StudioSplash opening;
    private Bundle restoring;
    private String backupProfileId;
    private boolean backupPng;
    private final HashMap<String,int[]> backupCounts=new HashMap<>();
    private TextView backupProfileButton,backupCount,backupWebpButton,backupPngButton,backupStatus,backupAction,backupCancel;
    private ProgressBar backupProgress;
    private final Handler searchHandler=new Handler(Looper.getMainLooper());
    private final Runnable searchRefresh=()->refilter();
    private final ThreadPoolExecutor imageWorker=(ThreadPoolExecutor)Executors.newFixedThreadPool(2);
    private final Handler backupHandler=new Handler(Looper.getMainLooper());
    private final Runnable backupTick=new Runnable(){public void run(){
        if("backup".equals(page)&&backupStatus!=null){
            BackupExporter.Job before=BackupExporter.current();boolean running=before!=null&&(before.phase==BackupExporter.Phase.PREPARING||before.phase==BackupExporter.Phase.SAVING);
            updateBackupView();BackupExporter.Job after=BackupExporter.current();
            if(running||(after!=null&&(after.phase==BackupExporter.Phase.PREPARING||after.phase==BackupExporter.Phase.SAVING)))backupHandler.postDelayed(this,350);
        }
    }};
    private final ArrayList<Icon> all=new ArrayList<>(), visible=new ArrayList<>();
    private final HashMap<String,Icon> byName=new HashMap<>();
    private final HashMap<String,String> exactComponents=new HashMap<>();
    private JSONObject packages;
    private LinearLayout root;
    private TextView count;
    private GridView grid;
    private EditText search;
    private IconAdapter adapter;
    private Icon pending;
    private String category="All", query="";
    private boolean dark, picker, steel;
    private SteelSkin skin;
    private MaterialSkin material;
    private boolean materialClassicChoice;
    private String page="home";
    private int galleryPosition=0, scanToken=0;
    private boolean onlyUnmapped=false;
    private final ExecutorService scanner=Executors.newSingleThreadExecutor();
    private Dialog activeDialog;
    private int bg,surface,fg,muted,accent,onAccent,soft;
    private static final LruCache<Long,Bitmap> thumbnails=new LruCache<Long,Bitmap>(6*1024*1024){
        @Override protected int sizeOf(Long key,Bitmap value){return value.getAllocationByteCount();}
    };
    private static final LruCache<String,Bitmap> fallbackPreviews=new LruCache<String,Bitmap>(2*1024*1024){@Override protected int sizeOf(String k,Bitmap b){return b.getAllocationByteCount();}};
    private static class FallbackRequest{final String key;Future<?> work;FallbackRequest(String k){key=k;}}
    private void bindFallback(ImageView image,AppEntry a){
        Object old=image.getTag();String key=a.component;
        if(old instanceof FallbackRequest&&key.equals(((FallbackRequest)old).key))return;
        cancelThumbnail(image);FallbackRequest req=new FallbackRequest(key);image.setTag(req);
        Bitmap cached=fallbackPreviews.get(key);if(cached!=null){image.setImageBitmap(cached);return;}
        image.setImageResource(android.R.drawable.sym_def_app_icon);if(imageWorker.isShutdown())return;
        req.work=imageWorker.submit(()->{try{Bitmap base=IconWorkshop.fromDrawable(a.info.loadIcon(getPackageManager()));Bitmap generated=IconWorkshop.render(base,72,66,0xff4b78b1);base.recycle();fallbackPreviews.put(key,generated);runOnUiThread(()->{if(!isDestroyed()&&image.getTag()==req)image.setImageBitmap(generated);});}catch(Exception ignored){}});
    }
    private static class ThumbnailRequest {
        final int res; Future<?> work;
        ThumbnailRequest(int res){this.res=res;}
    }
    private void cancelThumbnail(ImageView view){
        Object old=view.getTag();
        if(old instanceof ThumbnailRequest){Future<?> work=((ThumbnailRequest)old).work;if(work!=null&&!work.isDone()){work.cancel(false);imageWorker.purge();}}
        if(old instanceof FallbackRequest){Future<?> work=((FallbackRequest)old).work;if(work!=null&&!work.isDone()){work.cancel(false);imageWorker.purge();}}
        view.setTag(null);
    }
    private void bindThumbnail(ImageView view,int res){
        Object old=view.getTag();
        if(old instanceof ThumbnailRequest && ((ThumbnailRequest)old).res==res)return;
        cancelThumbnail(view);
        ThumbnailRequest request=new ThumbnailRequest(res);view.setTag(request);
        final int sample=ninja()?2:dp(galleryIconSize())<=128?2:1;final long cacheKey=((long)res<<2)|sample;
        Bitmap cached=thumbnails.get(cacheKey);if(cached!=null){view.setImageBitmap(cached);return;}
        view.setImageDrawable(null);
        if(imageWorker.isShutdown())return;
        request.work=imageWorker.submit(()->{
            Bitmap bitmap=thumbnails.get(cacheKey);
            if(bitmap==null){
                BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;options.inSampleSize=sample;
                bitmap=BitmapFactory.decodeResource(getResources(),res,options);
                if(bitmap!=null)thumbnails.put(cacheKey,bitmap);
            }
            final Bitmap loaded=bitmap;
            runOnUiThread(()->{if(!isDestroyed()&&view.getTag()==request&&loaded!=null){view.setImageBitmap(loaded);if(prismDock!=null)prismDock.schedule();}});
        });
    }
    @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level>=TRIM_MEMORY_RUNNING_LOW){thumbnails.evictAll();fallbackPreviews.evictAll();}if(level>=TRIM_MEMORY_COMPLETE)catalogCache=null;}
    private static class Icon {
        final String id,label,cat,path,stem,searchKey; final int res;
        Icon(JSONObject o, Context c,String era) throws JSONException {
            id=o.getString("name"); label=o.getString("label");cat=o.getString("category");path=o.getString("source");stem=o.optString("stem",label);
            searchKey=(label+" "+cat+" "+path+" "+o.optString("packages","")).toLowerCase(Locale.ROOT);
            res=c.getResources().getIdentifier(era+id,"drawable",c.getPackageName());
        }
    }
    @Override public void onCreate(Bundle saved) {
        startupStart=SystemClock.elapsedRealtime();ThemeScheduler.apply(this);prefs=AppearancePrefs.load(this);steel=prefs.isSteel();locale=AppearancePrefs.language(this);txt=new UiStrings(this,locale);fontEngine=new FontEngine(this);Motion.configure(lowEffects()?"off":prefs.resolvedMotion(),!ninja()&&prefs.haptic);Motion.setPlayful(prefs.playful&&!steel);thumbnails.resize((ninja()?2:6)*1024*1024);fallbackPreviews.resize((ninja()?1:2)*1024*1024);
        setTheme(steel?R.style.SteelAppTheme:R.style.AppTheme);
        super.onCreate(saved);restoring=saved;
        legacyRoute=getIntent().getBooleanExtra("renaissance_legacy",false);
        if(saved==null&&!legacyRoute&&Intent.ACTION_MAIN.equals(getIntent().getAction())&&getIntent().hasCategory(Intent.CATEGORY_LAUNCHER)){
            try{Class<?> host=Class.forName("io.nexus.retroicons.RenaissanceActivity");startActivity(new Intent(this,host));finish();return;}catch(ClassNotFoundException ignored){}
        }
        legacyRoot=getIntent().getStringExtra("legacy_page");if(legacyRoot==null)legacyRoot="";
        pendingLegacyIcon=getIntent().getStringExtra("legacy_icon");if(pendingLegacyIcon==null)pendingLegacyIcon="";
        dark=(getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        if(steel){
            skin=new SteelSkin(this,dark,prefs.accentColor());bg=skin.background();surface=skin.surface();fg=skin.fg();muted=skin.muted();accent=prefs.accentColor()!=0?MaterialSkin.mix(prefs.accentColor(),dark?Color.WHITE:Color.BLACK,dark?.35f:.22f):dark?0xff9fc9eb:0xff315e7f;onAccent=Color.WHITE;soft=surface;
        }else{
            material=new MaterialSkin(this,dark,prefs.accentColor(),prefs.theme,prefs.pureBlack,prefs.signalRed);bg=material.background;surface=material.surface;fg=material.foreground;muted=material.secondary;accent=material.primary;onAccent=material.onPrimary;soft=material.container;
        }
        applySystemBars();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        picker="com.teslacoilsw.launcher.PICK_ICON".equals(getIntent().getAction());
        boolean showOpening=saved==null&&!picker&&!legacyRoute&&!ninja()&&!"off".equals(prefs.splash);
        if(showOpening){
            opening=new StudioSplash(this,"minimal".equals(prefs.splash),prefs,txt);
            getWindow().setStatusBarColor(opening.backgroundColor);
            getWindow().setNavigationBarColor(opening.backgroundColor);
            getWindow().getDecorView().setSystemUiVisibility(0);
            setContentView(opening);fontEngine.apply(opening,prefs.font,locale);opening.startMotion();
        }
        // Restoring an existing activity or serving an icon picker must be ready before
        // Android delivers deferred document-picker results.
        if(!showOpening){
            try{loadCatalog();finishStartup(saved,false);}catch(Exception e){
                showMessage("Unable to open Nexus Retro",txt.diagnostic("Could not load the icon catalog: "+e.getMessage()),"Close",null,null);
                if(activeDialog!=null)activeDialog.setOnDismissListener(d->finish());
            }
            catalogWorker.shutdown();return;
        }
        final long started=SystemClock.uptimeMillis();
        final boolean animate=showOpening&&Motion.enabled(this);
        catalogWorker.execute(()->{
            Exception failure=null;
            try{loadCatalog();}catch(Exception e){failure=e;}
            final Exception error=failure;
            long wait=animate?Math.max(0,("minimal".equals(prefs.splash)?320:720)-(SystemClock.uptimeMillis()-started)):0;
            startupHandler.postDelayed(()->{
                if(isDestroyed()||isFinishing())return;
                if(error!=null){
                    applySystemBars();
                    showMessage("Unable to open Nexus Retro",txt.diagnostic("Could not load the icon catalog: "+error.getMessage()),"Close",null,null);
                    if(activeDialog!=null)activeDialog.setOnDismissListener(d->finish());return;
                }
                finishStartup(saved,showOpening);
                catalogWorker.shutdown();
            },wait);
        });
    }
    private void applySystemBars(){
        getWindow().setStatusBarColor(steel?skin.barColor():bg);
        getWindow().setNavigationBarColor(steel?skin.navigationColor():(!dark&&Build.VERSION.SDK_INT<26?0xff23303c:bg));
        int flags=(dark||steel)?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
        getWindow().getDecorView().setSystemUiVisibility(flags);
        if(Build.VERSION.SDK_INT>=29){getWindow().setNavigationBarContrastEnforced(false);getWindow().setStatusBarContrastEnforced(false);}
    }
    private static final Object CATALOG_LOCK=new Object();
    private static volatile CatalogSnapshot catalogCache;
    private static final class CatalogSnapshot {
        final ArrayList<Icon> all=new ArrayList<>();final HashMap<String,Icon> byName=new HashMap<>();final HashMap<String,String> components=new HashMap<>();final JSONObject packages;
        final String era; CatalogSnapshot(JSONObject packages,String era){this.era=era;this.packages=packages;}
    }
    private void loadCatalog() throws Exception{
        String era=StudioPrefs.era(this); CatalogSnapshot data=catalogCache;
        if(data==null||!era.equals(data.era))synchronized(CATALOG_LOCK){
            data=catalogCache;
            if(data==null||!era.equals(data.era)){
                JSONArray a=new JSONArray(asset(era.equals("erahyper_")?"hyper_catalog.json":"catalog.json"));CatalogSnapshot created=new CatalogSnapshot(new JSONObject(asset(era.equals("erahyper_")?"hyper_packages.json":"packages.json")),era);
                for(int i=0;i<a.length();i++){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                    Icon item=new Icon(a.getJSONObject(i),this,era);if(item.res!=0){created.all.add(item);created.byName.put(item.id,item);}
                }
                android.content.res.XmlResourceParser parser=getResources().getXml(era.equals("erahyper_")?R.xml.hyper_filter:R.xml.appfilter);
                try{for(int t=parser.getEventType();t!=XmlPullParser.END_DOCUMENT;t=parser.next()){
                    if(t==XmlPullParser.START_TAG&&"item".equals(parser.getName())){
                        String c=parser.getAttributeValue(null,"component"),id=parser.getAttributeValue(null,"drawable");
                        if(created.byName.containsKey(id)&&c!=null&&c.startsWith("ComponentInfo{")&&c.endsWith("}"))created.components.put(c.substring(14,c.length()-1),id);
                    }
                }}finally{parser.close();}
                for(java.util.Iterator<String> it=created.packages.keys();it.hasNext();){
                    String key=it.next();
                    if(!created.byName.containsKey(created.packages.optString(key)))it.remove();
                }
                // Only publish fully constructed data; never retain an Activity or drawable.
                data=created;catalogCache=created;
            }
        }
        all.addAll(data.all);byName.putAll(data.byName);exactComponents.putAll(data.components);packages=data.packages;
    }
    private void finishStartup(Bundle saved,boolean animateOpening){
        if(saved!=null){
            category=saved.getString("category","All");query=saved.getString("query","");
            pending=byName.get(saved.getString("pending",""));galleryPosition=saved.getInt("galleryPosition",0);
            page=saved.getString("page","home");mappingComponent=saved.getString("mappingComponent","");mappingLabel=saved.getString("mappingLabel","");onlyUnmapped=saved.getBoolean("onlyUnmapped",false);
            materialClassicChoice=saved.getBoolean("materialClassicChoice",steel);
        }else{materialClassicChoice=steel;if(legacyRoute&&!legacyRoot.isEmpty())page=legacyRoot;}
        if("apply".equals(page))page="home";
        if(!CategoryGroups.known(category))category="All";
        indexCategories();indexVariants();loadWorkshopSettings();
        if(saved!=null&&saved.containsKey("appearanceDraft"))try{draft=AppearancePrefs.parse(new JSONObject(saved.getString("appearanceDraft")));if(saved.containsKey("studioDraft"))studioDraft=new JSONObject(saved.getString("studioDraft"));}catch(Exception ignored){}
        BackupProfiles.Profile detected=BackupProfiles.detect(Build.MANUFACTURER,Build.BRAND,Build.MODEL);
        backupProfileId=getSharedPreferences("nexus_backuping",MODE_PRIVATE).getString("profile",detected.id);
        backupPng=getSharedPreferences("nexus_backuping",MODE_PRIVATE).getBoolean("png",false);
        if(saved!=null){
            backupProfileId=saved.getString("backupProfileId",backupProfileId);backupPng=saved.getBoolean("backupPng",backupPng);
            if(saved.containsKey("backupTempName"))BackupExporter.restorePrepared(this,saved.getString("backupTempName"),saved.getString("backupTempProfile"),saved.getBoolean("backupTempPng"),saved.getInt("backupTempCount"),saved.getLong("backupTempBytes"),saved.getBoolean("backupTempPicking"));
        }
        if(picker||!("home".equals(page)||"gallery".equals(page)||"settings".equals(page)||"installed".equals(page)||"backup".equals(page)||"about".equals(page)||"appearance".equals(page)||extra(page)))page="gallery";
        if(opening!=null){opening.stopMotion();opening=null;}
        applySystemBars();ready=true;restoring=null;if(!picker){if("io.nexus.retroicons.OPEN_RECOVERY".equals(getIntent().getAction()))page="privacy";}buildUi();
        final View startupView=root;startupView.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){public boolean onPreDraw(){if(startupView.getViewTreeObserver().isAlive())startupView.getViewTreeObserver().removeOnPreDrawListener(this);if(startupMs==0)startupMs=SystemClock.elapsedRealtime()-startupStart;return true;}});
        if(animateOpening)Motion.enter(root,dp(9));
        if(saved==null&&legacyRoute){if("apply".equals(legacyRoot))startupHandler.post(()->{if(!isDestroyed())applyGuide();});else if(!pendingLegacyIcon.isEmpty()){Icon icon=byName.get(pendingLegacyIcon);if(icon!=null)startupHandler.post(()->{if(!isDestroyed())showIcon(icon);});}}

    }
    @Override protected void onSaveInstanceState(Bundle out){
        rememberGallery();
        super.onSaveInstanceState(out);if(!ready&&restoring!=null){out.putAll(restoring);return;}out.putString("category",category);out.putString("query",query);out.putString("mappingComponent",mappingComponent);out.putString("mappingLabel",mappingLabel);
        out.putInt("galleryPosition",galleryPosition);out.putString("page",page);out.putBoolean("onlyUnmapped",onlyUnmapped);out.putBoolean("materialClassicChoice",materialClassicChoice);out.putString("backupProfileId",backupProfileId);out.putBoolean("backupPng",backupPng);
        if(pending!=null)out.putString("pending",pending.id);
        if(draft!=null&&"appearance".equals(page))try{out.putString("appearanceDraft",draft.json().toString());if(studioDraft!=null)out.putString("studioDraft",studioDraft.toString());}catch(Exception ignored){}
        BackupExporter.Job j=BackupExporter.current();File prepared=j==null?null:j.temp;if(j!=null&&(j.phase==BackupExporter.Phase.READY||j.phase==BackupExporter.Phase.PICKING)&&prepared!=null){
            out.putString("backupTempName",prepared.getName());out.putString("backupTempProfile",j.profile.id);out.putBoolean("backupTempPng",j.png);out.putInt("backupTempCount",j.included);out.putLong("backupTempBytes",j.fileBytes);out.putBoolean("backupTempPicking",j.phase==BackupExporter.Phase.PICKING);
        }
    }
    @Override protected void onResume(){super.onResume();if(ready&&ThemeScheduler.apply(this)){recreate();return;}if(ready&&"schedule".equals(prefs.mode)&&dark!=StudioPrefs.scheduledDark()){recreate();return;}if(ready&&"privacy".equals(page))buildUi();if(ready&&"performance".equals(page))startLab();if("backup".equals(page)&&backupStatus!=null){backupHandler.removeCallbacks(backupTick);backupHandler.post(backupTick);}}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(ready&&"io.nexus.retroicons.OPEN_RECOVERY".equals(intent.getAction())){if(!"privacy".equals(page))navigate("privacy");else buildUi();}}
    @Override protected void onPause(){backupHandler.removeCallbacks(backupTick);stopLab();super.onPause();}
    @Override protected void onDestroy(){startupHandler.removeCallbacksAndMessages(null);catalogWorker.shutdownNow();migrationWorker.shutdownNow();stopLab();if(opening!=null)opening.stopMotion();searchHandler.removeCallbacks(searchRefresh);imageWorker.shutdownNow();backupHandler.removeCallbacks(backupTick);scanToken++;scanner.shutdownNow();if(activeDialog!=null&&activeDialog.isShowing())activeDialog.dismiss();super.onDestroy();}
    private void trackDialog(Dialog dialog){if(prefs!=null)PrismStyle.read(this,StudioPrefs.dock(this,prefs)).applyWindow(dialog.getWindow());activeDialog=dialog;dialog.setOnDismissListener(d->{if(activeDialog==dialog)activeDialog=null;});}
    @Override public void onBackPressed(){if(!ready){finish();return;}if(legacyRoute&&(page.equals(legacyRoot)||"home".equals(page))){finish();return;}if(!picker&&!"home".equals(page)){if("gallery".equals(page)&&!mappingComponent.isEmpty()){mappingComponent="";mappingLabel="";navigate("installed");return;}navigate(nestedPage()?"settings":"home");return;}super.onBackPressed();}
    private void rememberGallery(){if(grid!=null&&"gallery".equals(page))galleryPosition=grid.getFirstVisiblePosition();}
    private void switchTheme(boolean classic){
        ThemeProfile target=classic?ThemeProfile.STEEL:ThemeProfile.MATERIAL;
        if(target==prefs.theme)return;
        hideKeyboard();rememberGallery();prefs.chooseTheme(target);prefs.save(this);
        materialClassicChoice=classic;page="settings";recreate();
    }
    private String asset(String name) throws IOException {
        try(InputStream in=getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toString("UTF-8");
        }
    }
    private boolean playful(){return prefs!=null&&prefs.playful&&!steel;}
    private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color, int rad){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(rad));return d;}
    private TextView label(String value,int size,int color){TextView t=new TextView(this);t.setText(tr(value));t.setTextSize(size);t.setTextColor(color);return t;}
    private TextView button(String text, boolean primary, View.OnClickListener cb){
        TextView t=new TextView(this){
            @Override public CharSequence getAccessibilityClassName(){return android.widget.Button.class.getName();}
        };
        t.setText(tr(text));t.setTextSize(14);t.setTextColor(primary?onAccent:steel?fg:material.onContainer);t.setTypeface(steel?Typeface.DEFAULT_BOLD:Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(11),dp(12),dp(11));
        t.setBackground(steel?skin.button(primary):primary?material.filled(true):material.tonal());
        if(playful()){int[] pop=NexusPlayful.colors(text,dark);t.setBackground(material.clickable(primary?accent:pop[0],26,0,primary?onAccent:pop[1]));t.setTextColor(primary?onAccent:pop[1]);}
        if(steel){t.setTextColor(primary?Color.WHITE:fg);if(primary)t.setShadowLayer(dp(1),0,dp(1),0x80000000);}
        t.setOnClickListener(cb);t.setFocusable(true);t.setMinimumHeight(dp(steel?46:48));Motion.press(t);return t;
    }
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void buildUi(){
        stopLab();labReadout=null;backupHandler.removeCallbacks(backupTick);searchHandler.removeCallbacks(searchRefresh);backupStatus=null;prismDock=null;workshopPreview=null;
        grid=null;adapter=null;search=null;count=null;categoryControl=null;categoryLabel=null;emptyGallery=null;emptyTitle=null;previewPanel=null;appearanceRefresh.clear();
        if(steel)buildSteel();
        else if("home".equals(page))buildHome(materialPage("Nexus Retro Icons"));
        else if("settings".equals(page))buildMaterialSettings();
        else if("appearance".equals(page))buildAppearanceContent(materialPage("Appearance"));
        else if("installed".equals(page))buildMaterialInstalled();
        else if("backup".equals(page))buildBackupContent(materialPage("Backup"));
        else if("about".equals(page))buildAboutContent(materialPage("About"));
        else if(extra(page))buildExtra(materialPage(extraTitle(page)));
        else buildMaterial();
        if(grid!=null){refilter();if(!visible.isEmpty())grid.setSelection(Math.min(galleryPosition,visible.size()-1));}
        if(root!=null){root.setLayoutDirection("fa".equals(locale)?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);fontEngine.apply(root,prefs.font,locale);if("appearance".equals(page))refreshAppearance();}
        addDock();if("performance".equals(page))startLab();
    }
    // All five profiles share the catalog and actions, but new profiles own their geometry and hierarchy.
    private void buildMaterial(){
        root=vertical();root.setBackgroundColor(bg);root.setPadding(dp(prefs.theme==ThemeProfile.VOID?12:16),dp(10),dp(prefs.theme==ThemeProfile.VOID?12:16),dp(4));root.setFocusableInTouchMode(true);
        switch(prefs.theme){
            case SILK: buildSilkHeader();break;
            case NEXUS: buildSignatureHeader();break;
            case AQUA: buildAquaHeader();break;
            case VOID: buildVoidHeader();break;
            default: buildMaterialHeader();
        }
        if(!picker)addMappingBanner(root);
        addSearchBar(root);
        addCategoryBar(root);
        buildIdentityGrid(root);
        setContentView(root);root.requestFocus();
    }
    private LinearLayout identityHeader(boolean logo,boolean dotted,int size){
        LinearLayout header=row();
        if(logo){ImageView image=new ImageView(this);image.setImageResource(AdaptiveBrandEngine.icon(this,AdaptiveBrandEngine.target(this,prefs)));image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(42),dp(42));lp.setMarginEnd(dp(10));header.addView(image,lp);}
        if(dotted&&!picker&&!"en".equals(locale)){DotMatrix emblem=new DotMatrix(this,"N",prefs.signalRed?material.signal:fg);emblem.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);LinearLayout.LayoutParams e=new LinearLayout.LayoutParams(dp(23),dp(25));e.setMarginEnd(dp(8));header.addView(emblem,e);}
        LinearLayout text=vertical();header.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        if(dotted&&!picker&&"en".equals(locale)){DotMatrix brand=new DotMatrix(this,"NEXUS RETRO",fg);text.addView(brand,new LinearLayout.LayoutParams(-1,dp(22)));}
        else{TextView title=label(picker?"Choose an icon":"Nexus Retro Icons",size,fg);title.setTypeface(null,Typeface.BOLD);title.setMaxLines(2);text.addView(title);}
        LinearLayout identity=row();if(dotted&&!picker&&prefs.signalRed){View signal=new View(this);signal.setBackground(shape(material.signal,8));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(7),dp(7));p.setMarginEnd(dp(6));identity.addView(signal,p);}
        TextView version=label(VERSION+" · "+txt.icons(all.size(),formatNumber(all.size())),12,muted);version.setMaxLines(2);identity.addView(version,new LinearLayout.LayoutParams(0,-2,1));text.addView(identity);
        if(!picker){LinearLayout settings=materialIconButton("settings","Settings",()->materialSettings());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(48),dp(48));p.setMarginStart(dp(6));header.addView(settings,p);}
        return header;
    }
    private void buildMaterialHeader(){root.addView(identityHeader(true,false,22));if(!picker)addActions(root,0);}
    private void buildSignatureHeader(){
        if(!playful()){buildMaterialHeader();return;}
        LinearLayout head=vertical();head.setPadding(dp(13),dp(10),dp(13),dp(8));head.setBackground(NexusPlayful.hero(this,dark));head.addView(identityHeader(true,false,24));
        if(!picker)addActions(head,2);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);root.addView(head,lp);
    }
    private void buildSilkHeader(){
        LinearLayout header=identityHeader(false,false,29);header.setPadding(dp(4),dp(4),dp(2),dp(3));root.addView(header);
        if(!picker){LinearLayout actionDeck=vertical();actionDeck.setBackground(material.shape(surface,24,0));actionDeck.setPadding(dp(5),dp(4),dp(5),dp(4));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);lp.bottomMargin=dp(6);root.addView(actionDeck,lp);addActions(actionDeck,1);}
    }
    private Drawable aquaHero(){
        return new IdentityArt(ThemeProfile.AQUA,material.surface,MaterialSkin.mix(material.surface,material.container,.65f),material.primary,0,dp(26));
    }
    private void buildAquaHeader(){
        LinearLayout hero=vertical();hero.setBackground(aquaHero());hero.setPadding(dp(12),dp(12),dp(12),dp(10));hero.addView(identityHeader(true,false,24));
        if(!picker)addActions(hero,2);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);root.addView(hero,p);
    }
    private void buildVoidHeader(){
        LinearLayout head=identityHeader(false,prefs.dotMatrix,24);head.setPadding(dp(4),dp(4),dp(2),dp(5));root.addView(head);
        dividerLine(root,material.outlineVariant,4,6);
        if(!picker){LinearLayout rail=vertical();rail.setBackground(material.shape(bg,12,material.outlineVariant));rail.setPadding(dp(4),dp(3),dp(4),dp(3));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);root.addView(rail,p);addActions(rail,3);}
    }
    private void dividerLine(LinearLayout parent,int color,int top,int bottom){View line=new View(this);line.setBackgroundColor(color);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(1));p.topMargin=dp(top);p.bottomMargin=dp(bottom);parent.addView(line,p);}
    private void addActions(LinearLayout parent,int style){
        boolean stacked=getResources().getConfiguration().screenWidthDp<350||getResources().getConfiguration().fontScale>1.3f;
        LinearLayout actions=stacked?vertical():row();LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(-1,-2);a.topMargin=dp(style==0?12:style==2?10:2);a.bottomMargin=dp(style==0?9:2);parent.addView(actions,a);
        View apply=style==1||style==3?actionTile("Apply pack","layers",true,style,()->applyGuide()):button("Apply pack",true,v->applyGuide());
        View installed=style==1||style==3?actionTile("Installed apps","grid",false,style,()->installedApps()):button("Installed apps",false,v->installedApps());
        LinearLayout.LayoutParams p=stacked?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1);if(stacked)p.bottomMargin=dp(4);else p.setMarginEnd(dp(style==3?4:8));actions.addView(apply,p);
        actions.addView(installed,stacked?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1));
    }
    private View actionTile(String text,String glyph,boolean primary,int style,Runnable action){
        LinearLayout item=row();item.setGravity(Gravity.CENTER);item.setPaddingRelative(dp(8),dp(7),dp(8),dp(7));item.setMinimumHeight(dp(48));item.setClickable(true);item.setFocusable(true);
        boolean voidStyle=style==3;int color=voidStyle&&primary?onAccent:primary?accent:fg;
        item.setBackground(voidStyle?(primary?material.filled(true):material.clickable(Color.TRANSPARENT,12,0,fg)):material.clickable(primary?material.container:material.surface,14,0,fg));
        item.addView(new MaterialSkin.Glyph(this,glyph,color),new LinearLayout.LayoutParams(dp(21),dp(21)));
        TextView title=label(text,14,color);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMarginStart(dp(5));item.addView(title,p);
        item.setContentDescription(tr(text));item.setOnClickListener(v->action.run());Motion.press(item);return item;
    }
    private void addSearchBar(LinearLayout parent){
        final ThemeProfile style=prefs.theme;LinearLayout well=row();
        int fill=style==ThemeProfile.VOID?bg:surface;int stroke=style==ThemeProfile.SILK?0:material.outlineVariant;
        well.setBackground(material.shape(fill,style==ThemeProfile.VOID?12:28,stroke));well.setPaddingRelative(dp(13),0,dp(4),0);
        well.addView(new MaterialSkin.Glyph(this,"search",muted),new LinearLayout.LayoutParams(dp(22),dp(22)));
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(fg);search.setHintTextColor(muted);search.setTextSize(16);search.setHint(tr("Search icons"));search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);search.setOnEditorActionListener((v,a,event)->{if(a==EditorInfo.IME_ACTION_SEARCH){hideKeyboard();return true;}return false;});
        search.setContentDescription(tr("Search icons"));search.setPaddingRelative(dp(10),0,dp(4),0);search.setBackgroundColor(Color.TRANSPARENT);search.setText(query);
        well.addView(search,new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout clear=materialIconButton("close","Clear search",()->search.setText(""));clear.setVisibility(query.isEmpty()?View.GONE:View.VISIBLE);well.addView(clear,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,dp(style==ThemeProfile.AQUA?54:50));sl.topMargin=dp(4);sl.bottomMargin=dp(6);parent.addView(well,sl);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int st,int before,int c){query=s.toString();clear.setVisibility(query.isEmpty()?View.GONE:View.VISIBLE);galleryPosition=0;scheduleSearch();}public void afterTextChanged(Editable e){}});
    }
    private void buildIdentityGrid(LinearLayout parent){
        grid=new GridView(this);grid.setNumColumns(GridView.AUTO_FIT);grid.setColumnWidth(dp(galleryColumn()));grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);grid.setVerticalSpacing(dp(prefs.theme.gridGap()));grid.setHorizontalSpacing(dp(prefs.theme.gridGap()));grid.setClipToPadding(false);grid.setPadding(0,0,0,dp(10));
        if(prefs.theme==ThemeProfile.SILK){grid.setBackground(material.shape(surface,24,0));grid.setPadding(dp(5),dp(6),dp(5),dp(8));}
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));adapter=new IconAdapter();grid.setAdapter(adapter);grid.setOnItemClickListener((a,v,p,id)->{hideKeyboard();if(p>=0&&p<visible.size()){Motion.tick(v);showIcon(visible.get(p));}});
        addGalleryGrid(parent);
    }
    private void scheduleSearch(){
        searchHandler.removeCallbacks(searchRefresh);searchHandler.postDelayed(searchRefresh,110);
    }
    private final HashMap<String,Integer> categoryCounts=new HashMap<>();
    private final HashMap<String,String> iconNames=new HashMap<>(),iconSearch=new HashMap<>(),iconSearchCompact=new HashMap<>();
    private String iconName(Icon i){String name=iconNames.get(i.id);return name==null?txt.icon(i.label):name;}
    private final Set<String> favorites=new HashSet<>();
    private final Map<String,List<Icon>> variants=new HashMap<>();
    private final Map<String,Icon> uniqueLabels=new HashMap<>();
    private final Set<String> ambiguousLabels=new HashSet<>();
    private String mappingComponent="",mappingLabel="";
    private JSONObject manualMappings=new JSONObject();
    private Scan cachedScan;
    private long startupStart=0,startupMs=0;
    private PerformanceLab lab;private TextView labReadout;
    private final Handler labHandler=new Handler(Looper.getMainLooper());
    private final Runnable labTick=new Runnable(){public void run(){if(lab==null||labReadout==null||!"performance".equals(page)||isDestroyed())return;refreshLab();labHandler.postDelayed(this,1800);}};
    private static final int EXPORT_MIGRATION=71,IMPORT_MIGRATION=72;
    private final ExecutorService migrationWorker=Executors.newSingleThreadExecutor();
    private boolean migrationBusy;
    private String variantKey(Icon i){return UiStrings.searchKey(i.cat+" "+i.stem).replace(" · uncropped","").replace(" (uncropped)","");}
    private void indexVariants(){
        variants.clear();uniqueLabels.clear();ambiguousLabels.clear();
        for(Icon i:all){String vk=variantKey(i);List<Icon> vi=variants.get(vk);if(vi==null){vi=new ArrayList<>();variants.put(vk,vi);}vi.add(i);String k=UiStrings.compactKey(UiStrings.searchKey(i.label));if(ambiguousLabels.contains(k))continue;Icon old=uniqueLabels.put(k,i);if(old!=null&&!old.id.equals(i.id)){uniqueLabels.remove(k);ambiguousLabels.add(k);}}
        manualMappings=MigrationEngine.obj(studio().getString("manual_mappings","{}"));
    }
    private boolean ninja(){return "ninja".equals(StudioPrefs.performance(this));}
    private boolean lowEffects(){return ninja()||"lite".equals(StudioPrefs.performance(this));}

    private void indexCategories(){
        categoryCounts.clear();iconNames.clear();iconSearch.clear();iconSearchCompact.clear();for(Icon i:all){categoryCounts.put(i.cat,categoryCounts.containsKey(i.cat)?categoryCounts.get(i.cat)+1:1);String name=txt.icon(i.label);iconNames.put(i.id,name);String key=UiStrings.searchKey(i.searchKey+" "+name+" "+categoryTitle(i.cat));iconSearch.put(i.id,key);iconSearchCompact.put(i.id,UiStrings.compactKey(key));}
        categoryCounts.put(CategoryGroups.ALL,all.size());
        int newest=0;for(Icon i:all)if(i.id.startsWith("ic_rc6_"))newest++;
        categoryCounts.put(CategoryGroups.NEW,newest);
        favorites.clear();favorites.addAll(getSharedPreferences("nexus_favorites",MODE_PRIVATE).getStringSet("ids",Collections.emptySet()));favorites.retainAll(byName.keySet());
    }
    private int categoryCount(String id){return CategoryGroups.FAVORITES.equals(id)?favorites.size():categoryCounts.containsKey(id)?categoryCounts.get(id):0;}
    private String categoryTitle(String id){return tr(CategoryGroups.title(id));}
    private void selectCategory(String id){if(!CategoryGroups.known(id))return;category=id;galleryPosition=0;refreshCategoryBar();refilter();}
    private LinearLayout categoryControl;private TextView categoryLabel;
    private void addCategoryBar(LinearLayout parent){
        boolean stacked=getResources().getConfiguration().screenWidthDp<360||getResources().getConfiguration().fontScale>1.20f;
        LinearLayout bar=stacked?vertical():row();bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(0,0,0,dp(8));
        categoryControl=row();categoryControl.setPadding(dp(12),dp(8),dp(10),dp(8));categoryControl.setMinimumHeight(dp(48));
        categoryControl.setBackground(steel?skin.button(false):prefs.theme==ThemeProfile.SILK?material.clickable(Color.TRANSPARENT,14,0,fg):prefs.theme==ThemeProfile.AQUA?material.clickable(material.container,24,0,material.onContainer):material.clickable(prefs.theme==ThemeProfile.VOID?bg:surface,18,material.outlineVariant,fg));
        categoryControl.addView(new MaterialSkin.Glyph(this,"filter",accent),new LinearLayout.LayoutParams(dp(20),dp(20)));
        categoryLabel=label("",15,fg);categoryLabel.setTypeface(null,Typeface.BOLD);categoryLabel.setMaxLines(2);categoryLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams title=new LinearLayout.LayoutParams(0,-2,1);title.setMarginStart(dp(9));title.setMarginEnd(dp(6));categoryControl.addView(categoryLabel,title);
        categoryControl.addView(new MaterialSkin.Glyph(this,"down",muted),new LinearLayout.LayoutParams(dp(22),dp(22)));
        categoryControl.setFocusable(true);categoryControl.setClickable(true);categoryControl.setOnClickListener(v->chooseCategory());Motion.press(categoryControl);
        count=label("",13,muted);count.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);count.setMaxLines(2);if(!stacked)count.setMaxWidth(dp(118));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,-2);cp.setMarginStart(dp(10));
        if(stacked){bar.addView(categoryControl,new LinearLayout.LayoutParams(-1,-2));LinearLayout.LayoutParams stackedCount=new LinearLayout.LayoutParams(-1,-2);stackedCount.topMargin=dp(3);bar.addView(count,stackedCount);}
        else{bar.addView(categoryControl,new LinearLayout.LayoutParams(0,-2,1));bar.addView(count,cp);}
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(steel?8:0);parent.addView(bar,p);
        refreshCategoryBar();
    }
    private void refreshCategoryBar(){if(categoryLabel!=null){categoryLabel.setText(categoryTitle(category));categoryControl.setContentDescription(tr("Categories")+", "+categoryTitle(category));}}
    private void chooseCategory(){
        hideKeyboard();
        if(activeDialog!=null&&activeDialog.isShowing())activeDialog.dismiss();
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout sheet=vertical();sheet.setFocusableInTouchMode(true);sheet.setBackground(steel?skin.dialog():material.shape(material.dialog,28,0));sheet.setPadding(dp(16),dp(10),dp(16),dp(10));
        if(!steel){View handle=new View(this);handle.setBackground(material.shape(material.outline,3,0));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(dp(34),dp(4));hp.gravity=Gravity.CENTER_HORIZONTAL;hp.bottomMargin=dp(8);sheet.addView(handle,hp);}
        LinearLayout heading=row();TextView name=label("Categories",23,fg);name.setTypeface(null,Typeface.BOLD);heading.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView close=button("×",false,v->d.dismiss());close.setTextSize(22);close.setContentDescription(tr("Close"));heading.addView(close,new LinearLayout.LayoutParams(dp(48),dp(48)));sheet.addView(heading);
        EditText filter=new EditText(this);filter.setSingleLine(true);filter.setTextSize(15);filter.setHint(tr("Find a category"));filter.setHintTextColor(muted);filter.setTextColor(fg);filter.setPaddingRelative(dp(14),dp(8),dp(14),dp(8));filter.setBackground(steel?skin.inset():material.shape(surface,22,material.outlineVariant));filter.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);filter.setMinHeight(dp(48));fp.topMargin=dp(6);fp.bottomMargin=dp(6);sheet.addView(filter,fp);
        FrameLayout listFrame=new FrameLayout(this);ListView list=new ListView(this);list.setDivider(null);list.setCacheColorHint(Color.TRANSPARENT);list.setPadding(0,0,0,dp(8));list.setVerticalScrollBarEnabled(true);
        TextView empty=label("No matching categories",15,muted);empty.setGravity(Gravity.CENTER);empty.setVisibility(View.GONE);
        listFrame.addView(list,new FrameLayout.LayoutParams(-1,-1));listFrame.addView(empty,new FrameLayout.LayoutParams(-1,-1));list.setEmptyView(empty);
        sheet.addView(listFrame,new LinearLayout.LayoutParams(-1,0,1));
        CategoryAdapter data=new CategoryAdapter();list.setAdapter(data);
        list.setOnItemClickListener((a,v,pos,item)->{String id=data.id(pos);if(id!=null){d.dismiss();selectCategory(id);}});
        filter.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){data.filter(s.toString());list.setSelection(0);}public void afterTextChanged(Editable e){}});
        d.setContentView(sheet);Window w=d.getWindow();
        if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setDimAmount(.50f);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);}
        d.show();trackDialog(d);
        if(w!=null){int width=Math.min(getResources().getDisplayMetrics().widthPixels,dp(560));int height=getResources().getDisplayMetrics().heightPixels;w.setLayout(width,Math.max(dp(210),Math.min((int)(height*.80),height-dp(42))));}
        sheet.setLayoutDirection("fa".equals(locale)?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);sheet.requestFocus();fontEngine.apply(sheet,prefs.font,locale);Motion.enter(sheet,dp(25));
        int pos=data.positionOf(category);if(pos>3)list.setSelection(Math.max(0,pos-1));
    }
    private final class CategoryAdapter extends BaseAdapter {
        final ArrayList<String[]> rows=new ArrayList<>();
        CategoryAdapter(){filter("");}
        void filter(String raw){rows.clear();String q=UiStrings.searchKey(raw);
            for(String[] group:CategoryGroups.GROUPS){ArrayList<String> shown=new ArrayList<>();String translatedGroup=tr(group[0]);
                for(int i=1;i<group.length;i++){String id=group[i];if(q.isEmpty()||UiStrings.matches(categoryTitle(id),q)||UiStrings.matches(CategoryGroups.title(id),q)||(!group[0].isEmpty()&&(UiStrings.matches(translatedGroup,q)||UiStrings.matches(group[0],q))))shown.add(id);}
                if(!shown.isEmpty()){if(!group[0].isEmpty())rows.add(new String[]{null,translatedGroup});for(String id:shown)rows.add(new String[]{id,categoryTitle(id)});}
            }notifyDataSetChanged();
        }
        String id(int pos){return rows.get(pos)[0];}int positionOf(String id){for(int i=0;i<rows.size();i++)if(id.equals(rows.get(i)[0]))return i;return 0;}
        public int getCount(){return rows.size();}public Object getItem(int p){return rows.get(p);}public long getItemId(int p){return p;}
        public boolean areAllItemsEnabled(){return false;}public boolean isEnabled(int p){return id(p)!=null;}public int getViewTypeCount(){return 2;}public int getItemViewType(int p){return id(p)==null?0:1;}
        public View getView(int p,View old,ViewGroup parent){
            String[] entry=rows.get(p);String id=entry[0];
            if(id==null){
                TextView header=old instanceof TextView?(TextView)old:label("",13,accent);header.setText(entry[1]);header.setTypeface(null,Typeface.BOLD);header.setPaddingRelative(dp(12),dp(14),dp(10),dp(6));if(Build.VERSION.SDK_INT>=28)header.setAccessibilityHeading(true);fontEngine.apply(header,prefs.font,locale);return header;
            }
            boolean selected=id.equals(category);int color=selected?(steel?Color.WHITE:material.onContainer):fg;
            LinearLayout item;
            if(old instanceof LinearLayout)item=(LinearLayout)old;
            else{
                item=row();item.setMinimumHeight(dp(51));item.setPaddingRelative(dp(13),dp(9),dp(10),dp(9));
                TextView title=label("",15,fg);title.setMaxLines(2);item.addView(title,new LinearLayout.LayoutParams(0,-2,1));
                TextView amount=label("",13,muted);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,-2);cp.setMarginStart(dp(9));item.addView(amount,cp);
                MaterialSkin.Glyph check=new MaterialSkin.Glyph(MainActivity.this,"check",fg);LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(dp(22),dp(22));gp.setMarginStart(dp(9));item.addView(check,gp);
            }
            if(!(item.getTag() instanceof Boolean)||!item.getTag().equals(selected)){item.setTag(selected);item.setBackground(steel?(selected?skin.button(true):skin.row(false,false)):material.clickable(selected?material.container:material.dialog,16,0,selected?material.onContainer:fg));}
            TextView title=(TextView)item.getChildAt(0);title.setText(entry[1]);title.setTextColor(color);title.setTypeface(null,selected?Typeface.BOLD:Typeface.NORMAL);
            TextView amount=(TextView)item.getChildAt(1);amount.setText(formatNumber(categoryCount(id)));amount.setTextColor(selected?color:muted);
            MaterialSkin.Glyph check=(MaterialSkin.Glyph)item.getChildAt(2);check.update(color,selected);check.setVisibility(selected?View.VISIBLE:View.INVISIBLE);
            item.setContentDescription(entry[1]+", "+txt.icons(categoryCount(id),formatNumber(categoryCount(id)))+(selected?", "+tr("Selected"):""));fontEngine.apply(item,prefs.font,locale);return item;
        }
    }
    private LinearLayout emptyGallery;private TextView emptyTitle;
    private void addGalleryGrid(LinearLayout parent){
        FrameLayout area=new FrameLayout(this);area.addView(grid,new FrameLayout.LayoutParams(-1,-1));
        emptyGallery=vertical();emptyGallery.setGravity(Gravity.CENTER);emptyGallery.setPadding(dp(16),dp(12),dp(16),dp(12));emptyGallery.setVisibility(View.GONE);
        emptyTitle=label("No matching icons",17,muted);emptyTitle.setGravity(Gravity.CENTER);emptyGallery.addView(emptyTitle);
        TextView clear=button("Browse all",true,v->browseAll());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.topMargin=dp(14);emptyGallery.addView(clear,lp);
        area.addView(emptyGallery,new FrameLayout.LayoutParams(-1,-1));grid.setEmptyView(emptyGallery);parent.addView(area,new LinearLayout.LayoutParams(-1,0,1));
    }
    private void toggleFavorite(Icon icon,TextView control){
        if(!favorites.add(icon.id))favorites.remove(icon.id);
        getSharedPreferences("nexus_favorites",MODE_PRIVATE).edit().putStringSet("ids",new HashSet<>(favorites)).apply();
        control.setText(tr(favorites.contains(icon.id)?"Remove from favorites":"Add to favorites"));
        if(CategoryGroups.FAVORITES.equals(category))refilter();
    }

    private void hideKeyboard(){View focus=getCurrentFocus();if(focus==null)focus=search;if(focus==null)return;InputMethodManager imm=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(imm!=null)imm.hideSoftInputFromWindow(focus.getWindowToken(),0);focus.clearFocus();}
    private void refilter(){
        searchHandler.removeCallbacks(searchRefresh);if(adapter==null)return;
        visible.clear();String q=UiStrings.searchKey(query),compact=UiStrings.compactKey(q);
        Set<String> seen=new HashSet<>();boolean cleaner=!picker&&studio().getBoolean("hide_duplicates",false)&&q.isEmpty()&&!CategoryGroups.FAVORITES.equals(category)&&!CategoryGroups.NEW.equals(category);
        for(Icon i:all){if(CategoryGroups.matches(category,i.cat,i.id,favorites)&&UiStrings.searchMatches(iconSearch.get(i.id),iconSearchCompact.get(i.id),q,compact)){if(cleaner&&!seen.add(variantKey(i)))continue;visible.add(i);}}
        adapter.notifyDataSetChanged();grid.setSelection(0);
        int total=categoryCount(category);count.setText(q.isEmpty()?(cleaner&&total!=visible.size()?txt.fmt("%s of %s",formatNumber(visible.size()),formatNumber(total)):txt.icons(total,formatNumber(total))):txt.fmt("%s of %s",formatNumber(visible.size()),formatNumber(total)));
        if(emptyTitle!=null)emptyTitle.setText(tr(CategoryGroups.FAVORITES.equals(category)&&favorites.isEmpty()?"No favorites yet":"No matching icons"));
        refreshCategoryBar();
    }
    private int galleryColumn(){
        int base="compact".equals(prefs.density)?(steel?65:82):"large".equals(prefs.density)?(steel?110:135):steel?76:100;
        float scale=getResources().getConfiguration().fontScale;
        return Math.round(base*Math.max(1f,Math.min(1.7f,scale)))+("fa".equals(locale)?8:0);
    }
    private int galleryIconSize(){return "compact".equals(prefs.density)?48:"large".equals(prefs.density)?84:64;}
    private class IconAdapter extends BaseAdapter {
        public int getCount(){return visible.size();}
        public Object getItem(int i){return visible.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int p,View view,ViewGroup parent){
            LinearLayout card;
            if(view==null){card=vertical();card.setGravity(Gravity.CENTER);card.setPadding(dp(steel?3:6),dp(steel?5:9),dp(steel?3:6),dp(6));if(!steel){ThemeProfile style=prefs.theme;
                    int fill=style==ThemeProfile.VOID||style==ThemeProfile.SILK?Color.TRANSPARENT:surface;
                    card.setBackground(material.clickable(fill,style==ThemeProfile.VOID?10:20,style==ThemeProfile.VOID?material.outlineVariant:0,fg));
                }
                ImageView image=new ImageView(MainActivity.this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                if(prefs.theme==ThemeProfile.AQUA){image.setBackground(material.shape(material.container,22,0));image.setPadding(dp(4),dp(4),dp(4),dp(4));}
                card.addView(image,new LinearLayout.LayoutParams(dp(galleryIconSize()),dp(galleryIconSize())));applyIconShape(image,prefs.shape);applyMono(image,prefs.monoGallery());
                TextView txt=label("",12,fg);if(steel){txt.setTypeface(null,Typeface.BOLD);if(dark)txt.setShadowLayer(dp(1),0,dp(1),0x99000000);else txt.setShadowLayer(dp(1),0,dp(1),0xa0ffffff);}txt.setGravity(Gravity.CENTER);txt.setMaxLines(2);txt.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(6);card.addView(txt,lp);fontEngine.apply(card,prefs.font,locale);
                android.graphics.Paint.FontMetricsInt fm=txt.getPaint().getFontMetricsInt();
                int textHeight=Math.max(txt.getLineHeight()*2,(fm.bottom-fm.top)*2)+dp(2);
                int contentHeight=dp(galleryIconSize()+6)+textHeight+card.getPaddingTop()+card.getPaddingBottom();
                int baseHeight=dp((steel?112:prefs.theme==ThemeProfile.VOID?120:prefs.theme==ThemeProfile.SILK?124:130)+(galleryIconSize()-64));
                card.setLayoutParams(new AbsListView.LayoutParams(-1,Math.max(contentHeight,baseHeight)));
            }else card=(LinearLayout)view;
            Icon icon=visible.get(p);if(playful()){int[] pop=NexusPlayful.colors(icon.cat,dark);int fill=MaterialSkin.mix(surface,pop[0],.45f);card.setBackground(material.clickable(fill,24,0,fg));}bindThumbnail((ImageView)card.getChildAt(0),icon.res);((TextView)card.getChildAt(1)).setText(iconName(icon));card.setContentDescription(iconName(icon));return card;
        }
    }
    private void showIcon(Icon i){
        if(picker){Intent out=new Intent();out.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE,Intent.ShortcutIconResource.fromContext(this,i.res));out.putExtra(Intent.EXTRA_SHORTCUT_ICON,BitmapFactory.decodeResource(getResources(),i.res));setResult(RESULT_OK,out);finish();return;}
        if(!mappingComponent.isEmpty()){String cmp=mappingComponent;showMessage("Save local mapping",mappingLabel+"\n"+iconName(i)+"\n"+tr("Local suggestion only. Apply manually in your launcher."),"Cancel","Save",()->{try{manualMappings.put(cmp,i.id);studio().edit().putString("manual_mappings",manualMappings.toString()).apply();mappingComponent="";mappingLabel="";cachedScan=null;navigate("installed");toast("Local mapping saved");}catch(Exception e){toast("Export failed");}});return;}
        LinearLayout body=vertical();body.setGravity(Gravity.CENTER_HORIZONTAL);body.setPadding(dp(24),dp(16),dp(24),dp(8));
        ImageView image=new ImageView(this);image.setImageResource(i.res);image.setScaleType(ImageView.ScaleType.FIT_CENTER);body.addView(image,new LinearLayout.LayoutParams(dp(144),dp(144)));
        TextView cat=label(CategoryGroups.title(i.cat),14,muted);cat.setGravity(Gravity.CENTER);cat.setPadding(0,dp(14),0,dp(6));body.addView(cat);
        TextView src=label(i.path,12,muted);src.setTextDirection(View.TEXT_DIRECTION_LTR);src.setGravity(Gravity.CENTER);body.addView(src);
        TextView favorite=button(favorites.contains(i.id)?"Remove from favorites":"Add to favorites",false,null);
        favorite.setOnClickListener(v->toggleFavorite(i,favorite));LinearLayout.LayoutParams fl=new LinearLayout.LayoutParams(-1,-2);fl.topMargin=dp(12);body.addView(favorite,fl);
        if(variants.containsKey(variantKey(i))&&variants.get(variantKey(i)).size()>1)body.addView(button("Icon variants",false,v->{if(activeDialog!=null)activeDialog.dismiss();showVariants(i);}));
        body.addView(button("Add to collection",false,v->{if(activeDialog!=null)activeDialog.dismiss();addToCollection(i);}));
        body.addView(button("Icon Composer",false,v->{if(activeDialog!=null)activeDialog.dismiss();startWorkshop(BitmapFactory.decodeResource(getResources(),i.res));}));
        body.addView(button("Icon Inspector",false,v->{if(activeDialog!=null)activeDialog.dismiss();BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeResource(getResources(),i.res,opts);int count=0;for(String id:exactComponents.values())if(i.id.equals(id))count++;showMessage("Icon Inspector",i.id+"\n"+opts.outWidth+" × "+opts.outHeight+" px\n"+tr("Exact components")+": "+count+"\n"+i.path,"Close",null,null);}));
        showPanel(iconName(i),body,"Close","Export PNG",()->save(i));
    }
    private void save(Icon i){pending=i;Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.setType("image/png");intent.addCategory(Intent.CATEGORY_OPENABLE);intent.putExtra(Intent.EXTRA_TITLE,i.id+".png");try{startActivityForResult(intent,SAVE_ICON);}catch(Exception e){Toast.makeText(this,tr("No file picker available"),Toast.LENGTH_LONG).show();pending=null;}}
    @Override protected void onActivityResult(int r,int result,Intent data){
        super.onActivityResult(r,result,data);
        if(r>=PREVIEW_WALL&&r<=WEBP_EXPORT){
            if(result!=RESULT_OK||data==null||data.getData()==null)return;android.net.Uri uri=data.getData();
            try{if(r==PREVIEW_WALL){Bitmap wall=IconWorkshop.read(getContentResolver(),uri);try(FileOutputStream out=new FileOutputStream(previewWall())){if(!wall.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();}finally{wall.recycle();}buildUi();}
            else if(r==MAP_EXPORT||r==MAP_IMPORT)mappingBundleResult(r,uri);
            else if(r==VAULT_IMPORT||r==VAULT_EXPORT)vaultPassword(r,uri);
            else if(r==WEBP_EXPORT){if(workshopOutput==null)throw new IOException();try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null||!workshopOutput.compress(Bitmap.CompressFormat.WEBP,94,out))throw new IOException();}toast("WebP exported");}
            }catch(Exception e){toast("Export failed");}return;
        }
        if(r==EXPORT_MIGRATION||r==IMPORT_MIGRATION){if(result==RESULT_OK&&data!=null&&data.getData()!=null)migrationResult(r,data.getData());return;}
        if(r==IMPORT_WORKSHOP){if(result==RESULT_OK&&data!=null&&data.getData()!=null){try{startWorkshop(IconWorkshop.read(getContentResolver(),data.getData()));}catch(Exception e){toast("Could not decode icon");}}return;}
        if(r==SAVE_WORKSHOP){if(result==RESULT_OK&&data!=null&&data.getData()!=null)try(InputStream in=new FileInputStream(workshopFile());OutputStream out=getContentResolver().openOutputStream(data.getData())){BackupArchive.transfer(in,out);toast("PNG exported");}catch(Exception e){toast("Export failed");}return;}
        if(r==SAVE_COLLECTION){if(result==RESULT_OK&&data!=null&&data.getData()!=null)exportCollection(data.getData());return;}

        if(r==IMPORT_FONT||r==IMPORT_PROFILE||r==EXPORT_PROFILE){if(result==RESULT_OK)appearanceResult(r,data);return;}
        if(r==SAVE_BACKUP){
            if(result==RESULT_OK&&data!=null&&data.getData()!=null){
                if(!BackupExporter.save(this,data.getData()))Toast.makeText(this,tr("Prepared ZIP unavailable; prepare again."),Toast.LENGTH_LONG).show();
            }else BackupExporter.pickerCancelled();
            if("backup".equals(page)&&backupStatus!=null){updateBackupView();backupHandler.removeCallbacks(backupTick);backupHandler.post(backupTick);}return;
        }
        if(r!=SAVE_ICON)return;
        if(result==RESULT_OK&&data!=null&&data.getData()!=null&&pending!=null){
            try(OutputStream out=getContentResolver().openOutputStream(data.getData())){
                if(out==null)throw new IOException("No output stream");Bitmap b=BitmapFactory.decodeResource(getResources(),pending.res);if(b==null)throw new IOException("Could not decode icon");try{if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG encode failed");}finally{b.recycle();}Toast.makeText(this,tr("PNG exported"),Toast.LENGTH_SHORT).show();
            }catch(Exception e){Toast.makeText(this,txt.diagnostic("Export failed: "+e.getMessage()),Toast.LENGTH_LONG).show();}
        }
        pending=null;
    }
    private void applyGuide(){
        hideKeyboard();LinearLayout body=vertical();body.setPadding(dp(12),dp(8),dp(12),dp(6));
        paragraph(body,"Choose the icon pack in your launcher settings. Launcher support varies.");
        paragraph(body,"Nothing: long-press Home, open Customization, then Icon Pack. Samsung: use Theme Park if supported. ColorOS: check Personalizations or the home launcher icon settings.");
        paragraph(body,"Select the default pack and reapply Nexus to refresh cached icons. For unsupported launchers, use manual icon editing.");
        body.addView(button("Home app settings",false,v->{try{startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));}catch(Exception e){toast("Open your launcher settings manually");}}));
        showPanel("Apply Nexus Retro",body,"Close","Pack applied",()->{AdaptiveBrandEngine.state(this).edit().putBoolean("pack_applied",true).apply();if("pack".equals(AdaptiveBrandEngine.mode(this)))AdaptiveBrandEngine.sync(this,prefs);else if("auto".equals(AdaptiveBrandEngine.mode(this)))AdaptiveBrandEngine.select(this,prefs,"pack");toast("Icon updated");buildUi();});
    }

    // Nexus Steel: actual Android widgets, shared icon data and the same thumbnail cache.
    private void navigate(String destination){
        if(legacyRoute&&("home".equals(destination)||("settings".equals(destination)&&page.equals(legacyRoot)))){finish();return;}if(destination.equals(page))return;
        hideKeyboard();rememberGallery();scanToken++;
        if("appearance".equals(page)&&!"appearance".equals(destination)){draft=null;studioDraft=null;}page=destination;buildUi();Motion.enter(root,dp(14));
    }
    private void buildSteel(){
        root=vertical();root.setBackground(skin.fabric());root.setFocusableInTouchMode(true);
        LinearLayout header=row();header.setBackground(skin.toolbar());header.setPadding(dp(11),dp(5),dp(10),dp(5));
        ImageView logo=new ImageView(this);logo.setImageResource(AdaptiveBrandEngine.icon(this,AdaptiveBrandEngine.target(this,prefs)));logo.setScaleType(ImageView.ScaleType.FIT_CENTER);header.addView(logo,new LinearLayout.LayoutParams(dp(38),dp(38)));
        TextView title=label(picker?"Choose an icon":"Nexus Retro",23,Color.WHITE);
        title.setTypeface(Typeface.create("serif",Typeface.BOLD));title.setShadowLayer(dp(1.5f),0,dp(1),0xcc0b1720);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(0,-2,1);tl.setMarginStart(dp(10));header.addView(title,tl);
        if(!picker){TextView apply=button("Apply",true,v->applyGuide());apply.setPadding(dp(12),dp(3),dp(12),dp(3));apply.setTextSize(13);apply.setMinimumHeight(dp(42));header.addView(apply,new LinearLayout.LayoutParams(-2,dp(42)));}
        root.addView(header,new LinearLayout.LayoutParams(-1,dp(58)));

        LinearLayout content=vertical();content.setPadding(dp(12),dp(10),dp(12),dp(5));
        root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        if(!picker&&"off".equals(StudioPrefs.dock(this,prefs))){
            LinearLayout dock=row();dock.setBackground(skin.navBar());dock.setPadding(dp(5),dp(5),dp(5),dp(5));
            addTab(dock,"home","Home","gallery");addTab(dock,"gallery","Gallery","gallery");addTab(dock,"collections","Collections","layers");addTab(dock,"settings","Settings","settings");root.addView(dock,new LinearLayout.LayoutParams(-1,dp(66)));
        }
        setContentView(root);root.requestFocus();
        switch(page){
            case "home":buildHome(content);break;
            case "installed":startInstalledScan(content);break;
            case "settings":buildSteelSettings(content);break;
            case "appearance":buildAppearanceContent(content);break;
            case "backup":buildBackupContent(content);break;
            case "about":buildAboutContent(content);break;
            default:if(extra(page))buildExtra(content);else buildSteelGallery(content);
        }
    }
    private void addTab(LinearLayout dock,String id,String title,String glyph){
        LinearLayout tab=vertical();tab.setGravity(Gravity.CENTER);boolean selected=page.equals(id)||("settings".equals(id)&&("backup".equals(page)||"about".equals(page)||"appearance".equals(page)));
        tab.setSelected(selected);tab.setFocusable(true);tab.setClickable(true);tab.setBackground(skin.tab(selected));
        tab.setContentDescription(tr(title)+(selected?", "+tr("Selected"):""));tab.setOnClickListener(v->navigate(id));
        SteelSkin.Glyph g=new SteelSkin.Glyph(this,glyph,selected?0xfff6fbff:0xffc7d1da);
        tab.addView(g,new LinearLayout.LayoutParams(dp(25),dp(25)));
        TextView t=label(title,12,selected?Color.WHITE:0xffdce2e7);t.setTypeface(null,Typeface.BOLD);t.setGravity(Gravity.CENTER);
        t.setShadowLayer(dp(1),0,dp(1),0xaa000000);tab.addView(t);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMarginStart(dp(2));lp.setMarginEnd(dp(2));dock.addView(tab,lp);
    }
    private void buildSteelGallery(LinearLayout content){
        if(!picker)addMappingBanner(content);
        LinearLayout well=row();well.setBackground(skin.inset());well.setPadding(dp(11),0,dp(10),0);
        well.addView(new SteelSkin.Glyph(this,"search",muted),new LinearLayout.LayoutParams(dp(23),dp(23)));
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(fg);search.setHintTextColor(muted);search.setTextSize(16);
        search.setHint(tr("Search icons"));search.setContentDescription(tr("Search icons"));search.setBackgroundColor(Color.TRANSPARENT);
        search.setPadding(dp(8),0,dp(2),0);search.setText(query);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);search.setOnEditorActionListener((v,a,event)->{if(a==EditorInfo.IME_ACTION_SEARCH){hideKeyboard();return true;}return false;});
        well.addView(search,new LinearLayout.LayoutParams(0,-1,1));TextView clear=button("×",false,v->search.setText(""));clear.setContentDescription(tr("Clear search"));clear.setTextSize(21);well.addView(clear,new LinearLayout.LayoutParams(dp(44),dp(40)));content.addView(well,new LinearLayout.LayoutParams(-1,dp(48)));

        addCategoryBar(content);
        grid=new GridView(this);grid.setNumColumns(GridView.AUTO_FIT);grid.setColumnWidth(dp(galleryColumn()));grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);grid.setHorizontalSpacing(dp(4));grid.setVerticalSpacing(dp(1));grid.setClipToPadding(false);grid.setPadding(0,dp(2),0,dp(5));grid.setSelector(new ColorDrawable(dark?0x405b8dae:0x30507aa2));
        adapter=new IconAdapter();grid.setAdapter(adapter);grid.setOnItemClickListener((a,v,p,id)->{hideKeyboard();if(p>=0&&p<visible.size()){Motion.tick(v);showIcon(visible.get(p));}});
        addGalleryGrid(content);
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int c,int f){}
            public void onTextChanged(CharSequence s,int st,int before,int c){query=s.toString();galleryPosition=0;scheduleSearch();}
            public void afterTextChanged(Editable e){}
        });
    }
    private void buildSteelSettings(LinearLayout content){buildSettingsStudio(content);}
    private void settingRow(LinearLayout parent,String glyph,String title,String detail,boolean first,boolean last,Runnable action){
        LinearLayout row=row();row.setBackground(skin.row(first,last));row.setPadding(dp(12),dp(8),dp(10),dp(8));row.setMinimumHeight(dp(62));row.setClickable(true);row.setFocusable(true);
        row.addView(new SteelSkin.Glyph(this,glyph,fg),new LinearLayout.LayoutParams(dp(28),dp(28)));
        LinearLayout texts=vertical();LinearLayout.LayoutParams tx=new LinearLayout.LayoutParams(0,-2,1);tx.setMarginStart(dp(12));row.addView(texts,tx);
        TextView a=label(title,16,fg);a.setTypeface(null,Typeface.BOLD);texts.addView(a);if(detail!=null&&!detail.isEmpty())texts.addView(label(detail,12,muted));
        TextView go=label("›",25,muted);go.setGravity(Gravity.CENTER);row.addView(go,new LinearLayout.LayoutParams(dp(24),-2));
        row.setContentDescription(tr(title)+(detail==null?"":", "+tr(detail)));row.setOnClickListener(v->action.run());parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
    }
    private void materialSettings(){
        materialClassicChoice=steel;navigate("settings");
    }
    private AppearancePrefs draft;private JSONObject studioDraft;
    private final ArrayList<Runnable> appearanceRefresh=new ArrayList<>();
    private final HashMap<String,UiStrings> previewTranslations=new HashMap<>();
    private TextView previewTitle,previewLanguage;private LinearLayout previewPanel,previewIcons,previewBrand;
    private void openAppearance(){draft=prefs.copy();studioDraft=null;navigate("appearance");}
    private void changeAppearance(String title,String[] keys,String[] names,String current,StringAction action){
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout body=vertical();body.setPadding(dp(13),dp(10),dp(13),dp(12));body.setBackground(steel?skin.dialog():material.shape(material.dialog,26,0));
        TextView heading=label(title,22,fg);heading.setTypeface(null,Typeface.BOLD);heading.setPadding(dp(8),dp(5),dp(8),dp(10));body.addView(heading);
        ScrollView scroll=limitedScroll(.52f);LinearLayout options=vertical();scroll.addView(options);body.addView(scroll,new LinearLayout.LayoutParams(-1,-2));
        for(int i=0;i<keys.length;i++){final String key=keys[i];boolean chosen=key.equals(current);
            LinearLayout row=row();row.setMinimumHeight(dp(48));row.setPaddingRelative(dp(12),dp(8),dp(12),dp(8));row.setBackground(steel?skin.button(chosen):material.clickable(chosen?material.container:surface,15,0,fg));
            TextView t=label(names[i],15,chosen?(steel?Color.WHITE:material.onContainer):fg);row.addView(t,new LinearLayout.LayoutParams(0,-2,1));row.addView(new MaterialSkin.Glyph(this,chosen?"check":"radio",chosen?(steel?Color.WHITE:material.onContainer):muted),new LinearLayout.LayoutParams(dp(23),dp(23)));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(4);options.addView(row,lp);row.setFocusable(true);row.setClickable(true);row.setOnClickListener(v->{d.dismiss();action.accept(key);refreshAppearance();});Motion.press(row);
        }
        body.addView(button("Cancel",false,v->d.dismiss()),new LinearLayout.LayoutParams(-1,-2));d.setContentView(body);Window w=d.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setDimAmount(.45f);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);}
        d.show();trackDialog(d);if(w!=null)w.setLayout(Math.min(dp(440),getResources().getDisplayMetrics().widthPixels-dp(30)),-2);body.setLayoutDirection("fa".equals(locale)?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);fontEngine.apply(body,prefs.font,locale);Motion.enter(body,dp(16));
    }
    private void appearanceRow(LinearLayout parent,String title,String[] keys,String[] names,StringValue value,StringAction set){
        LinearLayout line=row();line.setMinimumHeight(dp(64));line.setPaddingRelative(dp(16),dp(10),dp(14),dp(10));line.setBackground(steel?skin.row(false,false):material.clickable(surface,20,0,fg));line.setFocusable(true);line.setClickable(true);
        LinearLayout texts=vertical();TextView a=label(title,16,fg);a.setTypeface(null,Typeface.BOLD);texts.addView(a);
        TextView detail=label("",13,muted);texts.addView(detail);line.addView(texts,new LinearLayout.LayoutParams(0,-2,1));line.addView(new MaterialSkin.Glyph(this,"chevron",muted),new LinearLayout.LayoutParams(dp(22),dp(22)));
        appearanceRefresh.add(()->{int i=Arrays.asList(keys).indexOf(value.get());detail.setText(tr(names[Math.max(0,i)]));line.setContentDescription(tr(title)+", "+detail.getText());});
        line.setOnClickListener(v->changeAppearance(title,keys,names,value.get(),set));Motion.press(line);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(5);parent.addView(line,lp);
    }
    private boolean previewDark(){return "dark".equals(draft.mode)||"schedule".equals(draft.mode)&&StudioPrefs.scheduledDark()||"system".equals(draft.mode)&&(getApplicationContext().getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;}
    private ScrollView limitedScroll(float fraction){
        return new ScrollView(this){@Override protected void onMeasure(int w,int h){
            int max=Math.max(dp(90),(int)(getResources().getDisplayMetrics().heightPixels*fraction));int mode=MeasureSpec.getMode(h),size=MeasureSpec.getSize(h);
            super.onMeasure(w,MeasureSpec.makeMeasureSpec(mode==MeasureSpec.UNSPECIFIED?max:Math.min(max,size),MeasureSpec.AT_MOST));
        }};
    }
    private void themeRow(LinearLayout parent){
        LinearLayout line=row();line.setMinimumHeight(dp(64));line.setPaddingRelative(dp(16),dp(9),dp(14),dp(9));line.setBackground(steel?skin.row(false,false):material.clickable(surface,20,0,fg));line.setClickable(true);line.setFocusable(true);
        LinearLayout labels=vertical();TextView heading=label("Theme",16,fg);heading.setTypeface(null,Typeface.BOLD);labels.addView(heading);TextView value=label("",13,muted);labels.addView(value);
        line.addView(labels,new LinearLayout.LayoutParams(0,-2,1));line.addView(new MaterialSkin.Glyph(this,"chevron",muted),new LinearLayout.LayoutParams(dp(22),dp(22)));
        appearanceRefresh.add(()->{String name=tr(draft.theme.title);value.setText(draft.autoTheme?txt.fmt("Automatic · %s",name):name);line.setContentDescription(tr("Theme")+", "+value.getText());});
        line.setOnClickListener(v->chooseTheme());Motion.press(line);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);parent.addView(line,p);
    }
    private Dialog appearanceDialog(String heading,LinearLayout content){
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        content.setBackground(steel?skin.dialog():material.shape(material.dialog,26,0));content.setPadding(dp(13),dp(10),dp(13),dp(12));
        TextView title=label(heading,22,fg);title.setTypeface(null,Typeface.BOLD);title.setPadding(dp(6),dp(5),dp(6),dp(10));content.addView(title);
        d.setContentView(content);Window w=d.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setDimAmount(.45f);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);}return d;
    }
    private void presentAppearanceDialog(Dialog d,LinearLayout body){
        d.show();trackDialog(d);Window w=d.getWindow();if(w!=null)w.setLayout(Math.min(dp(500),getResources().getDisplayMetrics().widthPixels-dp(24)),-2);body.setLayoutDirection("fa".equals(locale)?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);fontEngine.apply(body,prefs.font,locale);Motion.enter(body,dp(16));
    }
    private void chooseTheme(){
        LinearLayout body=vertical();Dialog d=appearanceDialog("Choose a theme",body);
        ScrollView scroll=limitedScroll(.66f);LinearLayout tiles=vertical();scroll.addView(tiles);body.addView(scroll,new LinearLayout.LayoutParams(-1,-2));
        boolean split=getResources().getConfiguration().screenWidthDp>=350&&getResources().getConfiguration().fontScale<=1.2f;
        ThemeProfile detected=AppearancePrefs.deviceTheme();
        LinearLayout automatic=vertical();automatic.setPadding(dp(13),dp(10),dp(13),dp(10));automatic.setBackground(steel?skin.panel():material.clickable(draft.autoTheme?material.container:surface,20,draft.autoTheme?accent:material.outlineVariant,fg));automatic.setFocusable(true);automatic.setClickable(true);
        int autoColor=!steel&&draft.autoTheme?material.onContainer:fg;
        LinearLayout autoHead=row();TextView nameAuto=label("Follow this phone",16,autoColor);nameAuto.setTypeface(null,Typeface.BOLD);autoHead.addView(nameAuto,new LinearLayout.LayoutParams(0,-2,1));autoHead.addView(new MaterialSkin.Glyph(this,draft.autoTheme?"check":"radio",accent),new LinearLayout.LayoutParams(dp(23),dp(23)));automatic.addView(autoHead);
        automatic.addView(label(txt.fmt("Detected: %s · %s",Build.MODEL,tr(detected.title)),13,autoColor));automatic.addView(label("Select manually to disable automatic switching.",12,autoColor));automatic.setSelected(draft.autoTheme);
        automatic.setContentDescription(tr("Automatic theme")+", "+tr(detected.title)+(draft.autoTheme?", "+tr("Selected"):""));automatic.setOnClickListener(v->{if(!draft.theme.isNew()&&"swing".equals(draft.motion))draft.motion="theme";draft.autoTheme=true;draft.resolveTheme();d.dismiss();refreshAppearance();});Motion.press(automatic);
        LinearLayout.LayoutParams autoLp=new LinearLayout.LayoutParams(-1,-2);autoLp.bottomMargin=dp(8);tiles.addView(automatic,autoLp);
        LinearLayout pair=null;int i=0;
        for(ThemeProfile t:ThemeProfile.values()){
            if(!split||i%2==0){pair=row();pair.setGravity(Gravity.TOP);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.bottomMargin=dp(7);tiles.addView(pair,pp);}
            boolean selected=t==draft.theme&&!draft.autoTheme;MaterialSkin sample=new MaterialSkin(this,previewDark(),draft.accentColor(),t,draft.pureBlack,draft.signalRed);
            LinearLayout tile=vertical();tile.setClickable(true);tile.setFocusable(true);tile.setPadding(dp(8),dp(8),dp(8),dp(9));int selectedText=steel?fg:material.onContainer;
            tile.setBackground(steel?skin.panel():material.clickable(selected?material.container:surface,18,selected?accent:material.outlineVariant,fg));
            MaterialSkin.Preview thumb=new MaterialSkin.Preview(this,sample,t==ThemeProfile.STEEL);tile.addView(thumb,new LinearLayout.LayoutParams(-1,dp(split?82:104)));
            LinearLayout details=row();TextView name=label(t.title,14,selected?selectedText:fg);name.setTypeface(null,Typeface.BOLD);name.setMaxLines(2);details.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            MaterialSkin.Glyph check=new MaterialSkin.Glyph(this,selected?"check":"radio",selected?accent:muted);details.addView(check,new LinearLayout.LayoutParams(dp(20),dp(20)));tile.addView(details);
            TextView detail=label(t.description,12,selected?selectedText:muted);detail.setMaxLines(2);tile.addView(detail);
            if(t==detected){TextView recommended=label("Recommended for this phone",11,selected?selectedText:accent);tile.addView(recommended);}
            tile.setContentDescription(tr(t.title)+", "+tr(t.description)+(selected?", "+tr("Selected"):""));tile.setSelected(selected);
            tile.setOnClickListener(v->{if(draft.theme!=t&&!draft.theme.isNew()&&"swing".equals(draft.motion)&&t.isNew())draft.motion="theme";draft.chooseTheme(t);d.dismiss();refreshAppearance();});Motion.press(tile);
            LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);if(split&&i%2==0)tp.setMarginEnd(dp(7));pair.addView(tile,tp);i++;
        }
        if(split&&i%2!=0){Space spacer=new Space(this);pair.addView(spacer,new LinearLayout.LayoutParams(0,0,1));}
        body.addView(button("Cancel",false,v->d.dismiss()),new LinearLayout.LayoutParams(-1,-2));presentAppearanceDialog(d,body);
    }
    private interface BooleanAction{void set(boolean value);}
    private void voidToggle(LinearLayout parent,String name,String description,boolean checked,BooleanAction setter){
        LinearLayout line=row();line.setMinimumHeight(dp(62));line.setPaddingRelative(dp(8),dp(6),dp(8),dp(6));LinearLayout labels=vertical();
        TextView title=label(name,15,fg);title.setTypeface(null,Typeface.BOLD);labels.addView(title);labels.addView(label(description,12,muted));line.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        Switch toggle=new Switch(this);toggle.setChecked(checked);toggle.setContentDescription(tr(name));toggle.setMinWidth(dp(48));toggle.setMinHeight(dp(48));
        toggle.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{accent,muted}));
        toggle.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{MaterialSkin.mix(accent,bg,.55f),MaterialSkin.mix(muted,bg,.7f)}));
        line.addView(toggle);toggle.setOnCheckedChangeListener((b,v)->{setter.set(v);refreshAppearance();});line.setOnClickListener(v->toggle.setChecked(!toggle.isChecked()));parent.addView(line);
    }
    private void chooseVoidControls(){
        LinearLayout body=vertical();Dialog d=appearanceDialog("Void controls",body);ScrollView scroll=limitedScroll(.58f);LinearLayout options=vertical();scroll.addView(options);body.addView(scroll);
        voidToggle(options,"Pure black","Black background in dark mode",draft.pureBlack,v->draft.pureBlack=v);
        voidToggle(options,"Dot matrix","Dot lettering for Nexus brand",draft.dotMatrix,v->draft.dotMatrix=v);
        voidToggle(options,"Signal red","Red status and progress accents",draft.signalRed,v->draft.signalRed=v);
        voidToggle(options,"Mono preview","Grayscale in the gallery only",draft.monoPreview,v->draft.monoPreview=v);
        body.addView(button("Close",true,v->d.dismiss()),new LinearLayout.LayoutParams(-1,-2));presentAppearanceDialog(d,body);
    }
    private static android.graphics.ColorMatrixColorFilter grayFilter;
    private void applyMono(ImageView view,boolean enabled){
        if(!enabled){view.clearColorFilter();return;}if(grayFilter==null){android.graphics.ColorMatrix m=new android.graphics.ColorMatrix();m.setSaturation(0);grayFilter=new android.graphics.ColorMatrixColorFilter(m);}view.setColorFilter(grayFilter);
    }
    private void buildAppearanceContent(LinearLayout content){
        if(draft==null)draft=prefs.copy();appearanceRefresh.clear();
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=vertical();body.setPadding(dp(14),dp(8),dp(14),dp(18));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        LinearLayout previewHost=body;
        if(getResources().getConfiguration().screenHeightDp>=820&&getResources().getConfiguration().fontScale<=1.12f){previewHost=vertical();previewHost.setPadding(dp(14),0,dp(14),0);content.addView(previewHost,0,new LinearLayout.LayoutParams(-1,-2));}
        if(steel){TextView title=label("Appearance",23,fg);title.setTypeface(null,Typeface.BOLD);previewHost.addView(title);}
        TextView section=label("Live preview",14,accent);section.setTypeface(null,Typeface.BOLD);section.setPadding(0,dp(8),0,dp(7));previewHost.addView(section);
        previewPanel=vertical();previewPanel.setPadding(dp(16),dp(15),dp(16),dp(15));
        previewTitle=label("Nexus Retro Icons",24,fg);previewTitle.setTypeface(null,Typeface.BOLD);previewBrand=row();previewBrand.addView(previewTitle,new LinearLayout.LayoutParams(0,-2,1));previewPanel.addView(previewBrand);
        previewLanguage=label("",15,muted);previewLanguage.setPadding(0,dp(5),0,dp(10));previewPanel.addView(previewLanguage);
        previewIcons=row();previewIcons.setGravity(Gravity.CENTER);previewPanel.addView(previewIcons,new LinearLayout.LayoutParams(-1,-2));previewHost.addView(previewPanel,new LinearLayout.LayoutParams(-1,-2));
        TextView previewNotice=label("Preview only; launcher icons remain unchanged.",12,muted);previewNotice.setPadding(0,dp(7),0,dp(9));previewHost.addView(previewNotice);
        themeRow(body);
        appearanceRow(body,"Playful interface",new String[]{"on","off"},new String[]{"On","Off"},()->draft.playful?"on":"off",v->draft.playful="on".equals(v));
        LinearLayout voidRow=row();voidRow.setMinimumHeight(dp(54));voidRow.setPaddingRelative(dp(16),dp(9),dp(14),dp(9));voidRow.setBackground(steel?skin.row(false,false):material.clickable(surface,20,0,fg));voidRow.setFocusable(true);voidRow.setClickable(true);
        TextView voidTitle=label("Void controls",15,fg);voidTitle.setTypeface(null,Typeface.BOLD);voidRow.addView(voidTitle,new LinearLayout.LayoutParams(0,-2,1));voidRow.addView(new MaterialSkin.Glyph(this,"chevron",muted),new LinearLayout.LayoutParams(dp(22),dp(22)));
        voidRow.setOnClickListener(v->chooseVoidControls());Motion.press(voidRow);LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,-2);vp.bottomMargin=dp(5);body.addView(voidRow,vp);appearanceRefresh.add(()->voidRow.setVisibility(draft.theme==ThemeProfile.VOID?View.VISIBLE:View.GONE));
        appearanceRow(body,"Font",new String[]{"auto","system","classic","google","shabnam","custom"},new String[]{"Recommended","System default","Classic Sans","Google Sans","Shabnam","Custom font"},()->draft.font,v->{if("custom".equals(v)&&!new File(getFilesDir(),"custom-ui-font").isFile()){pickFont();}else draft.font=v;});
        body.addView(button("Import font",false,v->pickFont()),new LinearLayout.LayoutParams(-1,-2));
        appearanceRow(body,"Language",new String[]{"system","en","fa","ru"},new String[]{"System default","English","Persian","Russian"},()->draft.lang,v->draft.lang=v);
        appearanceRow(body,"Color mode",new String[]{"system","light","dark","schedule"},new String[]{"System","Light","Dark","Night schedule"},()->draft.mode,v->draft.mode=v);
        appearanceRow(body,"Accent color",new String[]{"dynamic","blue","green","purple","orange","rose","mono"},new String[]{"Theme / dynamic","Blue","Green","Purple","Orange","Rose","Monochrome"},()->draft.accent,v->draft.accent=v);
        appearanceRow(body,"Animations",new String[]{"theme","swing","smooth","flow","signal","classic","off"},new String[]{"Theme default","Swing","Smooth","Flow","Signal","Classic","Off"},()->draft.motion,v->draft.motion=v);
        appearanceRow(body,"Haptic feedback",new String[]{"off","on"},new String[]{"Off","On"},()->draft.haptic?"on":"off",v->draft.haptic="on".equals(v));
        appearanceRow(body,"Gallery layout",new String[]{"compact","comfortable","large"},new String[]{"Compact","Comfortable","Large"},()->draft.density,v->draft.density=v);
        appearanceRow(body,"Icon shape preview",new String[]{"original","round","rounded"},new String[]{"Original","Round","Rounded square"},()->draft.shape,v->draft.shape=v);
        appearanceRow(body,"Splash screen",new String[]{"studio","minimal","off"},new String[]{"Studio","Minimal","Off"},()->draft.splash,v->draft.splash=v);
        TextView preset=button("Presets",false,v->changeAppearance("Presets",new String[]{"classic","pixel","midnight","persian"},new String[]{"Classic Era","Pixel Experience","Midnight","Persian Edition"},"",key->draft.preset(key)));body.addView(preset,new LinearLayout.LayoutParams(-1,-2));
        body.addView(button("Export profile",false,v->pickProfileExport()),new LinearLayout.LayoutParams(-1,-2));
        body.addView(button("Import profile",false,v->pickProfileImport()),new LinearLayout.LayoutParams(-1,-2));
        body.addView(button("Reset to defaults",false,v->{draft=AppearancePrefs.defaults();refreshAppearance();}),new LinearLayout.LayoutParams(-1,-2));
        LinearLayout footer=vertical();footer.setPadding(dp(14),dp(7),dp(14),dp(7));footer.setBackgroundColor(bg);content.addView(footer);
        footer.addView(button("Apply changes",true,v->applyAppearance()),new LinearLayout.LayoutParams(-1,-2));
    }
    private void refreshAppearance(){
        if(draft==null||previewPanel==null)return;for(Runnable update:appearanceRefresh)update.run();
        boolean d=previewDark();
        MaterialSkin pm=new MaterialSkin(this,d,draft.accentColor(),draft.theme,draft.pureBlack,draft.signalRed);SteelSkin ps=new SteelSkin(this,d,draft.accentColor());
        previewPanel.setBackground(draft.isSteel()?ps.panel():draft.theme==ThemeProfile.AQUA?new IdentityArt(ThemeProfile.AQUA,pm.surface,pm.container,pm.primary,0,dp(26)):pm.shape(draft.theme==ThemeProfile.VOID?pm.background:pm.surface,22,pm.outlineVariant));int color=draft.isSteel()?ps.fg():pm.foreground;
        String l="system".equals(draft.lang)?locale:draft.lang;
        UiStrings previewText=txt;if(!locale.equals(l)){previewText=previewTranslations.get(l);if(previewText==null){previewText=new UiStrings(this,l);previewTranslations.put(l,previewText);}}
        previewTitle.setText(previewText.get(draft.theme.title));previewTitle.setTextColor(color);
        while(previewBrand.getChildCount()>1)previewBrand.removeViewAt(1);
        boolean dotted=draft.theme==ThemeProfile.VOID&&draft.dotMatrix&&"en".equals(l);
        previewTitle.setVisibility(dotted?View.GONE:View.VISIBLE);
        if(dotted){DotMatrix dots=new DotMatrix(this,"NEXUS VOID",color);previewBrand.addView(dots,new LinearLayout.LayoutParams(0,dp(23),1));}
if(draft.theme==ThemeProfile.VOID&&draft.signalRed){View signal=new View(this);signal.setBackground(pm.shape(pm.signal,8,0));LinearLayout.LayoutParams dotLp=new LinearLayout.LayoutParams(dp(8),dp(8));dotLp.setMarginStart(dp(6));previewBrand.addView(signal,dotLp);}
        previewLanguage.setTextColor(draft.isSteel()?ps.muted():pm.primary);
        previewLanguage.setText("fa".equals(l)?"به نکسوس رترو خوش آمدید":"ru".equals(l)?"Добро пожаловать в Nexus Retro":"Welcome to Nexus Retro");
        previewPanel.setLayoutDirection("fa".equals(l)?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
        previewTitle.setTypeface(fontEngine.face(draft.font,l,Typeface.BOLD));previewLanguage.setTypeface(fontEngine.face(draft.font,l,Typeface.NORMAL));
        fontEngine.applyText(previewTitle,draft.font,l);fontEngine.applyText(previewLanguage,draft.font,l);
        int n="compact".equals(draft.density)?5:"large".equals(draft.density)?3:4;
        if(previewIcons.getChildCount()!=n){
            for(int i=0;i<previewIcons.getChildCount();i++)cancelThumbnail((ImageView)previewIcons.getChildAt(i));previewIcons.removeAllViews();
            for(int i=0;i<n;i++){ImageView item=new ImageView(this);int pos=Math.min(i*23,all.size()-1);if(pos>=0)bindThumbnail(item,all.get(pos).res);item.setScaleType(ImageView.ScaleType.FIT_CENTER);int size=dp(Math.max(28,Math.min(n==5?42:n==3?62:50,(getResources().getConfiguration().screenWidthDp-100)/n-6)));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(size,size);lp.setMarginStart(dp(3));lp.setMarginEnd(dp(3));previewIcons.addView(item,lp);}
        }
        for(int i=0;i<previewIcons.getChildCount();i++){ImageView item=(ImageView)previewIcons.getChildAt(i);applyIconShape(item,draft.shape);applyMono(item,draft.monoGallery());}
        Motion.enter(previewPanel,dp(5),draft.resolvedMotion());
    }
    private void applyAppearance(){
        if(draft==null)return;
        if("custom".equals(draft.font)&&!new File(getFilesDir(),"custom-ui-font").isFile())draft.font="auto";
        historyCheckpoint();studio().edit().putBoolean("theme_schedule",false).apply();String old=prefs.lang;draft.save(this);if(studioDraft!=null){StudioPrefs.importProfile(this,studioDraft);studioDraft=null;}page="appearance";draft=null;
        if(Build.VERSION.SDK_INT>=33&&!old.equals(AppearancePrefs.store(this).getString("language","system"))){
            android.app.LocaleManager lm=getSystemService(android.app.LocaleManager.class);
            if(lm!=null){String wanted=AppearancePrefs.store(this).getString("language","system");lm.setApplicationLocales("system".equals(wanted)?android.os.LocaleList.getEmptyLocaleList():android.os.LocaleList.forLanguageTags(wanted));new android.os.Handler(getMainLooper()).postDelayed(()->{if(!isDestroyed()&&!isFinishing()&&"appearance".equals(page))recreate();},400);return;}
        }
        recreate();
    }
    private void applyIconShape(ImageView image,String variant){
        if("original".equals(variant)){image.setClipToOutline(false);image.setOutlineProvider(ViewOutlineProvider.BACKGROUND);return;}
        image.setOutlineProvider(new ViewOutlineProvider(){public void getOutline(View view,android.graphics.Outline outline){int w=view.getWidth(),h=view.getHeight();if(w<=0||h<=0)return;int n=Math.min(w,h),x=(w-n)/2,y=(h-n)/2;if("round".equals(variant))outline.setOval(x,y,x+n,y+n);else outline.setRoundRect(x,y,x+n,y+n,n*.22f);}});
        image.setClipToOutline(true);
    }
    private void pickFont(){Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);in.setType("*/*");in.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(in,IMPORT_FONT);}catch(Exception e){toast("No file picker available");}}
    private void pickProfileImport(){Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);in.setType("application/json");in.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(in,IMPORT_PROFILE);}catch(Exception e){toast("No file picker available");}}
    private void pickProfileExport(){Intent in=new Intent(Intent.ACTION_CREATE_DOCUMENT);in.setType("application/json");in.addCategory(Intent.CATEGORY_OPENABLE);in.putExtra(Intent.EXTRA_TITLE,"Nexus_Appearance.json");try{startActivityForResult(in,EXPORT_PROFILE);}catch(Exception e){toast("No file picker available");}}
    private byte[] readUri(android.net.Uri uri,int limit)throws IOException{
        try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException();byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){if(out.size()+n>limit)throw new IOException();out.write(b,0,n);}return out.toByteArray();}
    }
    private void appearanceResult(int request,Intent data){
        if(data==null||data.getData()==null)return;if(draft==null)draft=prefs.copy();
        try{
            if(request==IMPORT_FONT){
                byte[] bytes=readUri(data.getData(),8*1024*1024);
                File f=File.createTempFile("nexus-font-",".tmp",getCacheDir());
                try{try(FileOutputStream out=new FileOutputStream(f)){out.write(bytes);}Typeface tf=Typeface.createFromFile(f);if(tf==null)throw new IOException();
                    File dest=new File(getFilesDir(),"custom-ui-font");File staged=new File(getFilesDir(),"font-stage");try(FileOutputStream out=new FileOutputStream(staged)){out.write(bytes);}
                    if(!staged.renameTo(dest)){staged.delete();throw new IOException();}fontEngine.cache.clear();draft.font="custom";toast("Font imported");
                }finally{f.delete();}
            }else if(request==IMPORT_PROFILE){JSONObject imported=new JSONObject(new String(readUri(data.getData(),65536),"UTF-8"));draft=AppearancePrefs.parse(imported);studioDraft=imported.optJSONObject("studio");if("custom".equals(draft.font)&&!new File(getFilesDir(),"custom-ui-font").exists())draft.font="auto";toast("Profile imported");}
            else if(request==EXPORT_PROFILE){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException();JSONObject profile=draft.json();profile.put("studio",studioDraft==null?StudioPrefs.exportProfile(this):studioDraft);out.write(profile.toString(2).getBytes("UTF-8"));}toast("Profile exported");}
            refreshAppearance();
        }catch(Exception e){toast(request==IMPORT_FONT?"Invalid font file":"Invalid profile");}
    }

    private interface StringAction {void accept(String value);}
    private interface StringValue {String get();}
    // Installed app coverage is based on actual package-manager results, not estimated counts.
    private static class AppEntry {
        final ResolveInfo info;final String label,component;final Icon icon;final int status;
        AppEntry(ResolveInfo i,String label,String component,Icon icon,int status){info=i;this.label=label;this.component=component;this.icon=icon;this.status=status;}
        String statusLabel(){return status==2?"Mapped":status==3?"Local icon":status==4?"Label match":status==1?"Suggested":"Missing";}
        String description(){return status==2?"Exact component mapping":status==3?"Local suggestion only. Apply manually in your launcher.":status==4?"Unique label suggestion / not verified":status==1?"Package suggestion / missing activity":"No automatic mapping";}
    }
    private static class Scan {
        final ArrayList<AppEntry> entries=new ArrayList<>();
        int mapped=0,suggested=0;
        final StringBuilder report=new StringBuilder("Nexus Retro "+VERSION+" — unmapped launcher activities\n");
        int missing(){return entries.size()-mapped-suggested;}
        int unmapped(){return entries.size()-mapped;}
    }
    private Scan scanInstalled(){
        Scan result=new Scan();JSONObject localRules=MigrationEngine.obj(studio().getString("manual_mappings","{}"));Intent intent=new Intent(Intent.ACTION_MAIN);intent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> installed=getPackageManager().queryIntentActivities(intent,0);
        for(ResolveInfo a:installed){
            if(Thread.currentThread().isInterrupted())break;
            if(a.activityInfo==null||a.activityInfo.packageName.equals(getPackageName()))continue;
            String pkg=a.activityInfo.packageName;String cmp=pkg+"/"+a.activityInfo.name;
            CharSequence name=a.loadLabel(getPackageManager());String title=name==null?pkg:name.toString();
            String id=exactComponents.get(cmp);Icon icon=id==null?null:byName.get(id);int status=0;
            if(icon!=null){status=2;result.mapped++;}
            else {icon=byName.get(packages.optString(pkg,""));if(icon!=null){status=1;result.suggested++;}
                else{String key=UiStrings.compactKey(UiStrings.searchKey(title));icon=key.length()>=5?uniqueLabels.get(key):null;if(icon!=null){status=4;result.suggested++;}}}
            Icon local=byName.get(localRules.optString(cmp));if(local!=null){icon=local;if(status!=2){if(status==0)result.suggested++;status=3;}}
            result.entries.add(new AppEntry(a,title,cmp,icon,status));
        }
        Collections.sort(result.entries,(a,b)->a.label.compareToIgnoreCase(b.label));
        for(AppEntry a:result.entries)if(a.status!=2)result.report.append(a.label).append(" | ").append(a.component).append("\n");
        return result;
    }
    private void startInstalledScan(LinearLayout content){
        int token=++scanToken;content.removeAllViews();
        TextView loading=label("Checking installed apps…",16,fg);loading.setGravity(Gravity.CENTER);content.addView(loading,new LinearLayout.LayoutParams(-1,0,1));
        scanner.execute(()->{
            try{
                Scan result=scanInstalled();
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&token==scanToken&&"installed".equals(page)){cachedScan=result;renderInstalled(content,result);}});
            }catch(Exception e){
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&token==scanToken&&"installed".equals(page)){
                    content.removeAllViews();TextView err=label("Could not list installed apps.",16,fg);err.setPadding(dp(6),dp(10),0,dp(10));content.addView(err);
                    content.addView(button("Retry",true,v->startInstalledScan(content)));
                }});
            }
        });
    }
    private void renderInstalled(LinearLayout content,Scan result){
        content.removeAllViews();
        LinearLayout meter=vertical();meter.setPadding(dp(12),dp(10),dp(12),dp(10));meter.setBackground(steel?skin.summary():material.shape(material.container,24,0));
        LinearLayout top=row();TextView coverage=label("Activity coverage",16,steel?Color.WHITE:material.onContainer);coverage.setTypeface(null,Typeface.BOLD);top.addView(coverage,new LinearLayout.LayoutParams(0,-2,1));
        TextView pct=label(result.entries.isEmpty()?"—":java.text.NumberFormat.getPercentInstance(Locale.forLanguageTag(locale)).format(result.mapped/(double)result.entries.size()),18,steel?0xffc0e1fa:material.onContainer);pct.setTypeface(null,Typeface.BOLD);top.addView(pct);meter.addView(top);
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(Math.max(1,result.entries.size()));progress.setProgress(result.mapped);
        progress.setProgressTintList(ColorStateList.valueOf(steel?0xff86bce4:accent));progress.setProgressBackgroundTintList(ColorStateList.valueOf(steel?0xff121c25:material.outlineVariant));progress.setContentDescription(txt.fmt("%s of %s mapped",formatNumber(result.mapped),formatNumber(result.entries.size())));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(8));pp.topMargin=dp(6);pp.bottomMargin=dp(6);meter.addView(progress,pp);
        TextView numbers=label(txt.fmt("%s mapped · %s suggested · %s missing",formatNumber(result.mapped),formatNumber(result.suggested),formatNumber(result.missing())),12,steel?0xffe1e7ec:material.onContainer);numbers.setLineSpacing(dp(2),1f);meter.addView(numbers);content.addView(meter);

        LinearLayout filters=row();LinearLayout.LayoutParams fl=new LinearLayout.LayoutParams(-1,dp(46));fl.topMargin=dp(8);fl.bottomMargin=dp(7);content.addView(filters,fl);
        TextView allBtn=button(txt.fmt("All (%s)",formatNumber(result.entries.size())),!onlyUnmapped,v->{onlyUnmapped=false;{cachedScan=result;renderInstalled(content,result);}});TextView missingBtn=button(txt.fmt("Unmapped (%s)",formatNumber(result.unmapped())),onlyUnmapped,v->{onlyUnmapped=true;{cachedScan=result;renderInstalled(content,result);}});
        LinearLayout.LayoutParams f1=new LinearLayout.LayoutParams(0,-1,1);f1.setMarginEnd(dp(4));filters.addView(allBtn,f1);filters.addView(missingBtn,new LinearLayout.LayoutParams(0,-1,1));

        ArrayList<AppEntry> shown=new ArrayList<>();for(AppEntry a:result.entries)if(!onlyUnmapped||a.status!=2)shown.add(a);
        if(shown.isEmpty()){
            TextView empty=label(result.entries.isEmpty()?"No visible launcher activities.":onlyUnmapped?"All visible launcher activities are mapped.":"No entries.",15,muted);empty.setGravity(Gravity.CENTER);content.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
        }else{
            ListView list=new ListView(this);list.setDivider(steel?null:new ColorDrawable(bg));list.setDividerHeight(steel?0:dp(4));list.setBackgroundColor(Color.TRANSPARENT);list.setCacheColorHint(Color.TRANSPARENT);
            list.setAdapter(new InstalledAdapter(shown));list.setOnItemClickListener((a,v,p,id)->showInstalledDetails(shown.get(p)));
            content.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        }
        LinearLayout actions=row();LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(-1,-2);al.topMargin=dp(7);content.addView(actions,al);
        TextView copy=button("Copy unmapped",true,v->reviewReport(result));LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(0,-2,1);cl.setMarginEnd(dp(6));actions.addView(copy,cl);
        actions.addView(button("Refresh",false,v->startInstalledScan(content)),new LinearLayout.LayoutParams(-2,-2));
        fontEngine.apply(content,prefs.font,locale);
    }
    private class InstalledAdapter extends BaseAdapter {
        final ArrayList<AppEntry> items;
        InstalledAdapter(ArrayList<AppEntry> items){this.items=items;}
        public int getCount(){return items.size();}
        public Object getItem(int p){return items.get(p);}
        public long getItemId(int p){return p;}
        public View getView(int position,View recycled,ViewGroup parent){
            LinearLayout line;
            if(recycled==null){
                line=row();line.setMinimumHeight(dp(58));line.setPadding(dp(8),dp(5),dp(8),dp(5));line.setBackground(steel?skin.row(false,false):material.clickable(surface,16,0,fg));
                ImageView icon=new ImageView(MainActivity.this);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);line.addView(icon,new LinearLayout.LayoutParams(dp(38),dp(38)));
                TextView name=label("",15,fg);name.setTypeface(null,Typeface.BOLD);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams n=new LinearLayout.LayoutParams(0,-2,1);n.setMarginStart(dp(9));n.setMarginEnd(dp(6));line.addView(name,n);
                TextView status=label("",12,muted);status.setTypeface(null,Typeface.BOLD);status.setGravity(Gravity.END);line.addView(status,new LinearLayout.LayoutParams(-2,-2));
                TextView arrow=label("›",22,muted);arrow.setGravity(Gravity.CENTER);line.addView(arrow,new LinearLayout.LayoutParams(dp(16),-2));
                line.setLayoutParams(new AbsListView.LayoutParams(-1,-2));
            }else line=(LinearLayout)recycled;
            AppEntry a=items.get(position);
            ImageView img=(ImageView)line.getChildAt(0);
            if(a.icon!=null)bindThumbnail(img,a.icon.res);else if(!ninja()&&studio().getBoolean("fallback_preview",false))bindFallback(img,a);else {cancelThumbnail(img);try{img.setImageDrawable(a.info.loadIcon(getPackageManager()));}catch(Exception e){img.setImageResource(android.R.drawable.sym_def_app_icon);}}
            ((TextView)line.getChildAt(1)).setText(a.label);
            TextView status=(TextView)line.getChildAt(2);status.setText((a.status==2?"✓ ":"! ")+tr(a.statusLabel()));fontEngine.apply(line,prefs.font,locale);status.setTextColor(a.status==2?(dark?0xffa9e0b1:0xff276337):a.status!=0?(dark?0xffffd39a:0xff85520c):(dark?0xffffb5b1:0xff9b302f));
            line.setContentDescription(a.label+", "+tr(a.description()));return line;
        }
    }
    private void browseAll(){
        category="All";query="";galleryPosition=0;
        if(!"gallery".equals(page)){page="gallery";scanToken++;buildUi();}
        else {if(search!=null)search.setText("");refreshCategoryBar();refilter();}
    }
    private void showInstalledDetails(AppEntry a){
        LinearLayout body=vertical();body.setPadding(dp(12),dp(8),dp(12),dp(8));TextView technical=label(a.component,13,muted);technical.setTextDirection(View.TEXT_DIRECTION_LTR);technical.setTextIsSelectable(true);body.addView(technical);body.addView(button("Copy component",false,v->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("Nexus component",a.label+" | "+a.component));toast("Report copied");}));paragraph(body,a.description());
        if(a.icon!=null)body.addView(button("View icon",false,v->{if(activeDialog!=null)activeDialog.dismiss();showIcon(a.icon);}));
        if(manualMappings.has(a.component))paragraph(body,"Local suggestion only. Apply manually in your launcher.");
        body.addView(button("Choose local icon",false,v->{if(activeDialog!=null)activeDialog.dismiss();mappingComponent=a.component;mappingLabel=a.label;category="All";query="";galleryPosition=0;navigate("gallery");}));
        if(manualMappings.has(a.component))body.addView(button("Remove local icon",false,v->{manualMappings.remove(a.component);studio().edit().putString("manual_mappings",manualMappings.toString()).apply();cachedScan=null;if(activeDialog!=null)activeDialog.dismiss();buildUi();}));
        if(a.icon!=null)body.addView(button("Copy mapping candidate",false,v->copyText("Nexus mapping","<item component=\"ComponentInfo{"+a.component+"}\" drawable=\""+a.icon.id+"\" />")));
        body.addView(button("Smart Fallback",true,v->{if(activeDialog!=null)activeDialog.dismiss();try{startWorkshop(IconWorkshop.fromDrawable(a.info.loadIcon(getPackageManager())));}catch(Exception e){toast("Could not decode icon");}}));
        paragraph(body,"Create a retro version of the original app icon for manual use. Launcher support varies.");
        showPanel(a.label,body,"Close",null,null);
    }
    private void reviewReport(Scan scan){
        String report=scan.report.toString();
        String displayed=report;
        if("fa".equals(locale)){
            android.text.BidiFormatter bidi=android.text.BidiFormatter.getInstance(true);
            StringBuilder buffer=new StringBuilder();
            for(String line:report.split("\n")){
                int sep=line.indexOf(" | ");
                if(sep>=0)buffer.append(bidi.unicodeWrap(line.substring(0,sep))).append(" | ").append(bidi.unicodeWrap(line.substring(sep+3)));
                else buffer.append(bidi.unicodeWrap(line));
                buffer.append('\n');
            }displayed=buffer.toString();
        }
        showMessage("Review unmapped apps",displayed+(scan.unmapped()==0?"\n"+tr("No unmapped launcher activities.")+"\n":"")+"\n"+tr("Only app labels and launcher component names are included. Nothing is transmitted automatically."),"Cancel","Copy",()->{
            android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if(clipboard!=null){clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Nexus unmapped apps",report));Toast.makeText(this,tr("Report copied"),Toast.LENGTH_SHORT).show();}
            else Toast.makeText(this,tr("Clipboard unavailable"),Toast.LENGTH_SHORT).show();
        });
    }
    private void installedApps(){navigate("installed");}
    private void about(){navigate("about");}
    private void copyDeveloper(){
        android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        if(clipboard!=null){clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Developer Telegram","@linuxzte"));Toast.makeText(this,tr("Telegram ID copied"),Toast.LENGTH_SHORT).show();}
    }
    private void buildAboutContent(LinearLayout content){
        ScrollView scroll=new ScrollView(this);scroll.setClipToPadding(false);scroll.setFillViewport(true);
        content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout frame=vertical();frame.setGravity(Gravity.CENTER_HORIZONTAL);frame.setPadding(dp(steel?2:20),dp(10),dp(steel?2:20),dp(20));scroll.addView(frame);
        LinearLayout body=vertical();frame.addView(body,new LinearLayout.LayoutParams(Math.max(1,Math.min(dp(560),getResources().getDisplayMetrics().widthPixels-dp(40))),-2));
        if(steel){TextView t=label("About",23,fg);t.setTypeface(null,Typeface.BOLD);body.addView(t);body.addView(button("Back to settings",false,v->navigate("settings")));}
        LinearLayout identity=backupCard();identity.setGravity(Gravity.CENTER_HORIZONTAL);body.addView(identity,new LinearLayout.LayoutParams(-1,-2));
        ImageView logo=new ImageView(this);logo.setImageResource(AdaptiveBrandEngine.icon(this,AdaptiveBrandEngine.target(this,prefs)));identity.addView(logo,new LinearLayout.LayoutParams(dp(82),dp(82)));
        TextView title=label("Nexus Retro Icons",24,fg);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);title.setPadding(0,dp(9),0,0);identity.addView(title);
        TextView version=label(txt.fmt("Version %s",VERSION)+" · "+tr(isComposeBuild()?"Renaissance":"Java Bridge"),13,muted);version.setGravity(Gravity.CENTER);identity.addView(version);int[] taps={0};version.setOnClickListener(v->{if(++taps[0]==7){taps[0]=0;showJavaEra();}});
        LinearLayout stats=backupCard();LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(12);body.addView(stats,sp);
        LinearLayout values=row();values.addView(aboutStat(formatNumber(all.size()),"Icons"),new LinearLayout.LayoutParams(0,-2,1));values.addView(aboutStat(formatNumber(packages.length()),"Packages"),new LinearLayout.LayoutParams(0,-2,1));values.addView(aboutStat(formatNumber(exactComponents.size()),"Activities"),new LinearLayout.LayoutParams(0,-2,1));stats.addView(values);
        TextView note=label("Exact launcher mappings and package suggestions are counted separately.",12,muted);note.setGravity(Gravity.CENTER);note.setPadding(0,dp(10),0,0);stats.addView(note);
        LinearLayout privacy=backupCard();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);body.addView(privacy,lp);
        TextView offline=label("Offline by design",17,fg);offline.setTypeface(null,Typeface.BOLD);privacy.addView(offline);
        TextView description=label("No ads, trackers, network permissions, or root access.",14,muted);description.setLineSpacing(dp(2),1);description.setPadding(0,dp(6),0,dp(9));privacy.addView(description);
        privacy.addView(button("Artwork & source credits",false,v->{try{showMessage("Artwork & source credits",asset("ASSET_CREDITS.md"),"Close",null,null);}catch(Exception e){Toast.makeText(this,tr("Credits unavailable"),Toast.LENGTH_SHORT).show();}}));
        LinearLayout developer=backupCard();LinearLayout.LayoutParams dev=new LinearLayout.LayoutParams(-1,-2);dev.topMargin=dp(12);body.addView(developer,dev);
        TextView made=label("Made by Kiyarash Farhid",17,fg);made.setTypeface(null,Typeface.BOLD);developer.addView(made);
        TextView rights=label("Artwork and fonts have separate terms.",14,muted);rights.setPadding(0,dp(7),0,dp(7));developer.addView(rights);
        TextView reserved=label("Code: GPL-3.0-or-later",13,muted);reserved.setPadding(0,0,0,dp(8));developer.addView(reserved);
        TextView telegram=label("Telegram ID: @linuxzte",14,fg);telegram.setTextIsSelectable(true);developer.addView(telegram);
        TextView copy=button("Copy Telegram ID",true,v->copyDeveloper());LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(12);developer.addView(copy,cp);
        TextView attribution=label("Third-party artwork and marks retain their respective rights.",12,muted);attribution.setGravity(Gravity.CENTER);attribution.setPadding(0,dp(14),0,0);body.addView(attribution);
    }
    private LinearLayout aboutStat(String value,String name){
        LinearLayout v=vertical();v.setGravity(Gravity.CENTER);TextView number=label(value,21,fg);number.setTypeface(null,Typeface.BOLD);v.addView(number);TextView l=label(name,12,muted);l.setGravity(Gravity.CENTER);v.addView(l);return v;
    }

    private void showMessage(String title,String message,String cancel,String action,Runnable onAction){
        TextView text=label(message,14,steel?fg:muted);text.setTextIsSelectable(true);
        text.setPadding(dp(steel?15:0),dp(steel?12:4),dp(steel?15:0),dp(steel?12:8));text.setLineSpacing(dp(3),1f);
        showPanel(title,text,cancel,action,onAction);
    }
    private void showPanel(String title,View body,String cancel,String action,Runnable onAction){
        if(!steel){showMaterialPanel(title,body,cancel,action,onAction);return;}
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout shell=vertical();shell.setBackground(skin.dialog());shell.setPadding(dp(2),dp(2),dp(2),dp(2));
        TextView heading=label(title,18,Color.WHITE);heading.setTypeface(null,Typeface.BOLD);heading.setShadowLayer(dp(1),0,dp(1),0x99000000);heading.setGravity(Gravity.CENTER);heading.setPadding(dp(10),dp(12),dp(10),dp(12));heading.setBackground(skin.toolbar());shell.addView(heading,new LinearLayout.LayoutParams(-1,-2));
        ScrollView scrolling=new ScrollView(this){
            @Override protected void onMeasure(int w,int h){int max=Math.max(dp(110),(int)(getResources().getDisplayMetrics().heightPixels*.57f));int mode=MeasureSpec.getMode(h),size=MeasureSpec.getSize(h);super.onMeasure(w,MeasureSpec.makeMeasureSpec(mode==MeasureSpec.UNSPECIFIED?max:Math.min(size,max),MeasureSpec.AT_MOST));}
        };
        scrolling.addView(body,new ScrollView.LayoutParams(-1,-2));shell.addView(scrolling,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout buttons=row();buttons.setPadding(dp(8),dp(5),dp(8),dp(8));shell.addView(buttons,new LinearLayout.LayoutParams(-1,-2));
        TextView close=button(cancel,false,v->d.dismiss());LinearLayout.LayoutParams c=new LinearLayout.LayoutParams(0,-2,1);if(action!=null)c.setMarginEnd(dp(7));buttons.addView(close,c);
        if(action!=null)buttons.addView(button(action,true,v->{d.dismiss();if(onAction!=null)onAction.run();}),new LinearLayout.LayoutParams(0,-2,1));
        d.setContentView(shell);Window window=d.getWindow();if(window!=null){window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setDimAmount(.45f);}
        d.show();trackDialog(d);if(window!=null)window.setLayout(Math.min(dp(440),getResources().getDisplayMetrics().widthPixels-dp(32)),-2);fontEngine.apply(shell,prefs.font,locale);shell.setLayoutDirection("fa".equals(locale)?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);Motion.enter(shell,dp(16));
    }

    // Material You: dedicated settings and installed pages use the same dynamic roles.
    private LinearLayout materialIconButton(String glyph,String description,Runnable action){
        LinearLayout v=row();v.setGravity(Gravity.CENTER);v.setBackground(material.textButton());v.setContentDescription(tr(description));v.setFocusable(true);v.setClickable(true);
        v.addView(new MaterialSkin.Glyph(this,glyph,accent),new LinearLayout.LayoutParams(dp(24),dp(24)));
        v.setOnClickListener(x->action.run());Motion.press(v);return v;
    }
    private LinearLayout materialPage(String title){
        root=vertical();root.setBackgroundColor(bg);root.setFocusableInTouchMode(true);
        ThemeProfile t=prefs.theme;boolean nested=nestedPage();
        LinearLayout header=vertical();header.setPadding(dp(8),dp(4),dp(8),dp(4));
        if(t==ThemeProfile.AQUA){header.setBackground(aquaHero());LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.setMargins(dp(12),dp(6),dp(12),dp(6));root.addView(header,hp);}else root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout bar=row();header.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout back=materialIconButton("home".equals(page)?"settings":"back","home".equals(page)?"Settings":nested?"Back to settings":"Home",()->navigate("home".equals(page)||nested?"settings":"home"));bar.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView heading=label(title,t==ThemeProfile.SILK?32:t.titleSize(),fg);heading.setTypeface(Typeface.create("sans-serif",t.isNew()?Typeface.BOLD:Typeface.NORMAL));heading.setPaddingRelative(dp(t==ThemeProfile.SILK?12:6),0,dp(8),dp(t==ThemeProfile.SILK?8:0));if(Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        if(t==ThemeProfile.SILK){bar.setMinimumHeight(dp(44));header.addView(heading,new LinearLayout.LayoutParams(-1,-2));}
        else {bar.addView(heading,new LinearLayout.LayoutParams(0,-2,1));if(t==ThemeProfile.VOID&&prefs.signalRed){View signal=new View(this);signal.setBackground(shape(material.signal,8));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(7),dp(7));sp.setMarginEnd(dp(12));bar.addView(signal,sp);}}
        if(t==ThemeProfile.VOID)dividerLine(header,material.outlineVariant,2,2);
        LinearLayout content=vertical();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);root.requestFocus();return content;
    }
    private TextView materialSection(String title){
        TextView t=label(title,14,accent);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setPadding(dp(4),dp(15),dp(4),dp(9));
        if(Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);return t;
    }
    private void buildMaterialSettings(){buildSettingsStudio(materialPage("Settings"));}
    private void materialSettingsRow(LinearLayout parent,String icon,String title,String detail,Runnable action){
        LinearLayout item=row();ThemeProfile style=prefs.theme;item.setBackground(material.clickable(style==ThemeProfile.VOID?bg:surface,style==ThemeProfile.VOID?12:24,style==ThemeProfile.VOID?material.outlineVariant:0,fg));item.setMinimumHeight(dp(style.isNew()?68:80));item.setPadding(dp(14),dp(10),dp(14),dp(10));item.setClickable(true);item.setFocusable(true);
        LinearLayout iconWell=row();iconWell.setGravity(Gravity.CENTER);iconWell.setBackground(material.shape(style==ThemeProfile.VOID?Color.TRANSPARENT:material.container,style==ThemeProfile.AQUA?28:12,style==ThemeProfile.VOID?material.outlineVariant:0));
        iconWell.addView(new MaterialSkin.Glyph(this,icon,style==ThemeProfile.VOID?accent:material.onContainer),new LinearLayout.LayoutParams(dp(24),dp(24)));
        if(playful()){int[] pop=NexusPlayful.colors(title,dark);item.setBackground(material.clickable(MaterialSkin.mix(surface,pop[0],.18f),26,0,fg));iconWell.setBackground(material.shape(pop[0],18,0));((MaterialSkin.Glyph)iconWell.getChildAt(0)).update(pop[1],false);}
        item.addView(iconWell,new LinearLayout.LayoutParams(dp(46),dp(46)));
        LinearLayout text=vertical();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMarginStart(dp(14));lp.setMarginEnd(dp(8));item.addView(text,lp);
        TextView a=label(title,16,fg);a.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));text.addView(a);
        TextView b=label(detail,13,muted);b.setPadding(0,dp(3),0,0);text.addView(b);
        item.addView(new MaterialSkin.Glyph(this,"chevron",muted),new LinearLayout.LayoutParams(dp(20),dp(20)));
        item.setContentDescription(tr(title)+", "+tr(detail));item.setOnClickListener(v->action.run());Motion.press(item);LinearLayout.LayoutParams entry=new LinearLayout.LayoutParams(-1,-2);entry.bottomMargin=dp(playful()?7:style==ThemeProfile.VOID?4:style==ThemeProfile.AQUA?5:1);parent.addView(item,entry);
    }
    private void buildMaterialInstalled(){
        LinearLayout content=materialPage("Installed apps");content.setPadding(dp(16),dp(6),dp(16),dp(12));
        startInstalledScan(content);
    }
    private void showMaterialPanel(String title,View body,String cancel,String action,Runnable onAction){
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel=vertical();panel.setBackground(material.shape(material.dialog,prefs.theme==ThemeProfile.VOID?12:28,prefs.theme==ThemeProfile.VOID?material.outlineVariant:0));panel.setPadding(dp(20),dp(18),dp(20),dp(14));
        if(prefs.theme==ThemeProfile.AQUA){View handle=new View(this);handle.setBackground(material.shape(material.outline,3,0));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(dp(36),dp(4));hp.gravity=Gravity.CENTER_HORIZONTAL;hp.bottomMargin=dp(10);panel.addView(handle,hp);}
        TextView heading=label(title,prefs.theme.titleSize(),fg);heading.setTypeface(Typeface.create("sans-serif",prefs.theme.isNew()?Typeface.BOLD:Typeface.NORMAL));heading.setPadding(0,0,0,dp(14));panel.addView(heading,new LinearLayout.LayoutParams(-1,-2));
        if(Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        ScrollView scrolling=new ScrollView(this){
            @Override protected void onMeasure(int w,int h){int max=Math.max(dp(64),(int)(getResources().getDisplayMetrics().heightPixels*(getResources().getConfiguration().fontScale>1.25f?.36f:.48f)));int mode=MeasureSpec.getMode(h),size=MeasureSpec.getSize(h);super.onMeasure(w,MeasureSpec.makeMeasureSpec(mode==MeasureSpec.UNSPECIFIED?max:Math.min(size,max),MeasureSpec.AT_MOST));}
        };
        scrolling.setClipToPadding(false);scrolling.addView(body,new ScrollView.LayoutParams(-1,-2));panel.addView(scrolling,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout footer=row();footer.setGravity(Gravity.END);footer.setPadding(0,dp(16),0,0);panel.addView(footer,new LinearLayout.LayoutParams(-1,-2));
        TextView close=label(cancel,14,accent);close.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));close.setGravity(Gravity.CENTER);close.setPadding(dp(15),dp(10),dp(15),dp(10));close.setMinimumHeight(dp(48));close.setBackground(material.textButton());close.setFocusable(true);close.setOnClickListener(v->d.dismiss());Motion.press(close);
        if(action==null){footer.addView(close);}else{
            boolean stack=getResources().getConfiguration().screenWidthDp<360||getResources().getConfiguration().fontScale>1.25f||action.length()>17;
            TextView done=button(action,true,v->{d.dismiss();if(onAction!=null)onAction.run();});
            if(stack){footer.setOrientation(LinearLayout.VERTICAL);footer.setGravity(Gravity.FILL_HORIZONTAL);footer.addView(done,new LinearLayout.LayoutParams(-1,-2));footer.addView(close,new LinearLayout.LayoutParams(-1,-2));}
            else{LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.setMarginEnd(dp(6));footer.addView(close,cp);footer.addView(done,new LinearLayout.LayoutParams(0,-2,1));}
        }
        d.setContentView(panel);Window window=d.getWindow();if(window!=null){window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setDimAmount(.42f);if(prefs.theme==ThemeProfile.AQUA)window.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);}
        d.show();trackDialog(d);if(window!=null){
            window.setLayout(Math.min(dp(480),getResources().getDisplayMetrics().widthPixels-dp(36)),-2);
            if(Build.VERSION.SDK_INT>=31&&!lowEffects()&&!"off".equals(StudioPrefs.dock(this,prefs))&&!"solid".equals(StudioPrefs.dock(this,prefs))){
                try{WindowManager wm=getSystemService(WindowManager.class);if(wm!=null&&wm.isCrossWindowBlurEnabled()){
                    window.setBackgroundDrawable(material.shape((material.dialog&0xffffff)|0xD9000000,28,material.outlineVariant));window.setBackgroundBlurRadius(dp(StudioPrefs.number(this,"blur",8,24)));panel.setBackgroundColor(Color.TRANSPARENT);}}
                catch(Exception ignored){}
            }
        }fontEngine.apply(panel,prefs.font,locale);panel.setLayoutDirection("fa".equals(locale)?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);Motion.enter(panel,dp(16));
    }

    // Backup: previews exact filtered artwork counts without scanning installed apps.
    private int[] countBackup(BackupProfiles.Profile profile){
        int[] counts=backupCounts.get(profile.id);if(counts!=null)return counts;
        int total=0,shared=0;
        for(Icon icon:all)if(profile.includes(icon.id,icon.cat)){total++;if(BackupProfiles.owners(icon.id,icon.cat).isEmpty())shared++;}
        counts=new int[]{total,shared};backupCounts.put(profile.id,counts);return counts;
    }
    private void storeBackupChoice(){
        getSharedPreferences("nexus_backuping",MODE_PRIVATE).edit().putString("profile",backupProfileId).putBoolean("png",backupPng).apply();
    }
    private void buildBackupContent(LinearLayout content){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
        content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout frame=vertical();frame.setGravity(Gravity.CENTER_HORIZONTAL);frame.setPadding(dp(steel?0:16),dp(6),dp(steel?0:16),dp(20));scroll.addView(frame,new ScrollView.LayoutParams(-1,-2));
        LinearLayout body=vertical();frame.addView(body,new LinearLayout.LayoutParams(Math.min(dp(600),getResources().getDisplayMetrics().widthPixels-dp(steel?24:32)),-2));
        if(steel){TextView h=label("Backup",23,fg);h.setTypeface(null,Typeface.BOLD);h.setPadding(dp(4),dp(6),0,dp(8));body.addView(h);}
        BackupProfiles.Profile auto=BackupProfiles.detect(Build.MANUFACTURER,Build.BRAND,Build.MODEL);
        TextView detected=label(txt.fmt("This phone: %s · %s",Build.MODEL,tr(auto.label)),13,muted);detected.setPadding(dp(4),dp(4),dp(4),dp(10));body.addView(detected);
        LinearLayout selection=backupCard();body.addView(selection,new LinearLayout.LayoutParams(-1,-2));
        TextView section=label("Phone brand",14,steel?fg:accent);section.setTypeface(null,Typeface.BOLD);selection.addView(section);
        backupProfileButton=button("Backup",false,v->chooseBackupProfile());
        LinearLayout.LayoutParams profileLp=new LinearLayout.LayoutParams(-1,-2);profileLp.topMargin=dp(9);selection.addView(backupProfileButton,profileLp);
        backupCount=label("",14,fg);backupCount.setPadding(dp(3),dp(12),dp(3),dp(4));backupCount.setLineSpacing(dp(4),1f);selection.addView(backupCount);

        LinearLayout format=backupCard();LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=dp(12);body.addView(format,fp);
        TextView fmt=label("Image format",14,steel?fg:accent);fmt.setTypeface(null,Typeface.BOLD);format.addView(fmt);
        LinearLayout variants=row();LinearLayout.LayoutParams vl=new LinearLayout.LayoutParams(-1,-2);vl.topMargin=dp(9);format.addView(variants,vl);
        backupWebpButton=button("WebP · compact",true,v->{BackupExporter.clearFinished();backupPng=false;storeBackupChoice();updateBackupView();});
        backupPngButton=button("PNG · compatible",false,v->{BackupExporter.clearFinished();backupPng=true;storeBackupChoice();updateBackupView();});
        LinearLayout.LayoutParams w=new LinearLayout.LayoutParams(0,-2,1);w.setMarginEnd(dp(6));variants.addView(backupWebpButton,w);variants.addView(backupPngButton,new LinearLayout.LayoutParams(0,-2,1));
        TextView lossless=label("Both formats are lossless. WebP keeps the original compact files; PNG works with more image tools.",12,muted);lossless.setPadding(dp(3),dp(10),dp(3),0);format.addView(lossless);
        LinearLayout progress=backupCard();LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(12);body.addView(progress,pp);
        backupStatus=label("",14,fg);backupStatus.setLineSpacing(dp(3),1);progress.addView(backupStatus,new LinearLayout.LayoutParams(-1,-2));
        backupProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);backupProgress.setProgressTintList(ColorStateList.valueOf(accent));backupProgress.setProgressBackgroundTintList(ColorStateList.valueOf(steel?0xff8e9aa4:material.outlineVariant));
        if(prefs.theme==ThemeProfile.VOID){backupProgress.setProgressDrawable(new SignalProgress(material.outlineVariant,prefs.signalRed?material.signal:accent));backupProgress.setProgressTintList(null);backupProgress.setProgressBackgroundTintList(null);}
        LinearLayout.LayoutParams pbar=new LinearLayout.LayoutParams(-1,dp(9));pbar.topMargin=dp(8);pbar.bottomMargin=dp(8);progress.addView(backupProgress,pbar);
        backupAction=button("Prepare ZIP",true,v->backupPrimaryAction());LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=dp(10);progress.addView(backupAction,ap);
        backupCancel=button("Cancel",false,v->{BackupExporter.cancel();updateBackupView();});LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(6);progress.addView(backupCancel,cp);
        TextView note=label("Exports the pack's artwork and static mappings, not your installed apps or personal data. Choose a destination with Android’s file picker. The ZIP is not an installable icon pack.",12,muted);note.setPadding(dp(4),dp(14),dp(4),0);body.addView(note);
        updateBackupView();backupHandler.removeCallbacks(backupTick);backupHandler.postDelayed(backupTick,350);
    }
    private LinearLayout backupCard(){
        LinearLayout card=vertical();card.setBackground(steel?skin.panel():material.shape(prefs.theme==ThemeProfile.VOID?bg:surface,prefs.theme==ThemeProfile.VOID?12:24,prefs.theme==ThemeProfile.VOID?material.outlineVariant:0));card.setPadding(dp(14),dp(14),dp(14),dp(14));return card;
    }
    private void chooseBackupProfile(){
        BackupExporter.Job job=BackupExporter.current();if(job!=null&&(job.busy()||job.phase==BackupExporter.Phase.READY))return;
        RadioGroup group=new RadioGroup(this);group.setOrientation(RadioGroup.VERTICAL);group.setPadding(dp(steel?10:0),dp(4),dp(steel?10:0),dp(4));
        HashMap<Integer,String> choices=new HashMap<>();ColorStateList tint=new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{accent,muted});
        for(BackupProfiles.Profile profile:BackupProfiles.profiles()){
            int[] count=countBackup(profile);RadioButton r=new RadioButton(this);r.setId(View.generateViewId());
            r.setText(txt.fmt("Backup (%s)",tr(profile.label))+" · "+formatNumber(count[0]));r.setTextColor(fg);r.setTextSize(14);r.setButtonTintList(tint);r.setMinHeight(dp(48));
            choices.put(r.getId(),profile.id);group.addView(r,new RadioGroup.LayoutParams(-1,-2));if(profile.id.equals(backupProfileId))group.check(r.getId());
        }
        showPanel("Select phone brand",group,"Cancel","Select",()->{String id=choices.get(group.getCheckedRadioButtonId());if(id!=null){BackupExporter.clearFinished();backupProfileId=id;storeBackupChoice();updateBackupView();}});
    }
    private void updateBackupView(){
        if(backupStatus==null||!"backup".equals(page))return;
        BackupExporter.Job job=BackupExporter.current();boolean locked=job!=null&&(job.busy()||job.phase==BackupExporter.Phase.READY);
        if(locked){backupProfileId=job.profile.id;backupPng=job.png;}
        BackupProfiles.Profile profile=BackupProfiles.byId(backupProfileId);int[] counts=countBackup(profile);
        setBackupText(backupProfileButton,txt.fmt("Backup (%s)",tr(profile.label)));
        int special=counts[0]-counts[1];
        setBackupText(backupCount,txt.fmt("%s included · %s excluded",formatNumber(counts[0]),formatNumber(all.size()-counts[0]))+"\n"+txt.fmt("%s shared + %s brand-specific",formatNumber(counts[1]),formatNumber(special))+(!"all".equals(profile.id)&&special==0?"\n"+tr("Shared collection only; no dedicated artwork for this profile yet."):""));
        styleBackupChoice(backupWebpButton,!backupPng);styleBackupChoice(backupPngButton,backupPng);
        for(TextView v:new TextView[]{backupProfileButton,backupWebpButton,backupPngButton}){v.setEnabled(!locked);v.setAlpha(locked?.58f:1f);}
        boolean enabled=true,cancel=false,progress=false;String action="Prepare ZIP",status="Prepare a ZIP and verify its contents before saving.";
        int total=1,done=0;
        if(job!=null){
            status=txt.diagnostic(job.status);
            switch(job.phase){
                case PREPARING:
                    action="Preparing…";enabled=false;cancel=!job.cancelled;progress=true;total=Math.max(1,job.entriesTotal);done=job.entriesDone;break;
                case READY:
                    action="Save ZIP to phone";cancel=true;progress=true;total=1;done=1;
                    status+="\n"+txt.icons(job.included,formatNumber(job.included))+" · "+String.format(Locale.US,"%.1f MB",job.fileBytes/1000000.0);break;
                case PICKING:action="Choose location…";enabled=false;progress=true;done=1;break;
                case SAVING:
                    action="Saving…";enabled=false;progress=true;total=100;done=(int)Math.min(100,100L*job.copyBytes/Math.max(1,job.fileBytes));break;
                case DONE:
                    action="Create another ZIP";status+="\n"+job.filename+"\n"+txt.icons(job.included,formatNumber(job.included))+" · "+String.format(Locale.US,"%.1f MB",job.fileBytes/1000000.0);break;
                case FAILED:action="Retry";break;
                case CANCELLED:action="Prepare ZIP";break;
            }
        }
        setBackupText(backupStatus,status);backupProgress.setVisibility(progress?View.VISIBLE:View.GONE);backupProgress.setMax(total);backupProgress.setProgress(done);
        backupProgress.setContentDescription(txt.fmt("Backup progress: %s",java.text.NumberFormat.getPercentInstance(Locale.forLanguageTag(locale)).format(done/(double)Math.max(1,total))));
        setBackupText(backupAction,action);backupAction.setEnabled(enabled);backupAction.setAlpha(enabled?1f:.58f);
        setBackupText(backupCancel,job!=null&&job.phase==BackupExporter.Phase.READY?"Discard prepared ZIP":"Cancel");backupCancel.setVisibility(cancel?View.VISIBLE:View.GONE);
    }
    private void setBackupText(TextView t,String value){String translated=tr(value);if(!translated.contentEquals(t.getText()))t.setText(translated);}
    private void styleBackupChoice(TextView view,boolean selected){
        // Only swap state drawable on a change, not on every progress tick.
        Object before=view.getTag();if(before instanceof Boolean&&((Boolean)before)==selected)return;view.setTag(selected);
        view.setBackground(steel?skin.button(selected):selected?material.filled(true):material.tonal());
        view.setTextColor(selected?onAccent:steel?fg:material.onContainer);view.setSelected(selected);
    }
    private void backupPrimaryAction(){
        BackupExporter.Job job=BackupExporter.current();
        if(job!=null&&job.phase==BackupExporter.Phase.READY){
            String filename=BackupExporter.beginPicker();if(filename==null){Toast.makeText(this,tr("Prepared ZIP unavailable"),Toast.LENGTH_SHORT).show();return;}
            Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.setType("application/zip");intent.addCategory(Intent.CATEGORY_OPENABLE);intent.putExtra(Intent.EXTRA_TITLE,filename);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            try{startActivityForResult(intent,SAVE_BACKUP);}catch(Exception e){BackupExporter.pickerCancelled();Toast.makeText(this,tr("No file picker available"),Toast.LENGTH_LONG).show();}
        }else if(job==null||!job.busy()){
            storeBackupChoice();BackupExporter.prepare(this,BackupProfiles.byId(backupProfileId),backupPng);
        }
        updateBackupView();backupHandler.removeCallbacks(backupTick);backupHandler.post(backupTick);
    }
    // 1.9.3 — feature pages use the same five theme tokens and translation engine.
    private static final String[] EXTRA={"academy","brand","identity","prism","performance","diagnostics","collections","workshop","privacy","rescue","changelog","migration","mapping","homepreview","profiles","scheduler","vault","composer","prismdemo"};
    private PrismDock prismDock;private int previousDock=-1;
    private SharedPreferences studio(){return StudioPrefs.store(this);}
    private boolean extra(String id){return Arrays.asList(EXTRA).contains(id);}
    private boolean nestedPage(){return extra(page)&&!"academy".equals(page)&&!"collections".equals(page)||"backup".equals(page)||"about".equals(page)||"appearance".equals(page);}
    private String extraTitle(String id){
        switch(id){case "prismdemo":return "Prism Demo";case "homepreview":return "Home Preview";case "profiles":return "Profile Studio";case "scheduler":return "Theme Scheduler";case "vault":return "Nexus Vault";case "composer":return "Icon Composer";case "academy":return "Nexus Academy";case "brand":return "Adaptive Brand Engine";case "identity":return "App Icon Studio";case "prism":return "Nexus Prism Engine";case "performance":return "Performance Lab";case "migration":return "Migration Center";case "mapping":return "Smart Mapping 2.0";case "diagnostics":return "Nexus Diagnostics";case "collections":return "Collections";case "workshop":return "Icon Workshop";case "privacy":return "Privacy";case "rescue":return "Nexus Rescue";case "changelog":return "What's new";default:return "Settings";}
    }
    private void addDock(){
        if(picker||legacyRoute&&!"prismdemo".equals(page)&&!"prism".equals(page))return;
        if("off".equals(StudioPrefs.dock(this,prefs))){if(!steel&&"gallery".equals(page)){TextView home=button("Home",false,v->navigate("home"));fontEngine.apply(home,prefs.font,locale);root.addView(home,0,new LinearLayout.LayoutParams(-1,-2));}return;}
        if(root.getParent() instanceof ViewGroup)((ViewGroup)root.getParent()).removeView(root);
        FrameLayout host=new FrameLayout(this);host.setBackgroundColor(bg);host.addView(root,new FrameLayout.LayoutParams(-1,-1));
        String mode=StudioPrefs.dock(this,prefs);int h=Math.max(66,Math.round(66+24*Math.max(0,getResources().getConfiguration().fontScale-1f)));
        if(grid!=null){grid.setPadding(grid.getPaddingLeft(),grid.getPaddingTop(),grid.getPaddingRight(),grid.getPaddingBottom()+dp(h+16));grid.setClipToPadding(false);}
        else {
            ScrollView scroll=trailingScroll(root);
            if(scroll!=null){scroll.setPadding(scroll.getPaddingLeft(),scroll.getPaddingTop(),scroll.getPaddingRight(),scroll.getPaddingBottom()+dp(h+16));scroll.setClipToPadding(false);}
            else root.setPadding(root.getPaddingLeft(),root.getPaddingTop(),root.getPaddingRight(),root.getPaddingBottom()+dp(h+14));
        }
        int tint=steel?skin.surface():surface;
        PrismStyle prism=PrismStyle.read(this,mode);prismDock=new PrismDock(this,root,mode,tint,accent,dp(prism.blur),dp(prism.bend),prism.tint,Motion.enabled(this));
        FrameLayout.LayoutParams fl=new FrameLayout.LayoutParams(-1,dp(h),Gravity.BOTTOM);fl.setMargins(dp(14),0,dp(14),dp(8));host.addView(prismDock,fl);
        View indicator=new View(this);indicator.setBackground(shape(MaterialSkin.mix(accent,tint,.58f),30));prismDock.addView(indicator,new FrameLayout.LayoutParams(0,-1));
        LinearLayout items=row();items.setPadding(dp(5),dp(4),dp(5),dp(4));prismDock.addView(items,new FrameLayout.LayoutParams(-1,-1));
        String[] ids={"home","gallery","collections","settings"},titles={"Home","Gallery","Collections","Settings"},glyphs={"home","grid","layers","settings"};
        int selectedDock=0;
        for(int i=0;i<ids.length;i++){String id=ids[i];boolean chosen=id.equals(page)||"settings".equals(id)&&nestedPage();if(chosen)selectedDock=i;
            LinearLayout tab=vertical();tab.setGravity(Gravity.CENTER);tab.setSelected(chosen);tab.setMinimumHeight(dp(48));tab.setPadding(dp(2),dp(4),dp(2),dp(4));tab.setBackground(shape(Color.TRANSPARENT,30));
            int c=chosen?(playful()?NexusPlayful.colors(id,dark)[1]:fg):muted;tab.addView(new MaterialSkin.Glyph(this,glyphs[i],c),new LinearLayout.LayoutParams(dp(22),dp(22)));
            TextView t=label(titles[i],11,c);t.setMaxLines(2);t.setGravity(Gravity.CENTER);if(chosen)t.setTypeface(null,Typeface.BOLD);tab.addView(t);
            tab.setContentDescription(tr(titles[i])+(chosen?", "+tr("Selected"):""));tab.setFocusable(true);tab.setClickable(true);tab.setOnClickListener(v->navigate(id));Motion.press(tab);items.addView(tab,new LinearLayout.LayoutParams(0,-1,1));
        }
        host.setLayoutDirection("fa".equals(locale)?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);fontEngine.apply(items,prefs.font,locale);setContentView(host);
        if(playful())indicator.setBackground(shape(NexusPlayful.colors(ids[selectedDock],dark)[0],30));
        final int now=selectedDock,prior=previousDock<0?now:previousDock;previousDock=now;final boolean rtl="fa".equals(locale);
        items.post(()->{if(!indicator.isAttachedToWindow())return;int width=(items.getWidth()-dp(10))/4;
            if(width<=0)return;FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(width,items.getHeight()-dp(8),Gravity.TOP|Gravity.LEFT);ip.leftMargin=dp(5);ip.topMargin=dp(4);indicator.setLayoutParams(ip);
            float from=(rtl?3-prior:prior)*width,to=(rtl?3-now:now)*width;indicator.setTranslationX(from);
            if(Motion.enabled(this)&&prior!=now)indicator.animate().translationX(to).setInterpolator(new android.view.animation.OvershootInterpolator(.6f)).setDuration(320).start();else indicator.setTranslationX(to);
        });
    }
    // Only overlay pages whose final content is scrollable; never cover fixed footer controls.
    private ScrollView trailingScroll(View v){
        if(v instanceof ScrollView)return (ScrollView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=g.getChildCount()-1;i>=0;i--){View child=g.getChildAt(i);if(child.getVisibility()==View.GONE)continue;return trailingScroll(child);}}
        return null;
    }
    private LinearLayout extraBody(LinearLayout content,String title){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=vertical();body.setPadding(dp(steel?2:16),dp(8),dp(steel?2:16),dp(20));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        if(steel){TextView t=label(title,23,fg);t.setTypeface(null,Typeface.BOLD);body.addView(t);body.addView(button("Back to settings",false,v->navigate("settings")));}
        return body;
    }
    private void paragraph(LinearLayout b,String text){TextView t=label(text,14,muted);t.setLineSpacing(dp(2),1.08f);t.setPaddingRelative(dp(4),dp(6),dp(4),dp(9));b.addView(t);}
    private void featureRow(LinearLayout b,String glyph,String title,String detail,Runnable action){
        if(steel){LinearLayout panel=vertical();panel.setBackground(skin.panel());panel.setPadding(dp(2),dp(2),dp(2),dp(2));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);b.addView(panel,p);settingRow(panel,glyph,title,detail,true,true,action);}
        else materialSettingsRow(b,glyph,title,detail,action);
    }
    private void featureSection(LinearLayout b,String title){b.addView(materialSection(title));}
    private void settingChoices(String title,String[] keys,String[] names,String current,StringAction action){
        LinearLayout body=vertical();body.setPadding(dp(8),dp(6),dp(8),dp(6));ScrollView sc=limitedScroll(.52f);LinearLayout list=vertical();sc.addView(list);body.addView(sc);
        for(int i=0;i<keys.length;i++){String key=keys[i];boolean chosen=key.equals(current);list.addView(button((chosen?"✓  ":"")+tr(names[i]),chosen,v->{if(activeDialog!=null)activeDialog.dismiss();action.accept(key);}));}
        showPanel(title,body,"Cancel",null,null);
    }
    private void featureSlider(LinearLayout b,String key,String title,int def,int max,Runnable onChange){
        TextView t=label(tr(title)+" · "+formatNumber(StudioPrefs.number(this,key,def,max)),15,fg);b.addView(t);
        SeekBar seek=new SeekBar(this);seek.setMax(max);seek.setProgress(StudioPrefs.number(this,key,def,max));seek.setContentDescription(tr(title));b.addView(seek,new LinearLayout.LayoutParams(-1,dp(48)));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int v,boolean user){t.setText(tr(title)+" · "+formatNumber(v));if(user)StudioPrefs.set(MainActivity.this,key,v);}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){onChange.run();}});
    }
    private void buildExtra(LinearLayout content){
        LinearLayout b=extraBody(content,extraTitle(page));
        switch(page){
          case "prismdemo":prismDemo(b);break;
          case "homepreview":homePreview(b);break;
          case "profiles":profilesPage(b);break;
          case "scheduler":schedulerPage(b);break;
          case "vault":vaultPage(b);break;
          case "composer":composerPage(b);break;
          case "academy":academy(b);break;
          case "brand":brandPage(b);break;
          case "identity":identityPage(b);break;
          case "prism":prismPage(b);break;
          case "performance":performancePage(b);break;
          case "migration":migrationPage(b);break;
          case "mapping":mappingPage(b);break;
          case "diagnostics":diagnosticsPage(b);break;
          case "collections":collectionsPage(b);break;
          case "workshop":workshopPage(b);break;
          case "privacy":privacyPage(b);break;
          case "rescue":rescuePage(b);break;
          case "changelog":paragraph(b,"Six theme layouts, live glass controls, searchable settings and collections.");break;
        }
    }
    private void brandPage(LinearLayout b){
        TextView device=label(Build.MANUFACTURER+" · "+Build.MODEL,21,fg);device.setTypeface(null,Typeface.BOLD);b.addView(device);
        paragraph(b,txt.fmt("Recommended theme: %s",tr(AppearancePrefs.deviceTheme().title)));
        featureRow(b,"sun","Automatic",prefs.autoTheme?"Selected":"Follow device theme and icon",()->{prefs.autoTheme=true;prefs.save(this);AdaptiveBrandEngine.select(this,prefs,"auto");recreate();});
        featureRow(b,"settings","Manual","Choose the theme and icon independently",()->{prefs.autoTheme=false;prefs.save(this);AdaptiveBrandEngine.select(this,prefs,"theme");openAppearance();});
        featureRow(b,"layers","Hybrid","Manual theme, device icon",()->{prefs.autoTheme=false;prefs.save(this);AdaptiveBrandEngine.select(this,prefs,"auto");buildUi();});
        paragraph(b,"Device identification is local. Your manual choice is retained after updates.");
    }
    private String identityModeLabel(){String m=AdaptiveBrandEngine.mode(this);switch(m){case "auto":return "Follow device";case "theme":return "Follow theme";case "pack":return "Follow icon pack";default:return m.substring(0,1).toUpperCase(Locale.ROOT)+m.substring(1);}}
    private void identityPage(LinearLayout b){
        LinearLayout preview=backupCard();preview.setGravity(Gravity.CENTER_HORIZONTAL);b.addView(preview);ImageView im=new ImageView(this);im.setImageResource(AdaptiveBrandEngine.icon(this,AdaptiveBrandEngine.target(this,prefs)));preview.addView(im,new LinearLayout.LayoutParams(dp(110),dp(110)));TextView title=label("Nexus Retro",18,fg);title.setGravity(Gravity.CENTER);preview.addView(title);
        featureRow(b,"settings","Icon mode",tr(identityModeLabel()),()->settingChoices("Icon mode",AdaptiveBrandEngine.MODES,new String[]{"Follow device","Follow theme","Follow icon pack","Original","Material You","Nexus Steel","Nexus Silk","Nexus Aqua","Nexus Void"},AdaptiveBrandEngine.mode(this),m->{if(!AdaptiveBrandEngine.select(this,prefs,m))toast("Icon change failed");buildUi();}));
        String[] ss=AdaptiveBrandEngine.STYLES; String[] names={"Original","Material You","Nexus Steel","Nexus Silk","Nexus Aqua","Nexus Void"};
        for(int i=0;i<ss.length;i+=3){LinearLayout cards=row();b.addView(cards);for(int j=i;j<Math.min(i+3,ss.length);j++){String style=ss[j],name=names[j];LinearLayout tile=vertical();tile.setGravity(Gravity.CENTER);tile.setPadding(dp(5),dp(7),dp(5),dp(7));ImageView icon=new ImageView(this);icon.setImageResource(AdaptiveBrandEngine.icon(this,style));tile.addView(icon,new LinearLayout.LayoutParams(dp(62),dp(62)));TextView text=label(name,12,fg);text.setGravity(Gravity.CENTER);tile.addView(text);tile.setClickable(true);tile.setFocusable(true);tile.setOnClickListener(v->{if(!AdaptiveBrandEngine.select(this,prefs,style))toast("Icon change failed");buildUi();});cards.addView(tile,new LinearLayout.LayoutParams(0,-2,1));}}
        paragraph(b,"Launcher updates may take a moment. Existing pinned shortcuts may need to be added again.");
        featureRow(b,"layers","Pack applied","Confirm after applying the pack in your launcher",()->{AdaptiveBrandEngine.state(this).edit().putBoolean("pack_applied",true).apply();AdaptiveBrandEngine.select(this,prefs,"pack");buildUi();});
    }
    private void prismPage(LinearLayout b){
        featureRow(b,"layers","Prism Demo","Scroll to see the lens distort the colors beneath the dock.",()->navigate("prismdemo"));
        paragraph(b,"The dock samples only this app's content. The effect is reduced on older devices and in Lite mode.");
        String md=StudioPrefs.get(this,"dock","auto");featureRow(b,"layers","Dock style",tr(md.equals("auto")?"Automatic":md.equals("liquid")?"Liquid Glass":md.equals("frost")?"Frosted Glass":md.equals("solid")?"Solid Dock":"Off"),()->settingChoices("Dock style",new String[]{"auto","liquid","frost","solid","off"},new String[]{"Automatic","Liquid Glass","Frosted Glass","Solid Dock","Off"},md,m->{StudioPrefs.set(this,"dock",m);buildUi();}));
        featureSlider(b,"blur","Blur intensity",8,24,()->buildUi());featureSlider(b,"refraction","Refraction",22,40,()->buildUi());featureSlider(b,"opacity","Glass opacity",35,65,()->buildUi());
        TextView renderer=label("Renderer",13,muted);b.addView(renderer);renderer.postDelayed(()->{if(renderer.isAttachedToWindow())renderer.setText(tr("Renderer")+" · "+tr(prismDock==null?"Off":prismDock.renderer()));},360);
        paragraph(b,"GPU liquid uses live scene pixels on Android 13+. GPU frost requires Android 12+. Older or unsupported devices use solid.");
        paragraph(b,txt.fmt("Effective dock: %s",tr(StudioPrefs.dock(this,prefs).equals("liquid")?"Liquid Glass":StudioPrefs.dock(this,prefs).equals("frost")?"Frosted Glass":StudioPrefs.dock(this,prefs).equals("solid")?"Solid Dock":"Off")));
    }
    private void performancePage(LinearLayout b){
        String perf=StudioPrefs.performance(this);featureRow(b,"settings","Performance profile",tr(perf.equals("lite")?"Lite":perf.equals("ultra")?"Ultra":perf.equals("ninja")?"Ninja":"Balanced"),()->settingChoices("Performance profile",new String[]{"lite","balanced","ultra","ninja"},new String[]{"Lite","Balanced","Ultra","Ninja"},perf,x->{StudioPrefs.set(this,"performance",x);recreate();}));
        labReadout=label("",15,fg);LinearLayout card=backupCard();card.addView(labReadout);b.addView(card);refreshLab();
        paragraph(b,"Frame rate counts frames actually rendered by Nexus. Idle screens render fewer frames; interact or scroll to sample motion.");
        featureRow(b,"layers","Startup benchmark","First content draw, including splash",()->{page="performance";recreate();});
        featureRow(b,"settings","Thermal awareness","Heavy dock effects are reduced when Android reports severe thermal pressure.",()->showMessage("Thermal awareness",thermalLabel(),"Close",null,null));
        paragraph(b,"Lite disables live blur. Ninja also reduces image cache and skips the splash and generated previews. Balanced and Ultra retain glass effects when supported.");
        featureRow(b,"sun","Night schedule",tr("schedule".equals(prefs.mode)?"Selected":"20:00 – 07:00"),()->{prefs.mode="schedule".equals(prefs.mode)?"system":"schedule";prefs.save(this);recreate();});
        featureRow(b,"layers","Clear thumbnail cache","Does not delete your icons or favorites",()->{thumbnails.evictAll();fallbackPreviews.evictAll();imageWorker.purge();if(labReadout!=null)refreshLab();toast("Cache cleared");});
    }
    private void privacyPage(LinearLayout b){
        paragraph(b,"Nexus works offline. Hiding only removes our launcher entry; Android or your launcher may still display app information.");
        boolean tested=AdaptiveBrandEngine.state(this).getBoolean("tile_tested",false),added=AdaptiveBrandEngine.state(this).getBoolean("tile_added",false);
        if(Build.VERSION.SDK_INT>=24){
            featureRow(b,"settings","Add recovery tile",tested?"Recovery tested":"Add and tap the tile before hiding",()->{
                if(Build.VERSION.SDK_INT>=33){android.app.StatusBarManager mgr=getSystemService(android.app.StatusBarManager.class);if(mgr!=null)try{mgr.requestAddTileService(new ComponentName(this,NexusRecoveryTile.class),tr("Nexus Retro"),android.graphics.drawable.Icon.createWithResource(this,R.drawable.ic_r193_nexus_original),getMainExecutor(),result->toast("Tap the Nexus tile to test recovery"));}catch(Exception e){toast("Add the Nexus tile in Quick Settings");}}
                else toast("Add the Nexus tile in Quick Settings");
            });
            featureRow(b,"layers","Launcher visibility",AdaptiveBrandEngine.hidden(this)?"Hidden":"Visible",()->{
                if(AdaptiveBrandEngine.hidden(this)){AdaptiveBrandEngine.switchTo(this,AdaptiveBrandEngine.target(this,prefs),false);buildUi();return;}
                if(!tested||!added){showMessage("Recovery required","Add and tap the tile before hiding","Close",null,null);return;}
                showMessage("Hide from launcher","Use the tested Nexus Quick Settings tile to restore the launcher icon. Some launchers may still show an app-information entry.","Cancel","Hide",()->{if(!AdaptiveBrandEngine.switchTo(this,AdaptiveBrandEngine.target(this,prefs),true))toast("Icon change failed");buildUi();});
            });
        }else paragraph(b,"Recovery requires Android 7 or later.");
    }
    private void rescuePage(LinearLayout b){
        featureRow(b,"sun","Reset appearance","Keep favorites, collections and backups",()->showMessage("Reset appearance","Restore the recommended theme and font?","Cancel","Reset to defaults",()->{AppearancePrefs a=AppearancePrefs.defaults();a.lang=prefs.lang;a.save(this);recreate();}));
        featureRow(b,"layers","Restore launcher icon","Restore original visible Nexus icon",()->{AdaptiveBrandEngine.state(this).edit().putString("mode","original").apply();AdaptiveBrandEngine.switchTo(this,"original",false);toast("Launcher icon restored");});
        featureRow(b,"settings","Safe mode","Disable effects and animations",()->{prefs.motion="off";prefs.font="system";prefs.save(this);StudioPrefs.set(this,"performance","lite");StudioPrefs.set(this,"dock","solid");recreate();});
    }
    private void academy(LinearLayout b){
        paragraph(b,"Try the demos before changing your real setup.");
        if(!AdaptiveBrandEngine.state(this).getBoolean("pack_applied",false))paragraph(b,"Tip: confirm once you apply the pack to update the Nexus launcher icon.");
        else if("auto".equals(AdaptiveBrandEngine.mode(this)))paragraph(b,"Tip: try App Icon Studio to choose a different Nexus icon.");
        featureRow(b,"layers","Quick setup","Getting your launcher, theme and icons ready",()->academyDemo("Quick setup",0));
        featureRow(b,"layers","Getting started","Apply your first icon pack",()->academyDemo("Getting started",0));
        featureRow(b,"sun","Appearance Lab","Preview the six themes",()->academyDemo("Appearance Lab",1));
        featureRow(b,"settings","Device guide",Build.BRAND+" · "+Build.MODEL,()->academyDemo("Device guide",2));
        featureRow(b,"layers","Backup & restore","How to export your collection",()->academyDemo("Backup & restore",3));
        featureRow(b,"info","Troubleshooting","Repair missing icons",()->academyDemo("Troubleshooting",4));
        featureRow(b,"grid","Icon Workshop","Create your own retro icon",()->navigate("workshop"));
        featureRow(b,"info","What's new",VERSION,()->navigate("changelog"));
    }
    private void academyDemo(String title,int type){
        LinearLayout b=vertical();b.setPadding(dp(12),dp(8),dp(12),dp(8));TextView msg=label("",15,fg);b.addView(msg);
        if(type==1){LinearLayout icons=row();icons.setGravity(Gravity.CENTER);b.addView(icons);ImageView img=new ImageView(this);icons.addView(img,new LinearLayout.LayoutParams(dp(96),dp(96)));int[] pos={0};ThemeProfile[] themes=ThemeProfile.values();Runnable update=()->{ThemeProfile t=themes[pos[0]];msg.setText(tr(t.title)+" · "+tr("Simulated preview — no system changes"));img.setImageResource(AdaptiveBrandEngine.icon(this,t.id));Motion.enter(img,dp(5));};update.run();b.addView(button("Next theme",true,v->{pos[0]=(pos[0]+1)%themes.length;update.run();}));}
        else if(type==0){LinearLayout icons=row();icons.setGravity(Gravity.CENTER);b.addView(icons);ImageView[] images=new ImageView[3];String[] before={"ic_r193_nexus_material","ic_r193_nexus_silk","ic_r193_nexus_void"},after={"ic_phone_phone_uncropped","ic_phone_camera_uncropped","ic_phone_calendar_uncropped"};
            for(int i=0;i<3;i++){images[i]=new ImageView(this);icons.addView(images[i],new LinearLayout.LayoutParams(dp(64),dp(64)));images[i].setImageResource(getResources().getIdentifier(before[i],"drawable",getPackageName()));}
            boolean[] active={false};msg.setText(tr("Simulated preview — no system changes"));b.addView(button("Toggle preview",true,v->{active[0]=!active[0];for(int i=0;i<3;i++){images[i].setImageResource(getResources().getIdentifier((active[0]?after:before)[i],"drawable",getPackageName()));Motion.enter(images[i],dp(4));}}));
        }else if(type==2){msg.setText(Build.BRAND+" · "+Build.MODEL+"\n"+tr("Choose the icon pack in your launcher settings. Launcher support varies."));}
        else if(type==3)msg.setText(tr("Choose your phone brand, select WebP or PNG, prepare the ZIP, then save it using Android's file picker."));
        else msg.setText(tr("Refresh installed apps, review exact matches and copy unmapped component names. Reapply the pack in your launcher if icons are cached."));
        showPanel(title,b,"Close",type==0||type==2?"Apply icon pack":type==1?"Appearance":type==3?"Backup":"Installed apps",()->{if(type==0||type==2)applyGuide();if(type==1)openAppearance();if(type==3)navigate("backup");if(type==4)installedApps();});
    }
    private void diagnosticsPage(LinearLayout b){
        paragraph(b,Build.MANUFACTURER+" · "+Build.MODEL+"\nAndroid "+Build.VERSION.RELEASE+" · API "+Build.VERSION.SDK_INT+"\n"+tr("Recommended theme: %s").replace("%s",tr(AppearancePrefs.deviceTheme().title)));
        featureRow(b,"grid","Coverage analyzer","Exact matches, suggestions and missing apps",()->installedApps());
        featureRow(b,"grid","Smart Fallback previews",studio().getBoolean("fallback_preview",false)?"On":"Off",()->{studio().edit().putBoolean("fallback_preview",!studio().getBoolean("fallback_preview",false)).apply();buildUi();});
        featureRow(b,"info","Copy all activities","Include exact mappings even if the launcher displays the wrong icon",()->{
            scanner.execute(()->{Scan report=scanInstalled();StringBuilder raw=new StringBuilder("Nexus Retro "+VERSION+" — all launcher activities\n");for(AppEntry a:report.entries)raw.append(a.label).append(" | ").append(a.component).append(" | ").append(a.statusLabel()).append('\n');runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())showMessage("Copy all activities",raw.toString(),"Cancel","Copy",()->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("Nexus activities",raw.toString()));toast("Report copied");});});});
        });
        featureRow(b,"layers","Integrity check","Verify mapping targets and drawable resources",()->{
            int missing=0;for(Icon i:all)if(i.res==0)missing++;for(String id:exactComponents.values())if(!byName.containsKey(id))missing++;
            for(Iterator<String> it=packages.keys();it.hasNext();)if(!byName.containsKey(packages.optString(it.next())))missing++;
            showMessage("Integrity check",tr(missing==0?"No broken mapping targets found":"Broken targets detected")+"\n"+all.size()+" · "+packages.length()+" · "+exactComponents.size()+"\n"+missing,"Close",null,null);
        });
        featureRow(b,"info","Copy diagnostics","Local report; no data is sent automatically",()->{
            String report="Nexus Retro "+VERSION+"\nDevice: "+Build.MANUFACTURER+" / "+Build.BRAND+" / "+Build.MODEL+"\nAndroid "+Build.VERSION.RELEASE+" / API "+Build.VERSION.SDK_INT+"\nTheme: "+prefs.theme.id+"\nDock: "+StudioPrefs.dock(this,prefs)+"\nIcons "+all.size()+" / packages "+packages.length()+" / activities "+exactComponents.size();
            ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("Nexus diagnostics",report));toast("Report copied");
        });
        featureRow(b,"layers","Icon repair","Review unmapped apps and reapply the pack",()->{onlyUnmapped=true;installedApps();});
    }
    private void buildSettingsStudio(LinearLayout content){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout body=vertical();body.setPadding(dp(steel?1:16),dp(4),dp(steel?1:16),dp(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        EditText filter=new EditText(this);filter.setSingleLine(true);filter.setHint(tr("Search settings"));filter.setTextColor(fg);filter.setHintTextColor(muted);filter.setPaddingRelative(dp(14),dp(9),dp(14),dp(9));filter.setBackground(steel?skin.inset():material.shape(surface,24,material.outlineVariant));body.addView(filter,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout entries=vertical();body.addView(entries);Runnable update=()->{entries.removeAllViews();String q=UiStrings.searchKey(filter.getText().toString());
            settingsGroup(entries,q,"Personalization",new String[][]{{"sun","Appearance","Theme, font, language & motion","appearance"},{"settings","Adaptive Brand Engine","Automatic device identity","brand"},{"grid","App Icon Studio","Change the Nexus launcher icon","identity"},{"layers","Nexus Prism Engine","Glass dock and visual effects","prism"},{"layers","Profile Studio","Save and restore appearance profiles","profiles"},{"sun","Theme Scheduler","Day and night theme","scheduler"}});
            settingsGroup(entries,q,"Icon pack",new String[][]{{"layers","Apply icon pack","Launcher setup guide","apply"},{"grid","Installed apps","Coverage analyzer","installed"},{"grid","Smart Mapping 2.0","Local icon choices and request reports","mapping"},{"layers","Backup","Export brand-specific ZIP","backup"},{"grid","Collections","Your own icon collections","collections"},{"sun","Icon Composer","Make a retro icon","composer"},{"grid","Home Preview","Preview your home screen","homepreview"}});
            settingsGroup(entries,q,"System",new String[][]{{"settings","Performance Lab","Speed and night schedule","performance"},{"layers","Migration Center","Move your profile to the next version","migration"},{"layers","Nexus Vault","Encrypted migration backup","vault"},{"info","Privacy","Launcher visibility and recovery","privacy"},{"info","Nexus Diagnostics","Compatibility and integrity checks","diagnostics"},{"settings","Nexus Rescue","Restore settings safely","rescue"}});
            settingsGroup(entries,q,"Support",new String[][]{{"info","Nexus Academy","Interactive guides","academy"},{"info","What's new",VERSION,"changelog"},{"info","About Nexus Retro","About the developer","about"}});
            fontEngine.apply(entries,prefs.font,locale);
        };update.run();filter.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int y,int z){}public void onTextChanged(CharSequence s,int a,int b,int c){update.run();}public void afterTextChanged(Editable e){}});
    }
    private void settingsGroup(LinearLayout b,String q,String group,String[][] list){boolean shown=false;for(String[] item:list){if(!q.isEmpty()&&!UiStrings.matches(group+" "+tr(group)+" "+item[1]+" "+tr(item[1])+" "+item[2]+" "+tr(item[2]),q))continue;if(!shown){featureSection(b,group);shown=true;}String dest=item[3];featureRow(b,item[0],item[1],item[2],()->{if("appearance".equals(dest))openAppearance();else if("apply".equals(dest))applyGuide();else navigate(dest);});}}
    private static final int IMPORT_WORKSHOP=61,SAVE_WORKSHOP=62,SAVE_COLLECTION=63;
    private Bitmap workshopSource,workshopOutput;
    private int workshopTint=0xff4b78b1,workshopCorner=72,workshopGloss=66;
    private ImageView workshopPreview;
    private File workshopFile(){return MigrationEngine.render(this);}
    private File workshopSourceFile(){return MigrationEngine.source(this);}
    private void startWorkshop(Bitmap source){
        if(source==null){toast("Could not decode icon");return;}
        if(workshopSource!=null&&workshopSource!=source&&!workshopSource.isRecycled())workshopSource.recycle();workshopSource=source;
        try(FileOutputStream out=new FileOutputStream(workshopSourceFile())){source.compress(Bitmap.CompressFormat.PNG,100,out);}catch(Exception ignored){}
        if("workshop".equals(page)||"composer".equals(page))buildUi();else navigate("composer");
    }
    private void updateWorkshop(){if(workshopPreview==null)return;Bitmap newImage=IconWorkshop.render(workshopSource,workshopCorner,workshopGloss,workshopTint);workshopPreview.setImageBitmap(newImage);workshopOutput=newImage;studio().edit().putInt("workshop_tint",workshopTint).putInt("workshop_corner",workshopCorner).putInt("workshop_gloss",workshopGloss).apply();}
    private void workshopPage(LinearLayout b){
        if(workshopSource==null&&workshopSourceFile().isFile())workshopSource=BitmapFactory.decodeFile(workshopSourceFile().getAbsolutePath());
        if(workshopSource==null)workshopSource=BitmapFactory.decodeResource(getResources(),R.drawable.ic_r193_nexus_original);
        LinearLayout preview=backupCard();preview.setGravity(Gravity.CENTER_HORIZONTAL);b.addView(preview);workshopPreview=new ImageView(this);preview.addView(workshopPreview,new LinearLayout.LayoutParams(dp(140),dp(140)));updateWorkshop();
        b.addView(button("Import image",false,v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,IMPORT_WORKSHOP);}catch(Exception e){toast("No file picker available");}}));
        int[] colors={0xff356cb0,0xffbf4a4a,0xff339760,0xff8964bb,0xff353535,0xffcc9236};LinearLayout rail=row();b.addView(rail);
        for(int color:colors){View swatch=new View(this);swatch.setBackground(shape(color,18));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);lp.setMargins(dp(2),dp(6),dp(2),dp(6));rail.addView(swatch,lp);swatch.setContentDescription(Integer.toHexString(color));swatch.setFocusable(true);swatch.setOnClickListener(v->{workshopTint=color;updateWorkshop();});}
        workshopControl(b,"Corner radius",workshopCorner,x->{workshopCorner=x;updateWorkshop();});workshopControl(b,"Gloss",workshopGloss,x->{workshopGloss=x;updateWorkshop();});
        b.addView(button("Export PNG",true,v->{if(workshopOutput==null)return;try(FileOutputStream out=new FileOutputStream(workshopFile())){workshopOutput.compress(Bitmap.CompressFormat.PNG,100,out);Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("image/png").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Nexus_Retro_Custom.png");startActivityForResult(i,SAVE_WORKSHOP);}catch(Exception e){toast("Export failed");}}));
        paragraph(b,"Use PNG export or your launcher's manual icon picker. Generated previews do not modify the packaged catalog.");
    }
    private interface IntChange{void set(int n);}
    private void workshopControl(LinearLayout b,String title,int first,IntChange change){
        TextView t=label(title,15,fg);b.addView(t);SeekBar seek=new SeekBar(this);seek.setMax(100);seek.setProgress(first);seek.setContentDescription(tr(title));b.addView(seek,new LinearLayout.LayoutParams(-1,dp(48)));seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int i,boolean user){if(user){change.set(i);t.setText(tr(title)+" · "+formatNumber(i));}}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
    }
    private JSONObject collections(){try{return new JSONObject(studio().getString("collections","{}"));}catch(Exception e){return new JSONObject();}}
    private void storeCollections(JSONObject o){studio().edit().putString("collections",o.toString()).apply();}
    private void createCollection(Icon add){
        EditText name=new EditText(this);name.setSingleLine(true);name.setHint(tr("Collection name"));name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(48)});
        AlertDialog d=new AlertDialog.Builder(this).setTitle(tr("New collection")).setView(name).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Create"),(dialog,w)->{
            String n=name.getText().toString().trim();if(n.isEmpty())return;JSONObject o=collections();try{JSONArray a=o.optJSONArray(n);if(a==null)a=new JSONArray();if(add!=null&&!hasId(a,add.id))a.put(add.id);o.put(n,a);storeCollections(o);if("collections".equals(page))buildUi();toast("Collection saved");}catch(Exception ignored){}
        }).create();d.show();trackDialog(d);fontEngine.apply(d.getWindow().getDecorView(),prefs.font,locale);
    }
    private boolean hasId(JSONArray a,String id){for(int i=0;i<a.length();i++)if(id.equals(a.optString(i)))return true;return false;}
    private void addToCollection(Icon icon){
        JSONObject o=collections();ArrayList<String> names=new ArrayList<>();for(Iterator<String> it=o.keys();it.hasNext();)names.add(it.next());Collections.sort(names);names.add(tr("New collection"));
        AlertDialog d=new AlertDialog.Builder(this).setTitle(tr("Add to collection")).setItems(names.toArray(new String[0]),(dialog,w)->{if(w==names.size()-1){createCollection(icon);return;}try{JSONArray a=o.optJSONArray(names.get(w));if(!hasId(a,icon.id))a.put(icon.id);storeCollections(o);toast("Collection saved");}catch(Exception ignored){}}).setNegativeButton(tr("Cancel"),null).create();d.show();trackDialog(d);fontEngine.apply(d.getWindow().getDecorView(),prefs.font,locale);
    }
    private void collectionsPage(LinearLayout b){
        b.addView(button("New collection",true,v->createCollection(null)));
        JSONObject o=collections();ArrayList<String> names=new ArrayList<>();for(Iterator<String> it=o.keys();it.hasNext();)names.add(it.next());Collections.sort(names);
        if(names.isEmpty())paragraph(b,"Open any gallery icon and add it to a collection.");
        for(String name:names){JSONArray a=o.optJSONArray(name);if(a==null)continue;featureRow(b,"grid",name,txt.icons(a.length(),formatNumber(a.length())),()->collectionDetails(name));}
        featureRow(b,"layers","Favorites",txt.icons(favorites.size(),formatNumber(favorites.size())),()->{category=CategoryGroups.FAVORITES;query="";galleryPosition=0;navigate("gallery");});
    }
    private void collectionDetails(String name){
        JSONObject o=collections();JSONArray a=o.optJSONArray(name);if(a==null)return;
        LinearLayout body=vertical();body.setPadding(dp(9),dp(8),dp(9),dp(8));
        if(a.length()==0)paragraph(body,"Open any gallery icon and add it to a collection.");
        ScrollView scroll=limitedScroll(.45f);LinearLayout items=vertical();scroll.addView(items);body.addView(scroll);
        for(int i=0;i<a.length();i++){String id=a.optString(i);Icon entry=byName.get(id);if(entry==null)continue;LinearLayout r=row();ImageView im=new ImageView(this);im.setImageResource(entry.res);r.addView(im,new LinearLayout.LayoutParams(dp(36),dp(36)));TextView t=label(iconName(entry),14,fg);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));r.addView(button("Remove",false,v->{try{JSONArray next=new JSONArray();for(int k=0;k<a.length();k++)if(!id.equals(a.optString(k)))next.put(a.optString(k));o.put(name,next);storeCollections(o);if(activeDialog!=null)activeDialog.dismiss();collectionDetails(name);}catch(Exception ignored){}}));items.addView(r);}
        body.addView(button("Delete collection",false,v->{if(activeDialog!=null)activeDialog.dismiss();showMessage("Delete collection","Only the collection is removed. Original icons are preserved.","Cancel","Delete collection",()->{o.remove(name);storeCollections(o);buildUi();});}));
        showPanel(name,body,"Close","Export ZIP",()->{studio().edit().putString("pending_collection",name).apply();Intent in=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Nexus_Collection.zip");try{startActivityForResult(in,SAVE_COLLECTION);}catch(Exception e){toast("No file picker available");}});
    }
    private void exportCollection(android.net.Uri uri){
        String name=studio().getString("pending_collection","");JSONArray arr=collections().optJSONArray(name);if(arr==null)return;ArrayList<Icon> entries=new ArrayList<>();for(int i=0;i<arr.length();i++){Icon x=byName.get(arr.optString(i));if(x!=null)entries.add(x);}
        scanner.execute(()->{try(OutputStream raw=getContentResolver().openOutputStream(uri);java.util.zip.ZipOutputStream zip=new java.util.zip.ZipOutputStream(raw)){for(Icon i:entries){zip.putNextEntry(new java.util.zip.ZipEntry("icons/"+i.id+".png"));Bitmap bm=BitmapFactory.decodeResource(getResources(),i.res);if(bm==null)throw new IOException("Missing icon");try{if(!bm.compress(Bitmap.CompressFormat.PNG,100,zip))throw new IOException("Encoding failed");}finally{bm.recycle();}zip.closeEntry();}runOnUiThread(()->toast("ZIP exported"));}catch(Exception e){runOnUiThread(()->toast("Export failed"));}});
    }

    // Java Finale dashboard and release-specific utilities.
    private void copyText(String title,String value){
        android.content.ClipboardManager c=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        if(c==null){toast("Clipboard unavailable");return;}c.setPrimaryClip(android.content.ClipData.newPlainText(title,value));toast("Report copied");
    }
    private void openGallery(String which){category=which;query="";galleryPosition=0;navigate("gallery");}
    private void homePair(LinearLayout b,String a,boolean primary,Runnable action,String second,Runnable next){
        LinearLayout row=getResources().getConfiguration().screenWidthDp<340||getResources().getConfiguration().fontScale>1.3f?vertical():row();
        boolean stack=row.getOrientation()==LinearLayout.VERTICAL;
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(8);b.addView(row,rp);
        TextView x=button(a,primary,v->action.run()),y=button(second,false,v->next.run());
        LinearLayout.LayoutParams one=new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1);if(stack)one.bottomMargin=dp(6);else one.setMarginEnd(dp(6));
        row.addView(x,one);row.addView(y,new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1));
    }
    private void buildHome(LinearLayout content){
        LinearLayout body=extraBody(content,"Nexus Retro Icons");
        LinearLayout hero=backupCard();hero.setPadding(dp(18),dp(15),dp(18),dp(15));
        if(!steel){hero.setBackground(prefs.theme==ThemeProfile.AQUA?aquaHero():material.shape(prefs.theme==ThemeProfile.VOID?Color.TRANSPARENT:material.container,prefs.theme==ThemeProfile.SILK?16:26, prefs.theme==ThemeProfile.VOID?material.outlineVariant:0));}
        if(playful())hero.setBackground(NexusPlayful.hero(this,dark));
        int heroFg=playful()?NexusPlayful.heroInk(dark):steel?fg:prefs.theme==ThemeProfile.VOID?fg:prefs.theme==ThemeProfile.AQUA?fg:material.onContainer;
        LinearLayout lead=row();ImageView logo=new ImageView(this);logo.setImageResource(AdaptiveBrandEngine.icon(this,AdaptiveBrandEngine.target(this,prefs)));lead.addView(logo,new LinearLayout.LayoutParams(dp(54),dp(54)));
        LinearLayout name=vertical();LinearLayout.LayoutParams nl=new LinearLayout.LayoutParams(0,-2,1);nl.setMarginStart(dp(12));lead.addView(name,nl);
        TextView title=label(playful()?"Nexus Retro Icons":isComposeBuild()?"Renaissance":"Renaissance Bridge",23,heroFg);title.setTypeface(null,Typeface.BOLD);name.addView(title);
        TextView v=label(VERSION+" · "+tr("Nexus Studio"),13,heroFg);name.addView(v);hero.addView(lead);
        TextView total=label(formatNumber(all.size()),43,heroFg);total.setTypeface(null,Typeface.BOLD);total.setPadding(0,dp(11),0,0);hero.addView(total);
        TextView caption=label("Icons in library",14,heroFg);hero.addView(caption);
        if(cachedScan==null){TextView c=label("Scan installed apps to check coverage.",13,heroFg);c.setPadding(0,dp(8),0,0);hero.addView(c);}
        else{TextView c=label(txt.fmt("%s mapped · %s suggested · %s missing",formatNumber(cachedScan.mapped),formatNumber(cachedScan.suggested),formatNumber(cachedScan.missing())),13,heroFg);c.setPadding(0,dp(8),0,0);hero.addView(c);}
        if(playful())addPlayfulRail(hero);
        body.addView(hero);homePair(body,"Apply pack",true,()->applyGuide(),"Scan apps",()->installedApps());
        featureSection(body,"Icon pack");
        homePair(body,"Gallery",false,()->openGallery(CategoryGroups.ALL),"What's new",()->openGallery(CategoryGroups.NEW));
        homePair(body,"Favorites",false,()->openGallery(CategoryGroups.FAVORITES),"Collections",()->navigate("collections"));
        featureSection(body,"Studio");
        featureRow(body,"grid","Icon Composer","Create your own retro icon",()->navigate("composer"));
        featureRow(body,"grid","Home Preview","Preview your home screen",()->navigate("homepreview"));
        featureRow(body,"layers","Backup","Export brand-specific ZIP",()->navigate("backup"));
        featureRow(body,"layers","Migration Center","Move your profile to the next version",()->navigate("migration"));
        featureRow(body,"info","Nexus Academy","Interactive guides",()->navigate("academy"));
        featureRow(body,"settings","Settings","Appearance, performance and diagnostics",()->navigate("settings"));
    }
    private void addPlayfulRail(LinearLayout hero){
        LinearLayout tiles=row();tiles.setPadding(0,dp(14),0,dp(2));hero.addView(tiles);
        String[] art={"ic_phone_phone_uncropped","ic_phone_camera_uncropped","ic_phone_messages_uncropped","ic_phone_app_store_uncropped"};
        for(int i=0;i<art.length;i++){Icon candidate=byName.get(art[i]);if(candidate==null&&!all.isEmpty())candidate=all.get(Math.min(all.size()-1,i*18));if(candidate==null)continue;final Icon icon=candidate;
            FrameLayout tile=new FrameLayout(this);int[] pop=NexusPlayful.colors(art[i],dark);tile.setBackground(shape(pop[0],22));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(66),1);lp.setMarginStart(dp(3));lp.setMarginEnd(dp(3));tiles.addView(tile,lp);
            ImageView image=new ImageView(this);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(dp(49),dp(49),Gravity.CENTER);tile.addView(image,ip);bindThumbnail(image,icon.res);
            tile.setContentDescription(iconName(icon));tile.setFocusable(true);tile.setClickable(true);tile.setOnClickListener(v->showIcon(icon));Motion.press(tile);
            if(!lowEffects()&&Motion.enabled(this)){tile.setTranslationY(dp(8));tile.setAlpha(.7f);tile.animate().alpha(1).translationY(0).setStartDelay(i*50).setInterpolator(new android.view.animation.OvershootInterpolator(1.05f)).setDuration(440).start();}
        }
    }
    private void addMappingBanner(LinearLayout body){
        if(mappingComponent.isEmpty())return;
        LinearLayout card=backupCard();TextView t=label(tr("Choose local icon")+" · "+mappingLabel,15,fg);t.setMaxLines(2);card.addView(t);
        card.addView(button("Cancel",false,v->{mappingComponent="";mappingLabel="";navigate("installed");}));body.addView(card);
    }
    private void showVariants(Icon i){
        List<Icon> choices=variants.get(variantKey(i));if(choices==null||choices.size()<2)return;
        LinearLayout box=vertical();for(Icon option:choices){LinearLayout item=row();ImageView im=new ImageView(this);im.setImageResource(option.res);item.addView(im,new LinearLayout.LayoutParams(dp(48),dp(48)));TextView t=button(iconName(option),option.id.equals(i.id),v->{if(activeDialog!=null)activeDialog.dismiss();showIcon(option);});item.addView(t,new LinearLayout.LayoutParams(0,-2,1));box.addView(item);}
        showPanel("Icon variants",box,"Close",null,null);
    }
    private void mappingPage(LinearLayout b){
        featureRow(b,"layers","Export mapping bundle","Saved local mappings",()->doc(MAP_EXPORT,"application/json","Nexus_Mappings.json"));
        featureRow(b,"layers","Import mapping bundle","Local icon choices and request reports",()->doc(MAP_IMPORT,"application/json",null));
        if(studio().contains("mapping_undo"))featureRow(b,"layers","Undo mapping import","Restore previous mappings",()->showMessage("Undo mapping import","Restore previous mappings","Cancel","Restore",()->{manualMappings=MigrationEngine.obj(studio().getString("mapping_undo","{}"));studio().edit().putString("manual_mappings",manualMappings.toString()).remove("mapping_undo").apply();cachedScan=null;buildUi();}));
        paragraph(b,"Exact component matches remain separate from package, label and local icon suggestions.");
        featureRow(b,"grid","Missing Icon Radar","Scan visible launcher activities",()->{onlyUnmapped=true;installedApps();});
        featureRow(b,"layers","Icon Request Center","Copy a report with missing component names",()->{
            scanner.execute(()->{try{Scan result=scanInstalled();runOnUiThread(()->{if(!isDestroyed()&&"mapping".equals(page))reviewReport(result);});}catch(Exception e){runOnUiThread(()->toast("Could not list installed apps."));}});
        });
        featureRow(b,"grid","Hide repeated variants",studio().getBoolean("hide_duplicates",false)?"On":"Off",()->{studio().edit().putBoolean("hide_duplicates",!studio().getBoolean("hide_duplicates",false)).apply();buildUi();});
        paragraph(b,"Groups variants by catalog stem when browsing. Search, favorites and new icons still show all artwork.");
        featureRow(b,"layers","Saved local mappings",formatNumber(manualMappings.length()),()->{
            StringBuilder report=new StringBuilder("Nexus Retro "+VERSION+" — local component suggestions\n");
            for(Iterator<String> it=manualMappings.keys();it.hasNext();){String c=it.next();report.append(c).append(" | ").append(manualMappings.optString(c)).append('\n');}
            showMessage("Saved local mappings",report.toString(),"Close","Copy",()->copyText("Nexus local mappings",report.toString()));
        });
        paragraph(b,"Local mappings and label matches are suggestions. They do not modify the packaged appfilter or force changes in another launcher.");
    }
    private void startLab(){
        if(labReadout==null||!"performance".equals(page))return;
        if(lab==null){lab=new PerformanceLab(this);lab.start(labHandler);}
        labHandler.removeCallbacks(labTick);labHandler.postDelayed(labTick,1200);
    }
    private void stopLab(){labHandler.removeCallbacks(labTick);if(lab!=null){lab.stop();lab=null;}}
    private String thermalLabel(){
        int t=PerformanceLab.thermal(this);
        String[] statuses={"Normal","Light","Moderate","Severe","Critical","Emergency","Shutdown"};
        return t>=0&&t<statuses.length?tr(statuses[t]):tr("Unavailable");
    }
    private String mb(long bytes){return String.format(Locale.forLanguageTag(locale),"%.1f MiB",bytes/1048576d);}
    private void refreshLab(){
        if(labReadout==null)return;Runtime rt=Runtime.getRuntime();String result=tr("Java heap")+" · "+mb(rt.totalMemory()-rt.freeMemory())+" / "+mb(rt.maxMemory())+"\n"+tr("Image cache")+" · "+mb(thumbnails.size()+fallbackPreviews.size())+"\n"+tr("Startup time")+" · "+(startupMs==0?"—":formatNumber((int)startupMs)+" ms")+"\n"+tr("Thermal status")+" · "+thermalLabel();
        if(lab!=null){PerformanceLab.Sample s=lab.sample();result+="\n"+tr("Display refresh rate")+" · "+String.format(Locale.forLanguageTag(locale),"%.0f Hz",lab.refresh())+"\n"+tr("Rendered frames / s")+" · "+(Build.VERSION.SDK_INT<24?"—":String.format(Locale.forLanguageTag(locale),"%.1f",s.fps))+"\n"+tr("Average frame time")+" · "+(s.frames==0?"—":String.format(Locale.forLanguageTag(locale),"%.1f ms",s.ms))+"\n"+tr("Frames over budget")+" · "+formatNumber((int)s.slow)+" / "+formatNumber((int)s.frames);}
        labReadout.setText(result);
    }
    private void loadWorkshopSettings(){
        // Migrate old cache files once, without deleting a user's existing draft.
        for(File dest:new File[]{workshopSourceFile(),workshopFile()}){File old=new File(getCacheDir(),dest.getName());if(!dest.isFile()&&old.isFile())try(InputStream in=new FileInputStream(old);OutputStream out=new FileOutputStream(dest)){BackupArchive.transfer(in,out);}catch(Exception ignored){}}
        workshopTint=studio().getInt("workshop_tint",0xff4b78b1);workshopCorner=StudioPrefs.number(this,"workshop_corner",72,100);workshopGloss=StudioPrefs.number(this,"workshop_gloss",66,100);
    }
    private void migrationPage(LinearLayout b){
        paragraph(b,"Export a portable profile for Java Finale and a future Compose version. Includes appearance, language, favorites, collections, local mappings, workshop draft and custom font when present.");
        paragraph(b,"Launcher visibility and recovery state are excluded. Exported files are not encrypted; keep them somewhere safe.");
        b.addView(button("Export migration ZIP",true,v->pickMigration(EXPORT_MIGRATION)));
        b.addView(button("Import migration ZIP",false,v->pickMigration(IMPORT_MIGRATION)));
        if(migrationBusy)paragraph(b,"Working…");
    }
    private void pickMigration(int request){
        if(migrationBusy)return;Intent in=new Intent(request==EXPORT_MIGRATION?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE);
        if(request==EXPORT_MIGRATION)in.putExtra(Intent.EXTRA_TITLE,"Nexus_Renaissance_Migration.zip");
        try{startActivityForResult(in,request);}catch(Exception e){toast("No file picker available");}
    }
    private void migrationResult(int request,android.net.Uri uri){
        if(migrationBusy)return;migrationBusy=true;Set<String> valid=new HashSet<>(byName.keySet());
        migrationWorker.execute(()->{try{
            if(request==EXPORT_MIGRATION){MigrationEngine.export(this,uri);runOnUiThread(()->{migrationBusy=false;if(!isDestroyed())toast("Migration archive exported");});}
            else{MigrationEngine.Import x=MigrationEngine.parse(this,uri,valid);runOnUiThread(()->{migrationBusy=false;if(isDestroyed())return;String details=tr("Restore appearance, favorites, collections and local mappings from this archive? Current profile will be replaced.")+"\n"+tr("Favorites")+" · "+formatNumber(x.favorites.size())+"\n"+tr("Collections")+" · "+formatNumber(x.collections.length())+"\n"+tr("Saved local mappings")+" · "+formatNumber(x.mappings.length());
                showMessage("Restore migration profile",details,"Cancel","Restore",()->applyMigration(x));});}
        }catch(Exception e){runOnUiThread(()->{migrationBusy=false;if(!isDestroyed())toast("Invalid migration archive");});}});
    }
    private void applyMigration(MigrationEngine.Import x){
        if(migrationBusy)return;migrationBusy=true;
        migrationWorker.execute(()->{try{MigrationEngine.apply(this,x);runOnUiThread(()->{migrationBusy=false;if(isDestroyed())return;toast("Migration profile restored");page="home";
            if(Build.VERSION.SDK_INT>=33){android.app.LocaleManager lm=getSystemService(android.app.LocaleManager.class);if(lm!=null)lm.setApplicationLocales("system".equals(x.appearance.lang)?android.os.LocaleList.getEmptyLocaleList():android.os.LocaleList.forLanguageTags(x.appearance.lang));}recreate();});}
        catch(Exception e){runOnUiThread(()->{migrationBusy=false;if(!isDestroyed())toast("Restore failed");});}});
    }

    private boolean isComposeBuild(){try{Class.forName("io.nexus.retroicons.RenaissanceActivity");return true;}catch(ClassNotFoundException e){return false;}}
    private void showJavaEra(){
        LinearLayout body=vertical();body.setGravity(Gravity.CENTER_HORIZONTAL);body.setPadding(dp(12),dp(10),dp(12),dp(8));
        JavaEraView art=new JavaEraView(this);body.addView(art,new LinearLayout.LayoutParams(-1,dp(210)));
        TextView text=label("From 400 icons to Nexus Studio.",16,fg);text.setGravity(Gravity.CENTER);text.setTypeface(null,Typeface.BOLD);body.addView(text);
        TextView end=label("Every ending is a new beginning.",14,muted);end.setGravity(Gravity.CENTER);body.addView(end);
        TextView next=label("Renaissance · Kotlin + Compose",13,muted);next.setGravity(Gravity.CENTER);body.addView(next);
        TextView name=label("Made by Kiyarash Farhid",13,muted);name.setGravity(Gravity.CENTER);body.addView(name);
        showPanel("The Java Era",body,"Close",null,null);
    }

    // Renaissance tools. All files are opened with Android's document picker.
    private static final int PREVIEW_WALL=81,MAP_EXPORT=82,MAP_IMPORT=83,VAULT_EXPORT=84,VAULT_IMPORT=85,WEBP_EXPORT=86;
    private void doc(int code,String mime,String name){
        Intent i=new Intent(name==null?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_CREATE_DOCUMENT).setType(mime).addCategory(Intent.CATEGORY_OPENABLE);
        if(name!=null)i.putExtra(Intent.EXTRA_TITLE,name);
        try{startActivityForResult(i,code);}catch(Exception e){toast("No file picker available");}
    }
    private File previewWall(){return new File(getFilesDir(),"home-preview.png");}
    private void homePreview(LinearLayout b){
        paragraph(b,"Preview only. Your actual launcher is not changed.");
        LinearLayout phone=vertical();phone.setPadding(dp(8),dp(10),dp(8),dp(10));phone.setBackground(shape(0xff283a53,24));
        if(previewWall().isFile()){android.graphics.drawable.Drawable wall=android.graphics.drawable.Drawable.createFromPath(previewWall().getAbsolutePath());if(wall!=null)phone.setBackground(wall);}
        phone.setClipToOutline(true);b.addView(phone,new LinearLayout.LayoutParams(-1,-2));
        int cols=3+StudioPrefs.number(this,"preview_columns",1,3),size=Math.min(40+StudioPrefs.number(this,"preview_size",8,24),(getResources().getConfiguration().screenWidthDp-75)/cols-4);
        ArrayList<Icon> picked=new ArrayList<>();for(Icon i:all)if(favorites.contains(i.id))picked.add(i);
        for(Icon i:all)if(picked.size()<cols*4&&!picked.contains(i)&&i.id.matches(".*(phone|camera|calendar|mail|music|maps|chrome|settings|photo|clock|message|weather).*"))picked.add(i);
        for(Icon i:all)if(picked.size()<cols*4&&!picked.contains(i))picked.add(i);
        for(int r=0;r<4;r++){LinearLayout rail=row();rail.setPadding(0,dp(9),0,dp(9));phone.addView(rail);for(int c=0;c<cols;c++){int n=r*cols+c;if(n>=picked.size())break;Icon icon=picked.get(n);LinearLayout item=vertical();item.setGravity(Gravity.CENTER);rail.addView(item,new LinearLayout.LayoutParams(0,-2,1));ImageView pic=new ImageView(this);item.addView(pic,new LinearLayout.LayoutParams(dp(Math.max(24,size)),dp(Math.max(24,size))));bindThumbnail(pic,icon.res);TextView t=label(iconName(icon),10,Color.WHITE);t.setMaxLines(1);t.setShadowLayer(dp(2),0,dp(1),Color.BLACK);item.addView(t);}}
        b.addView(button("Choose wallpaper",true,v->doc(PREVIEW_WALL,"image/*",null)));
        b.addView(button("Reset wallpaper",false,v->{previewWall().delete();buildUi();}));
        featureSlider(b,"preview_columns","Grid columns (3 + value)",1,3,()->buildUi());featureSlider(b,"preview_size","Icon size",8,24,()->buildUi());
    }
    private JSONObject localProfiles(){return MigrationEngine.obj(studio().getString("saved_profiles","{}"));}
    private JSONObject profileSnapshot()throws Exception{JSONObject p=new JSONObject();p.put("appearance",AppearancePrefs.load(this).json());p.put("studio",StudioPrefs.exportProfile(this));return p;}
    private void historyCheckpoint(){try{JSONArray a=new JSONArray(studio().getString("profile_history","[]"));JSONArray next=new JSONArray().put(profileSnapshot());for(int i=0;i<Math.min(11,a.length());i++)next.put(a.get(i));StudioPrefs.set(this,"profile_history",next.toString());}catch(Exception ignored){}}
    private void restoreLocal(JSONObject p){
        try{AppearancePrefs a=AppearancePrefs.parse(p.getJSONObject("appearance"));JSONObject s=p.getJSONObject("studio");historyCheckpoint();a.save(this);StudioPrefs.importProfile(this,s);studio().edit().putBoolean("theme_schedule",false).apply();
            if(Build.VERSION.SDK_INT>=33){android.app.LocaleManager m=getSystemService(android.app.LocaleManager.class);if(m!=null)m.setApplicationLocales("system".equals(a.lang)?android.os.LocaleList.getEmptyLocaleList():android.os.LocaleList.forLanguageTags(a.lang));}recreate();
        }catch(Exception e){toast("Restore failed");}
    }
    private void profilesPage(LinearLayout b){
        paragraph(b,"Save appearance and glass settings. Restoring a profile pauses the theme schedule.");
        b.addView(button("Save current profile",true,v->{EditText e=new EditText(this);e.setSingleLine(true);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(48)});e.setHint(tr("Profile name"));showPanel("Save current profile",e,"Cancel","Save",()->{String name=e.getText().toString().trim();if(name.isEmpty()){toast("Profile name");return;}try{JSONObject p=localProfiles();if(p.length()>=24&&!p.has(name)){toast("Profile limit reached");return;}if(p.has(name)){toast("Name already used");return;}p.put(name,profileSnapshot());StudioPrefs.set(this,"saved_profiles",p.toString());buildUi();}catch(Exception ex){toast("Export failed");}});}));
        JSONObject p=localProfiles();for(Iterator<String> it=p.keys();it.hasNext();){String name=it.next();JSONObject data=p.optJSONObject(name);if(data==null)continue;featureRow(b,"layers",name,"Restore or delete",()->{LinearLayout panel=vertical();panel.addView(button("Restore",true,v->{if(activeDialog!=null)activeDialog.dismiss();showMessage("Restore",name,"Cancel","Restore",()->restoreLocal(data));}));panel.addView(button("Delete",false,v->{if(activeDialog!=null)activeDialog.dismiss();showMessage("Delete",name,"Cancel","Delete",()->{JSONObject current=localProfiles();current.remove(name);StudioPrefs.set(this,"saved_profiles",current.toString());buildUi();});}));showPanel(name,panel,"Close",null,null);});}
        if(p.length()==0)paragraph(b,"No saved profiles yet");featureSection(b,"Appearance timeline");
        try{JSONArray a=new JSONArray(studio().getString("profile_history","[]"));if(a.length()==0)paragraph(b,"Restoring a profile adds a checkpoint here.");for(int i=0;i<a.length();i++){JSONObject data=a.getJSONObject(i);String theme=data.getJSONObject("appearance").optString("theme");String title=tr(ThemeProfile.from(theme,ThemeProfile.MATERIAL).title)+" · "+formatNumber(i+1);featureRow(b,"layers",title,"Restore previous appearance",()->showMessage("Restore",title,"Cancel","Restore",()->restoreLocal(data)));}}catch(Exception ignored){}
    }
    private void schedulerPage(LinearLayout b){
        paragraph(b,"Day: 07:00–20:00. Night: 20:00–07:00. Updates on opening or returning to Nexus.");
        boolean en=studio().getBoolean("theme_schedule",false);
        featureRow(b,"sun","Theme Scheduler",en?"On":"Off",()->{studio().edit().putBoolean("theme_schedule",!en).apply();if(ThemeScheduler.apply(this))recreate();else buildUi();});
        String[] ids=new String[ThemeProfile.values().length],names=new String[ids.length];for(int i=0;i<ids.length;i++){ids[i]=ThemeProfile.values()[i].id;names[i]=ThemeProfile.values()[i].title;}
        for(String key:new String[]{"day_theme","night_theme"}){String title=key.startsWith("day")?"Day theme":"Night theme";String value=StudioPrefs.get(this,key,key.startsWith("day")?"nexus":"void");featureRow(b,"sun",title,ThemeProfile.from(value,ThemeProfile.NEXUS).title,()->settingChoices(title,ids,names,value,x->{StudioPrefs.set(this,key,x);if(ThemeScheduler.apply(this))recreate();else buildUi();}));}
    }
    private void vaultPage(LinearLayout b){
        paragraph(b,"Encrypt a migration archive with your password. Nexus cannot recover a lost password.");
        if(Build.VERSION.SDK_INT<26){paragraph(b,"Vault requires Android 8 or later.");return;}
        b.addView(button("Create encrypted backup",true,v->doc(VAULT_EXPORT,"application/octet-stream","Nexus_Retro.nxvault")));
        b.addView(button("Restore encrypted backup",false,v->doc(VAULT_IMPORT,"*/*",null)));
    }
    private void vaultPassword(int code,android.net.Uri uri){
        if(Build.VERSION.SDK_INT<26||migrationBusy)return;
        EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);e.setHint(tr("Password (8+ characters)"));
        showPanel("Nexus Vault",e,"Cancel",code==VAULT_EXPORT?"Export":"Restore",()->{char[] chars=new char[e.length()];e.getText().getChars(0,e.length(),chars,0);e.setText("");if(chars.length<8){Arrays.fill(chars,'\0');toast("Use at least 8 characters");return;}migrationBusy=true;Set<String> ids=new HashSet<>(byName.keySet());migrationWorker.execute(()->{
            byte[] plain=null;try{
                if(code==VAULT_EXPORT){ByteArrayOutputStream raw=new ByteArrayOutputStream();MigrationArchive.write(raw,MigrationEngine.data(this));plain=raw.toByteArray();byte[] sealed=VaultCodec.seal(plain,chars);try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(sealed);}runOnUiThread(()->{migrationBusy=false;if(!isDestroyed())toast("Encrypted backup saved");});}
                else {plain=VaultCodec.open(readUri(uri,VaultCodec.LIMIT+48),chars);MigrationEngine.Import x=MigrationEngine.parse(this,MigrationArchive.read(new ByteArrayInputStream(plain)),ids);runOnUiThread(()->{migrationBusy=false;if(!isDestroyed())showMessage("Restore migration profile",tr("This replaces the current profile.")+"\n"+tr("Favorites")+": "+x.favorites.size()+" · "+tr("Collections")+": "+x.collections.length(),"Cancel","Restore",()->applyMigration(x));});}
            }catch(Exception ex){runOnUiThread(()->{migrationBusy=false;if(!isDestroyed())toast("Vault failed: check password or file");});}finally{Arrays.fill(chars,'\0');if(plain!=null)Arrays.fill(plain,(byte)0);}
        });});
    }
    private void composerPage(LinearLayout b){
        workshopPage(b);
        b.addView(button("Export WebP",false,v->doc(WEBP_EXPORT,"image/webp","Nexus_Retro_Custom.webp")));
    }
    private void mappingBundleResult(int code,android.net.Uri uri)throws Exception{
        if(code==MAP_EXPORT){JSONObject root=new JSONObject();root.put("schema",1);root.put("format","nexus-local-mappings");root.put("mappings",manualMappings);try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(root.toString(2).getBytes("UTF-8"));}toast("Mapping bundle saved");return;}
        JSONObject root=new JSONObject(new String(readUri(uri,1024*1024),"UTF-8"));if(root.optInt("schema")!=1||!"nexus-local-mappings".equals(root.optString("format")))throw new IOException();
        JSONObject entries=root.getJSONObject("mappings"),valid=new JSONObject();for(Iterator<String> it=entries.keys();it.hasNext();){String c=it.next(),id=entries.optString(c);if(c.length()<=350&&c.matches("[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+")&&byName.containsKey(id))valid.put(c,id);}
        showMessage("Import mapping bundle",tr("Valid local mappings")+": "+valid.length()+" / "+entries.length(),"Cancel","Import",()->{try{StudioPrefs.set(this,"mapping_undo",manualMappings.toString());for(Iterator<String> it=valid.keys();it.hasNext();){String c=it.next();manualMappings.put(c,valid.getString(c));}StudioPrefs.set(this,"manual_mappings",manualMappings.toString());cachedScan=null;buildUi();}catch(Exception ex){toast("Restore failed");}});
    }

    private void prismDemo(LinearLayout b){
        paragraph(b,"Scroll to see the lens distort the colors beneath the dock.");
        int[] colors={0xffe14950,0xffffb32e,0xff55bdaa,0xff497dff,0xff9764ee,0xffeb70ad};
        for(int i=0;i<12;i++){LinearLayout rail=row();rail.setBackground(shape(colors[i%colors.length],16));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(90));rp.bottomMargin=dp(6);b.addView(rail,rp);
            for(int k=0;k<4;k++){ImageView icon=new ImageView(this);icon.setPadding(dp(8),dp(8),dp(8),dp(8));rail.addView(icon,new LinearLayout.LayoutParams(0,-1,1));if(!all.isEmpty())bindThumbnail(icon,all.get((i*29+k*11)%all.size()).res);}
        }
    }
}