// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from KernelSU contributors, revision 6f02d30148555d8bed2ac4a2da8e8063013bfa59.
// Modified by Nexus Retro on 2026-12-18. See NOTICE for source paths and terms.
// FloatingBottomBar motion adapted from the compose-miuix-ui example (IosLiquidGlassNavigationBar), Apache 2.0.
@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
package io.nexus.retroicons

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.roundToInt
import android.content.Context
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.snap
import androidx.compose.foundation.lazy.rememberLazyListState
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import android.content.Intent
import android.content.ComponentName
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.gestures.detectTapGestures
import kotlinx.coroutines.isActive
import androidx.compose.ui.graphics.drawscope.clipRect
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import org.json.JSONArray
import java.util.Locale

/**
 * Real Compose source for the Renaissance flavor.
 * Keeps all mature Java tools accessible through a typed legacy route while
 * the top-level Home, Library, Studio and Settings are declarative.
 */
class RenaissanceActivity : ComponentActivity() {
    private data class IconEntry(val id:String,val label:String,val category:String,val search:String,val resource:Int,val stem:String)
    private var screen by mutableStateOf("home")
    private val devSession by lazy{androidx.lifecycle.ViewModelProvider(this)[DevSession::class.java]}
    private var refresh by mutableIntStateOf(0)
    private lateinit var prefs: AppearancePrefs
    private lateinit var words: UiStrings
    private lateinit var lang: String
    private lateinit var skin: MaterialSkin
    private lateinit var uiFont: FontFamily
    private var dark=false
    private var era by mutableStateOf("")
    private var environment by mutableStateOf("aurora")
    private var foreground by mutableStateOf(false)
    private var powerSaving by mutableStateOf(false)
    private val drift=mutableFloatStateOf(0f)
    private var chosenApp by mutableStateOf("")
    private var showWelcome by mutableStateOf(false)
    private val skies=listOf("aurora" to "Aurora","night" to "Midnight","wall" to "Wallpaper Sync")
    private val eras=listOf("" to "Original","era2007_" to "2007 · Glass","era2010_" to "2010 · Leather","era2012_" to "2012 · Steel","era2026_" to "2026 · Prism","erahyper_" to "Nexus Hyper 4","eramono_" to "Nexus Nothing Mono")
    private var appearanceFingerprint=""
    private var glass:PrismDock?=null
    private var selectedCategory by mutableStateOf("All")
    private var selectedIcon by mutableStateOf<String?>(null)
    private var favorites by mutableStateOf<Set<String>>(emptySet())
    private var previousPage="gallery"
    private val style get()=if(vintage)ThemeProfile.STEEL else prefs.theme
    private val voidMode get()=style==ThemeProfile.VOID
    private var personality="play"
    private var intensity=55
    private var swing=65
    private var calm=false
    private val candy get()=false
    private var prism by mutableStateOf(PrismStyle("solid",8,22,35))
    private val glassEnabled get()=prism.active
    private var menus by mutableIntStateOf(0)
    @Composable private fun MenuBackdrop(open:Boolean){
        if(open)DisposableEffect(Unit){menus++;onDispose{menus--}}
    }
    private fun syncPrism(style:PrismStyle){
        prism=style
        if(!dockOff && dockMode!=style.mode)installDock(style.mode)
        glass?.let{budget.bind(it,dp(style.blur).toFloat(),dp(style.bend).toFloat(),style.tint)}
        refreshLens()
    }
    private fun candyFill(index:Int):Int{
        val colors=if(dark)intArrayOf(0xff51394e.toInt(),0xff393c62.toInt(),0xff30534d.toInt(),0xff594536.toInt())
            else intArrayOf(0xffffdbe7.toInt(),0xffe6dfff.toInt(),0xffd9f3e7.toInt(),0xffffe9ce.toInt())
        return MaterialSkin.mix(skin.surface,colors[(index and 0x7fffffff)%colors.size],.42f+.0058f*intensity)
    }
    private val budget by lazy { AuroraBudget(this) }
    private var vintage by mutableStateOf(false)
    private var transit by mutableStateOf<Boolean?>(null)
    private val currentYear by lazy { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    private fun travel(past:Boolean){
        if(transit!=null || vintage==past)return
        if(motionOK && StudioPrefs.performance(this)!="lite")transit=past else vintage=past
    }
    private var autoArt by mutableStateOf(false)
    private var wallpaperInk by mutableIntStateOf(0)
    private val epochs=listOf("2007","2010","2012","2026","Hyper","Mono","Original")
    private fun epoch()=when(era){"era2007_"->0;"era2010_"->1;"era2012_"->2;"era2026_"->3;"erahyper_"->4;"eramono_"->5;else->6}
    @Composable private fun EpochSlider(id:String){
        var year by rememberSaveable(id){mutableFloatStateOf(epoch().coerceAtMost(3).toFloat())}
        val variants=remember(id){epochs.take(4).map { resources.getIdentifier("era"+it+"_"+id,"drawable",packageName) }}
        if(variants.any{it==0})return
        val lo=year.toInt()
        Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
            Box(Modifier.size(106.dp)){
                Image(painterResource(variants[lo]),epochs[lo],Modifier.fillMaxSize())
                if(lo<3)Image(painterResource(variants[lo+1]),null,Modifier.fillMaxSize(),alpha=year-lo)
            }
            Text("Timeline  ·  "+epochs[year.roundToInt()],style=MaterialTheme.typography.titleMedium)
            Slider(year,{year=it},valueRange=0f..3f,onValueChangeFinished={year=year.roundToInt().toFloat()})
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                epochs.take(4).forEachIndexed{i,v->TextButton(onClick={year=i.toFloat()}){Text(v)}}
            }
        }
    }
    @Composable private fun Glint(){
        if(!motionOK || StudioPrefs.performance(this)=="lite")return
        val tilt=remember{mutableStateOf(Offset.Zero)}
        DisposableEffect(Unit){
            val manager=getSystemService(android.hardware.SensorManager::class.java)
            val sensor=manager?.getDefaultSensor(android.hardware.Sensor.TYPE_GYROSCOPE)
            val listener=object:android.hardware.SensorEventListener{
                override fun onAccuracyChanged(s:android.hardware.Sensor?,n:Int){}
                override fun onSensorChanged(e:android.hardware.SensorEvent){
                    val old=tilt.value
                    val next=Offset((old.x*.8f+e.values[1]*.125f).coerceIn(-.36f,.36f),(old.y*.8f+e.values[0]*.125f).coerceIn(-.36f,.36f))
                    if((next-old).getDistance()>.003f)tilt.value=next
                }
            }
            if(sensor!=null)manager.registerListener(listener,sensor,33000)
            onDispose{manager?.unregisterListener(listener)}
        }
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize().clip(RoundedCornerShape(34.dp))){
            val p=tilt.value
            val point=Offset(size.width*(.40f+p.x),size.height*(.26f+p.y))
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha=.30f),Color.Transparent),point,size.width*.53f),size.width*.53f,point)
        }
    }
    @Composable private fun Classic2007(){
        val fa=lang=="fa"
        fun label(en:String,ir:String)=if(fa)ir else tr(en)
        val ink=Color(0xff263751)
        val bar=Brush.verticalGradient(0f to Color(0xffb2c4dc),.48f to Color(0xff8099b9),.51f to Color(0xff58749a),1f to Color(0xff375378))
        val shine=Brush.verticalGradient(0f to Color(0x55ffffff),.49f to Color(0x12ffffff),.51f to Color(0x14000000),1f to Color.Transparent)
        val raised=TextStyle(shadow=androidx.compose.ui.graphics.Shadow(Color(0xb0000000),Offset(0f,2f),3f))
        val walls=remember{listOf(
            listOf(Color(0xff071829),Color(0xff155075),Color(0xff449aa8),Color(0xff092139)),
            listOf(Color(0xff351425),Color(0xff913c49),Color(0xffea9152),Color(0xff492137)),
            listOf(Color(0xff101312),Color(0xff384145),Color(0xff20272c),Color(0xff070809)))}
        val symbols=remember{listOf("photos","game_center","clock","app_store","compass","camera","settings","maps","notes","weather","contacts","safari").map{resources.getIdentifier("era2007_ic_phone_"+it+"_uncropped","drawable",packageName)}}
        val titles=listOf(label("Gallery","گالری"),label("Favorites","علاقه‌ها"),label("Recent","اخیر"),label("Categories","دسته‌ها"),
            label("Surprise me","تصادفی"),label("Home Preview","پیش‌نمایش"),label("Settings","تنظیمات"),label("Apply pack","اعمال تم"),
            label("History","تاریخچه"),label("Wallpaper","پس‌زمینه"),label("About","درباره"),label("Museum","موزه"))
        val store=remember{getSharedPreferences("classic_desktop",0)}
        var wall by remember{mutableIntStateOf(store.getInt("wall",0).coerceIn(0,2))}
        var dense by remember{mutableStateOf(store.getBoolean("dense",false))}
        var page by rememberSaveable{mutableIntStateOf(-1)}
        var from by rememberSaveable{mutableIntStateOf(-1)}
        var focus by rememberSaveable{mutableStateOf("")}
        var search by rememberSaveable{mutableStateOf("")}
        var group by rememberSaveable{mutableStateOf("")}
        var recent by remember{mutableStateOf(store.getString("recent","").orEmpty().split('|').filter{it.isNotEmpty()})}
        val data by produceState<List<IconEntry>>(emptyList()){
            value=withContext(Dispatchers.IO){
                val a=JSONArray(assets.open("catalog.json").bufferedReader().use{it.readText()})
                (0 until a.length()).mapNotNull{idx->
                    val item=a.getJSONObject(idx);val id=item.getString("name")
                    if(!CategoryGroups.supports("era2007_",id))null else {
                        val res=resources.getIdentifier("era2007_"+id,"drawable",packageName)
                        if(res==0)null else IconEntry(id,item.getString("label"),item.getString("category"),"",res,"")
                    }
                }
            }
        }
        val lookup=remember(data){data.associateBy{it.id}}
        val groups=remember(data){data.groupingBy{it.category}.eachCount().toSortedMap()}
        val subset=remember(data,page,group,search,favorites,recent){
            val list=when(if(page==12)from else page){
                1->data.filter{it.id in favorites}
                2->recent.mapNotNull{lookup[it]}
                13->data.filter{it.category==group}
                else->data
            }
            list.filter{search.isBlank()||it.label.contains(search,true)||it.id.contains(search,true)}
        }
        val grid=rememberLazyGridState()
        fun showIcon(item:IconEntry){
            if(page!=12)from=page
            focus=item.id;page=12
            recent=(listOf(focus)+recent.filterNot{it==focus}).take(32)
            store.edit().putString("recent",recent.joinToString("|")).apply()
        }
        fun leave(){
            if(page==-1)travel(false)
            else page=when(page){12->from;13->3;else->-1}
        }
        BackHandler{leave()}
        val scope=rememberCoroutineScope()
        var exporting by rememberSaveable{mutableStateOf("")}
        val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")){uri->
            val entry=lookup[exporting]
            if(uri!=null && entry!=null)scope.launch{
                val ok=withContext(Dispatchers.IO){savePicture(uri,BitmapFactory.decodeResource(resources,entry.resource),false)}
                Toast.makeText(this@RenaissanceActivity,if(ok)label("Saved","ذخیره شد") else tr("Export failed"),Toast.LENGTH_SHORT).show()
            }
        }
        @Composable fun Gloss(name:String,onTap:()->Unit){
            val shape=RoundedCornerShape(8.dp)
            Box(Modifier.heightIn(min=46.dp).clickable(onClick=onTap).padding(vertical=6.dp).clip(shape).background(Color(0xff43658d)).background(shine)
                .border(1.dp,Color(0xff304c72),shape).padding(horizontal=11.dp,vertical=7.dp),contentAlignment=Alignment.Center){
                Text(name,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.Bold,style=raised)
            }
        }
        @Composable fun ClassicRow(name:String,note:String="",click:()->Unit){
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=3.dp).clip(RoundedCornerShape(10.dp))
                .background(Color.White).border(1.dp,Color(0xffa4afbd),RoundedCornerShape(10.dp)).clickable(onClick=click)
                .heightIn(min=50.dp).padding(horizontal=14.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
                Text(name,Modifier.weight(1f),fontSize=16.sp,color=ink,fontWeight=FontWeight.SemiBold)
                Text(note,color=Color(0xff41608a),fontSize=14.sp)
                Text(if(fa)"  ‹" else "  ›",color=ink,fontSize=21.sp)
            }
        }
        val backdrop=Modifier.background(Brush.verticalGradient(walls[wall])).drawWithCache{
            val dots=List(35){i->Offset(size.width*((i*43+11)%101)/100f,size.height*((i*71+3)%103)/102f)}
            val glow=Brush.radialGradient(listOf(Color.White.copy(alpha=.20f),Color.Transparent),Offset(size.width*.72f,size.height*.68f),size.width.coerceAtLeast(1f))
            onDrawBehind{
                drawRect(glow)
                dots.forEachIndexed{i,p->
                    val radius=(4+((i*37)%28)).dp.toPx()
                    drawCircle(Color.White.copy(alpha=.037f),radius,p)
                    drawCircle(Color.White.copy(alpha=.09f),radius,p,style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                }
            }
        }
        Column(Modifier.fillMaxSize().background(Color(0xffd5dbe4))){
            Row(Modifier.fillMaxWidth().background(bar).padding(horizontal=8.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically){
                if(page<0)Gloss(label("Wall","تصویر")){page=9} else Gloss(tr("Back")){leave()}
                Text(when(page){-1->"Nexus 2007";12->label("Icon","آیکون");13->tr(group);else->titles[page]},
                    Modifier.weight(1f),textAlign=TextAlign.Center,maxLines=1,overflow=TextOverflow.Ellipsis,
                    color=Color.White,fontWeight=FontWeight.Bold,fontSize=19.sp,style=raised)
                if(page<0)Gloss(label("Find","جستجو")){page=0;search=""} else Gloss(tr("Home")){page=-1}
            }
            AnimatedContent(page,modifier=Modifier.weight(1f).fillMaxWidth(),label="Classic panels",transitionSpec={
                val sign=if((targetState>initialState) xor fa)1 else -1
                val ms=if(motionOK)215 else 0
                (slideInHorizontally(tween(ms)){it*sign/3}+fadeIn(tween(ms))) togetherWith
                    (slideOutHorizontally(tween(ms)){-it*sign/3}+fadeOut(tween(ms)))
            }){panel->
                when(panel){
                    -1->BoxWithConstraints(Modifier.fillMaxSize().then(backdrop)){
                        val cols=if(maxWidth>570.dp)6 else if(maxWidth<345.dp||LocalDensity.current.fontScale>1.2f)3 else 4
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=10.dp,vertical=18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
                            Column(Modifier.fillMaxWidth().padding(horizontal=6.dp).clip(RoundedCornerShape(15.dp)).background(Color(0x69001020))
                                .border(1.dp,Color(0x70ffffff),RoundedCornerShape(15.dp)).padding(16.dp)){
                                Text(packText("January 2007","ژانویهٔ ۲۰۰۷","Январь 2007"),color=Color.White,fontWeight=FontWeight.Bold,fontSize=26.sp,style=raised)
                                Text(if(data.isEmpty())"…" else data.size.toString()+" "+label("icons","آیکون")+"   •   "+groups.size+" "+label("categories","دسته"),color=Color.White,fontSize=14.sp)
                            }
                            titles.indices.chunked(cols).forEach{row->
                                Row(Modifier.fillMaxWidth()){
                                    row.forEach{i->
                                        Column(Modifier.weight(1f).clickable{
                                            search=""
                                            when(i){
                                                4->data.randomOrNull()?.let{showIcon(it)}
                                                5,7->{vintage=false;activateStyle("era2007_",if(i==5)"homepreview" else "apply")}
                                                8->{vintage=false;go("changelog")}
                                                11->{vintage=false;go("museum")}
                                                else->page=i
                                            }
                                        }.padding(3.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                            Image(painterResource(symbols[i]),null,Modifier.size(69.dp))
                                            Text(titles[i],color=Color.White,fontSize=13.sp,fontWeight=FontWeight.Bold,
                                                style=raised,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            val latest=recent.mapNotNull{lookup[it]}.take(4).ifEmpty{data.filter{it.id in favorites}.take(4)}
                            if(latest.isNotEmpty()){
                                Text(label("Quick access","دسترسی سریع"),Modifier.padding(start=12.dp),color=Color.White,fontWeight=FontWeight.Bold)
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                                    latest.forEach{item->Image(painterResource(item.resource),item.label,Modifier.size(58.dp).clickable{showIcon(item)})}
                                }
                            }
                        }
                    }
                    0,1,2,13->Column(Modifier.fillMaxSize()){
                        androidx.compose.foundation.text.BasicTextField(search,{search=it;scope.launch{grid.scrollToItem(0)}},singleLine=true,textStyle=TextStyle(color=ink,fontSize=16.sp),
                            modifier=Modifier.fillMaxWidth().padding(10.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(13.dp),
                            decorationBox={field->if(search.isEmpty())Text(tr("Search icons"),color=ink);field()})
                        if(subset.isEmpty())Text(if(data.isEmpty())"…" else label("No icons here","آیکونی پیدا نشد"),Modifier.padding(18.dp),color=ink)
                        LazyVerticalGrid(GridCells.Adaptive(if(dense)76.dp else 104.dp),state=grid,contentPadding=PaddingValues(8.dp),modifier=Modifier.weight(1f)){
                            items(subset,key={it.id}){item->
                                Column(Modifier.clickable{showIcon(item)}.padding(5.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                    Image(painterResource(item.resource),null,Modifier.size(if(dense)50.dp else 70.dp))
                                    Text(item.label,color=ink,fontSize=13.sp,maxLines=2,minLines=2,textAlign=TextAlign.Center,overflow=TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    3->LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(vertical=14.dp)){
                        items(groups.keys.toList()){name->ClassicRow(tr(name),groups[name].toString()){group=name;search="";page=13}}
                    }
                    12->lookup[focus]?.let{item->
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=18.dp),horizontalAlignment=Alignment.CenterHorizontally){
                            Image(painterResource(item.resource),item.label,Modifier.size(154.dp))
                            Text(item.label,Modifier.padding(12.dp),fontWeight=FontWeight.Bold,color=ink,fontSize=20.sp)
                            ClassicRow(tr("Favorites"),if(item.id in favorites)"★" else "☆"){toggleFavorite(item.id)}
                            ClassicRow(label("Save PNG","ذخیره PNG")){exporting=item.id;export.launch(item.id+".png")}
                            ClassicRow(tr("Surprise me")){data.randomOrNull()?.let{showIcon(it)}}
                        }
                    }?:Text("…",color=ink)
                    else->Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=16.dp)){
                        when(panel){
                            6->{
                                ClassicRow(label("Compact grid","گالری فشرده"),if(dense)"✓" else ""){dense=!dense;store.edit().putBoolean("dense",dense).apply()}
                                ClassicRow(label("Clear recent icons","پاک کردن فهرست اخیر"),recent.size.toString()){recent=emptyList();store.edit().remove("recent").apply()}
                                ClassicRow(titles[9]){page=9}
                            }
                            9->listOf(label("Lagoon","دریا"),label("Sunset","غروب"),label("Graphite","گرافیت")).forEachIndexed{i,name->
                                Box(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp).height(104.dp).clip(RoundedCornerShape(12.dp))
                                    .background(Brush.verticalGradient(walls[i])).clickable{wall=i;store.edit().putInt("wall",i).apply();page=-1},contentAlignment=Alignment.Center){
                                    Text(name+if(i==wall)"  ✓" else "",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
                                }
                            }
                            else->{
                                Image(painterResource(R.drawable.universal_original),null,Modifier.align(Alignment.CenterHorizontally).size(100.dp))
                                Text("Nexus Icon Studio\nBorealis 2.0.2\nKiyarash Farhid",Modifier.fillMaxWidth().padding(20.dp),textAlign=TextAlign.Center,color=ink,fontSize=18.sp)
                                ClassicRow(tr("Nexus Museum")){vintage=false;go("museum")}
                            }
                        }
                    }
                }
            }
            if(page<0)Box(Modifier.fillMaxWidth().background(Color(0xff091630)).padding(10.dp)){
                TimeConsole(packText("Back to the future","بازگشت به آینده","Назад в будущее"),currentYear,true){travel(false)}
            }
        }
    }
    @Composable private fun DockRail(){
        if(dockOff||vintage||voidMode&&prefs.pureBlack)return
        val primary=Color(skin.primary)
        val pair=when(screen){
            "gallery","detail"->Color(0xff168dcc) to Color(0xff41c6a9)
            "styles","time"->Color(0xffdd774b) to Color(0xff9967db)
            "settings","about"->Color(0xff6592bd) to primary
            else->Color(0xff358ced) to Color(0xff9e65e1)
        }
        val lift by animateFloatAsState(when(screen){"gallery"->.36f;"styles"->.60f;"settings"->.84f;else->.13f},if(motionOK)tween(240) else snap(),label="Dock light")
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.BottomCenter){
            Box(Modifier.fillMaxWidth().height((dockHeight()+17).dp).drawWithCache{
                val w=size.width;val h=size.height
                val wash=Brush.verticalGradient(listOf(Color.Transparent,Color(skin.background).copy(alpha=.35f),Color(skin.background).copy(alpha=.86f)))
                val ribbon=Brush.horizontalGradient(listOf(pair.first.copy(alpha=.52f),primary.copy(alpha=.25f),pair.second.copy(alpha=.54f)))
                val path=androidx.compose.ui.graphics.Path()
                val gleam=Brush.radialGradient(listOf(Color.White.copy(alpha=.31f),Color.Transparent),Offset.Zero,h.coerceAtLeast(1f))
                onDrawBehind{
                    drawRect(wash)
                    path.reset();path.moveTo(0f,h*.63f)
                    path.cubicTo(w*.26f,h*1.04f,w*.61f,-h*.23f,w,h*.48f)
                    path.lineTo(w,h);path.lineTo(0f,h);path.close()
                    drawPath(path,ribbon)
                    translate(w*lift,h*.72f){drawCircle(gleam,h,Offset.Zero)}
                }
            })
        }
    }
    @Composable private fun ExploreEnd(){
        if(icons.isEmpty())return
        var jump by rememberSaveable(era){mutableIntStateOf(0)}
        val picks=remember(icons,jump,screen){
            val start=(screen.hashCode().toLong()+jump*5L).and(0x7fffffffL)
            List(minOf(5,icons.size)){icons[((start+it)%icons.size).toInt()]}
        }
        Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Color(skin.surface)).padding(horizontal=12.dp,vertical=8.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(packText("Discover","کشف آیکون‌ها","Подборка"),Modifier.weight(1f),style=MaterialTheme.typography.titleMedium,color=mainInk(skin.surface))
                FilledTonalButton(colors=ButtonDefaults.filledTonalButtonColors(containerColor=Color(plate(2)),contentColor=mainInk(plate(2))),onClick={jump++}){Text(tr("Shuffle preview"))}
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                picks.forEach{item->
                    Image(painterResource(item.resource),item.label,Modifier.weight(1f).heightIn(min=48.dp,max=64.dp).clickable{openIcon(item.id)}.padding(4.dp))
                }
            }
        }
    }
    @Composable private fun Museum(){
        Page("Nexus Museum"){
            Showcase("era2007_",demoIds)
            Text("1.0   ·   Java",style=MaterialTheme.typography.headlineSmall)
            Text("400 icons  /  The original collection")
            Ribbon("",demoIds)
            Text("2.0   ·   Timeline",style=MaterialTheme.typography.headlineSmall)
            EpochSlider(demoIds[2])
            Text("3.4.0   ·   Prism",style=MaterialTheme.typography.headlineSmall)
            Ribbon("era2026_",demoIds)
            Text("1.0   ·   Aurora   /   Reboot")
            TextButton(onClick={go("changelog")}){Text(tr("What's new"))}
        }
    }
    private val sharedSpace=staticCompositionLocalOf<SharedTransitionScope?>{null}
    private val visibilitySpace=staticCompositionLocalOf<AnimatedVisibilityScope?>{null}
    @Composable private fun Modifier.iconFlight(id:String):Modifier{
        val space=sharedSpace.current?:return this
        val visibility=visibilitySpace.current?:return this
        return with(space){
            this@iconFlight.sharedElement(rememberSharedContentState("gallery/"+id),visibility)
        }
    }
    @Composable private fun DialogFrost(){
        val host=LocalView.current.parent as? DialogWindowProvider
        if(Build.VERSION.SDK_INT>=31 && glassEnabled && host!=null){
            DisposableEffect(host,prism){
                val win=host.window
                prism.applyWindow(win)
                onDispose{win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)}
            }
        }
    }
    private fun selectGallery(category:String="All"){query="";selectedCategory=category;go("gallery")}
    private fun navigate(dest:String){
        if(dest in listOf("styles","appearance","prism","about","apply","installed","profiles","time","editor","changelog","collections","homepreview","gallery","studio"))go(dest) else legacy(dest)
    }
    private val isPlayful get()=personality in listOf("play","sweet") && intensity>0
    private val metal by lazy{SteelSkin(this,dark,prefs.accentColor())}
    private val luminous get()=!vintage && glassEnabled && !calm && !(voidMode && prefs.pureBlack) && !prefs.isSteel()
    private fun Modifier.prismBackdrop():Modifier {
        val base=background(Color(skin.background))
        if(!luminous) return base
        val accent=Color(skin.primary)
        val cool=when(environment){"wall"->wallColors.first;"night"->Color(0xFF556B92);"candy"->Color(0xFF9173FF);else->Color(0xFF1CB7CC)}
        val warm=when(environment){"wall"->wallColors.second;"night"->Color(0xFF564883);"candy"->Color(0xFFFF709B);else->Color(0xFF9974EE)}
        val power=if(dark) .32f else .23f
        return base.drawWithCache {
            fun glow(c:Color,x:Float,y:Float,r:Float)=Brush.radialGradient(
                listOf(c.copy(alpha=power),c.copy(alpha=0f)),
                Offset(size.width*x,size.height*y),size.minDimension.coerceAtLeast(1f)*r)
            val top=glow(accent,.15f,.02f,.78f)
            val sky=glow(cool,.96f,.18f,.64f)
            val pool=glow(cool,.16f,.98f,.57f)
            val sunset=glow(warm,.79f,.91f,.69f)
            onDrawBehind {
                val x=drift.floatValue*size.width*.14f
                drawRect(top);drawRect(pool)
                translate(left=x){drawRect(sky);drawRect(sunset)}
            }
        }
    }
    private fun Modifier.texture(factory:()->android.graphics.drawable.Drawable)=drawWithCache{
        val d=factory()
        d.setBounds(0,0,size.width.toInt(),size.height.toInt())
        onDrawBehind{drawIntoCanvas{d.draw(it.nativeCanvas)}}
    }
    private fun Modifier.panel()=if(vintage)background(Brush.verticalGradient(listOf(Color.White.copy(alpha=.28f),Color.White.copy(alpha=.06f),Color.Black.copy(alpha=.08f),Color.Transparent))) else when(style){
        ThemeProfile.STEEL->texture{metal.panel()}
        ThemeProfile.VOID->border(1.dp,Color(skin.outlineVariant),RoundedCornerShape(14.dp))
        else->this
    }
    private fun touch(){if(prefs.haptic)window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)}
    private var dockOff=false
    private var dockSource:ComposeView?=null
    private var dockHost:FrameLayout?=null
    private var dockMode by mutableStateOf("solid")
    private fun refreshLens(){
        glass?.schedule()
        dockSource?.postOnAnimation{glass?.schedule()}
    }
    private fun mainInk(fill:Int=skin.background,preferred:Int=skin.foreground)=Color(ReadableColors.main(fill,preferred))
    private fun supportingInk(fill:Int=skin.background,preferred:Int=skin.secondary)=Color(ReadableColors.supporting(fill,preferred))
    private fun controlInk(fill:Int,preferred:Int)=Color(ReadableColors.control(fill,preferred))
    private val hues=intArrayOf(0xffbf3265.toInt(),0xff6242ca.toInt(),0xff00786c.toInt(),0xffb94d0a.toInt(),0xff1166c9.toInt(),0xff903aa8.toInt())
    private fun accent(i:Int)=if(isPlayful && !prefs.isSteel())hues[(i and Int.MAX_VALUE)%hues.size] else skin.primary
    private fun plate(i:Int)=MaterialSkin.mix(skin.surface,accent(i),if(isPlayful)(if(dark).24f else .09f)+intensity*.0011f else .075f)
    private fun actionFill(title:String)=plate(title.hashCode())
    @Composable private fun Badge(glyph:String,index:Int){
        val bg=accent(index)
        val ink=ReadableColors.main(bg,0xffffffff.toInt())
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color(bg)),contentAlignment=Alignment.Center){
            key(glyph){AndroidView(factory={MaterialSkin.Glyph(it,glyph,ink)},update={it.update(ink,false)},modifier=Modifier.size(21.dp))}
        }
    }
    private fun cardFill(category:String)=if(isPlayful)MaterialSkin.mix(skin.surface,NexusPlayful.colors(category,dark)[0],.004f*intensity) else skin.surface
    private fun dockPadding()=if(dockOff)20.dp else (dockHeight()+18).dp
    private var returnPage by mutableStateOf("studio")
    private fun go(destination:String){
        if(destination==screen)return
        if(screen=="dev")devSession.lock()
        if(destination in listOf("time","editor","collections","homepreview","installed","apply") && screen in listOf("studio","home","settings","profiles"))returnPage=screen
        touch();screen=destination;refreshLens()}
    private fun reloadFavorites(){favorites=getSharedPreferences("nexus_favorites",0).getStringSet("ids",emptySet())?.toSet()?:emptySet()}
    private fun toggleFavorite(id:String){
        favorites=if(id in favorites)favorites-id else favorites+id
        getSharedPreferences("nexus_favorites",0).edit().putStringSet("ids",favorites).apply()
    }
    private fun openIcon(id:String){previousPage=screen;selectedIcon=id;go("detail")}
    private fun back(){go(when(screen){"pins"->if(era.startsWith("era20"))"time" else "styles";"detail"->previousPage;"plugins","dev","appearance","prism","about"->"settings";"profiles","changelog"->"settings";"orbit"->"studio";"time"->"styles";"editor","collections","homepreview","installed","apply"->returnPage;else->"home"})}
    private fun applyChanges(a:AppearancePrefs){
        StudioPrefs.store(this).edit().putBoolean("theme_schedule",false).apply()
        a.save(this);if(AdaptiveBrandEngine.mode(this)=="theme")AdaptiveBrandEngine.sync(this,a)
        if(Build.VERSION.SDK_INT>=33){
            getSystemService(android.app.LocaleManager::class.java)?.setApplicationLocales(if(a.lang=="system")android.os.LocaleList.getEmptyLocaleList() else android.os.LocaleList.forLanguageTags(a.lang))
        }
        recreate()
    }
    private val galleryScroll=androidx.compose.foundation.lazy.grid.LazyGridState()
    private var lastFilter:Pair<String,String>?=null
    private var query by mutableStateOf("")
    private var icons by mutableStateOf<List<IconEntry>>(emptyList())
    // Retain two resolved collections, with no decoded bitmaps in the lists.
    private val recentStyles=LruCache<String,List<IconEntry>>(2)
    private val catalogMetadata=java.util.concurrent.ConcurrentHashMap<Boolean,List<IconEntry>>()
    private var loaded by mutableStateOf(false)
    private var error by mutableStateOf(false)
    private val cache=object:LruCache<Int,Bitmap>(if(Runtime.getRuntime().maxMemory()>=192L*1024*1024)12*1024*1024 else 5*1024*1024){
        override fun sizeOf(key:Int,value:Bitmap)=value.allocationByteCount
    }
    override fun attachBaseContext(base:Context){super.attachBaseContext(AppearancePrefs.configured(base))}
    private fun tr(value:String)=if(value=="Timeline")packText("Timeline","خط زمان","Шкала времени") else words.get(value)
    private fun dp(value:Int)=(value*resources.displayMetrics.density+.5f).toInt()
    private fun fingerprint(p:AppearancePrefs):String = try {p.json().toString()+StudioPrefs.exportProfile(this).toString()} catch(e:Exception){p.theme.id}
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        vintage=savedInstanceState?.getBoolean("classic07")?:false
        era=StudioPrefs.era(this)
        wallpaperInk=StudioPrefs.store(this).getInt("wallInk",0)
        returnPage=savedInstanceState?.getString("returnPage")?:"studio"
        chosenApp=savedInstanceState?.getString("chosenApp")?:StudioPrefs.get(this,"edited_app","")
        showWelcome=StudioPrefs.number(this,"welcomed",0,1)==0
        screen=savedInstanceState?.getString("screen")?:"home"
        selectedCategory=savedInstanceState?.getString("category")?:StudioPrefs.get(this,"category","All").takeIf{CategoryGroups.known(it)}?:"All"
        query=savedInstanceState?.getString("query")?:""
        selectedIcon=savedInstanceState?.getString("selectedIcon");previousPage=savedInstanceState?.getString("previousPage")?:"gallery"
        reloadFavorites()
        prefs=AppearancePrefs.load(this)
        personality=StudioPrefs.get(this,"personality",if(!prefs.playful)"minimal" else "play").let{if(it=="sweet"){StudioPrefs.set(this,"personality","play");"play"}else it}
        intensity=StudioPrefs.number(this,"joy",55,100)
        swing=StudioPrefs.number(this,"swing",65,100)
        calm=personality=="minimal"
        environment=StudioPrefs.get(this,"sky",if(personality=="night")"night" else "aurora").let{if(it=="candy"){StudioPrefs.set(this,"sky","aurora");"aurora"}else it}
        appearanceFingerprint=fingerprint(prefs)
        lang=AppearancePrefs.language(this);words=UiStrings(this,lang)
        Motion.configure(if(calm||StudioPrefs.performance(this)=="ninja")"off" else prefs.resolvedMotion(),prefs.haptic)
        Motion.setPlayful(isPlayful)
        dark=(resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES
        if((environment=="night"||personality=="night")&&prefs.mode=="system")dark=true
        skin=MaterialSkin(this,dark,prefs.accentColor(),prefs.theme,prefs.pureBlack,prefs.signalRed)
        // Let Compose resolve native font weights for the system font instead of
        // wrapping a single regular Typeface (which made headings look thin).
        uiFont=if(prefs.font=="system" || (prefs.font=="auto" && lang!="fa"))FontFamily.Default
            else FontFamily(FontEngine(this).face(prefs.font,lang,android.graphics.Typeface.NORMAL))
        val context=this
        val root=FrameLayout(this).also{it.setBackgroundColor(skin.background);it.layoutDirection=if(lang=="fa")View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR}
        prism=PrismStyle.read(this,StudioPrefs.dock(this,prefs))
        dockOff=prism.mode=="off"
        val scene=ComposeView(this).also{
            it.id=R.id.nexus_scene
            it.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            it.setContent {
                NexusTheme {
                    DisposableEffect(vintage,dockMode,transit){
                        val bar=glass
                        if(vintage || transit!=null){bar?.visibility=android.view.View.GONE;bar?.pauseCapture()}
                        onDispose{if(vintage || bar?.visibility==android.view.View.GONE){bar?.visibility=android.view.View.VISIBLE;bar?.paused=false;bar?.schedule()}}
                    }
                    LaunchedEffect(refresh,era){
                        if(!loaded){
                            try {
                                val prefix=era
                                icons=recentStyles.get(prefix) ?: withContext(Dispatchers.IO){
                                    val mi=prefix=="erahyper_"
                                    val data=catalogMetadata[mi]?:run{
                                    val json=JSONArray(assets.open(if(mi)"hyper_catalog.json" else "catalog.json").bufferedReader().use{it.readText()})
                                    val fa=UiStrings(context,"fa");val ru=UiStrings(context,"ru")
                                    List(json.length()){i->
                                        val o=json.getJSONObject(i);val id=o.getString("name");val label=words.icon(o.getString("label"));val cat=o.getString("category")
                                        IconEntry(id,label,cat,UiStrings.searchKey(label+" "+o.getString("label")+" "+fa.icon(o.getString("label"))+" "+ru.icon(o.getString("label"))+" "+cat+" "+o.optString("packages")+" "+id),0,UiStrings.searchKey(cat+" "+o.optString("stem",label)).removeSuffix(" uncropped"))
                                    }.also{catalogMetadata[mi]=it}
                                    }
                                    data.mapNotNull{if(!CategoryGroups.supports(prefix,it.id))return@mapNotNull null;val rid=resources.getIdentifier(prefix+it.id,"drawable",packageName);if(rid==0)null else it.copy(resource=rid)}
                                }.also{recentStyles.put(prefix,it)}
                                loaded=true;error=false;glass?.schedule()
                            } catch(e:kotlinx.coroutines.CancellationException){throw e} catch(e:Exception){error=true}
                        }
                    }
                    BackHandler(screen!="home"){back()}
                    if(showWelcome) Welcome()
                    LaunchedEffect(Unit){
                        withFrameNanos{};withFrameNanos{}
                        withContext(Dispatchers.IO){runCatching{AdaptiveBrandEngine.recover(context)}}
                    }
                    LaunchedEffect(foreground,luminous,powerSaving,showWelcome){
                        drift.floatValue=0f
                        if(foreground && luminous && motionOK && !showWelcome){
                            val wave=androidx.compose.animation.core.Animatable(0f)
                            wave.animateTo(1f,tween(1050)){drift.floatValue=kotlin.math.sin(value*3.141593f)}
                        }
                    }
                    LaunchedEffect(screen,foreground){
                        if(foreground && glass!=null && Motion.enabled(this@RenaissanceActivity))repeat(6){delay(55);glass?.schedule()}
                        refreshLens()
                    }
                    val show:@Composable (String)->Unit = { route ->
                        when(route){
                            "plugins" -> Page(packText("Icon pack plugins","پلاگین‌های آیکون","Плагины значков")){
                                eras.filter{it.first.isNotEmpty()}.forEach{LauncherPackPanel(it.first,true)}
                            }
                            "dev" -> Page(packText("Dev Mode","حالت توسعه‌دهنده","Режим разработчика")){DevMode(lang,devSession,remember(icons){icons.map{LabIcon(it.id,it.label,it.category)}})}
                            "museum" -> Museum()
                            "gallery" -> Library()
                            "studio" -> Studio()
                            "settings" -> Settings()
                            "appearance" -> Appearance()
                            "prism" -> Prism()
                            "about" -> About()
                            "detail" -> IconDetail()
                            "installed" -> Installed()
                            "apply" -> ApplyPack()
                            "collections" -> CollectionsScreen()
                            "homepreview" -> HomePreview()
                            "time" -> TimeMachine()
                            "styles" -> TimeMachine(false)
                            "pins" -> PinBoard()
                            "editor" -> Editor()
                            "changelog" -> History()
                            "profiles" -> Profiles()
                            "orbit" -> Page("Nexus Orbit"){NexusOrbit(this@RenaissanceActivity, lang, onJava={go("about")},onBack={go("studio")})}
                            else -> Home()
                        }
                    }
                    Box(Modifier.fillMaxSize()){
                    if(vintage) Classic2007() else Box(Modifier.fillMaxSize()){Surface(modifier=Modifier.fillMaxSize().then(if(menus>0 && glassEnabled && prism.blur>0)Modifier.blur(minOf(10,prism.blur).dp) else Modifier),color=Color(skin.background),contentColor=mainInk()){
                        Column(Modifier.fillMaxSize()){
                            if(dockOff)Box(Modifier.fillMaxWidth().height(dockHeight().dp).background(Color(skin.surface))){Navigation()}
                            Box(Modifier.weight(1f)){
                                if(motionOK && (screen=="gallery" || screen=="detail" && previousPage=="gallery")){
                                    SharedTransitionLayout {
                                        val space=this
                                        AnimatedContent(targetState=screen,transitionSpec={fadeIn(tween(210)) togetherWith fadeOut(tween(170))},label="Icon morph"){route->
                                            CompositionLocalProvider(sharedSpace provides space,visibilitySpace provides this){show(route)}
                                        }
                                    }
                                }else key(screen){
                                    val move=motionOK
                                    val direction=if(lang=="fa")-1f else 1f
                                    val reveal=remember{androidx.compose.animation.core.Animatable(if(move)0f else 1f)}
                                    LaunchedEffect(move){
                                        if(move)reveal.animateTo(1f,tween(if(Motion.mode()=="flow")300 else 225,easing=androidx.compose.animation.core.FastOutSlowInEasing))
                                        else reveal.snapTo(1f)
                                    }
                                    Box(Modifier.fillMaxSize().graphicsLayer{
                                        val remain=1f-reveal.value
                                        alpha=1f-.62f*remain
                                        translationY=12.dp.toPx()*remain
                                        translationX=direction*4.dp.toPx()*remain
                                        scaleX=1f-.017f*remain;scaleY=scaleX
                                    }){show(screen)}
                                }
                            }
                        }
                    }
                    DockRail()
                    }
                    transit?.let{past->
                        BackHandler{}
                        TimeTransit(past,currentYear,{vintage=past},{transit=null})
                    }
                    }
                }
            }
        }
        root.addView(scene,FrameLayout.LayoutParams(-1,-1))
        dockHost=root
        dockSource=scene
        if(!dockOff)runCatching{installDock(prism.mode)}.onFailure{glass?.let{root.removeView(it)};glass=null;dockOff=true;dockMode="off"}
        if(savedInstanceState==null && !calm && prefs.splash!="off" && StudioPrefs.performance(this)!="ninja" && Motion.enabled(this)){
            val intro=StudioSplash(this,prefs.splash=="minimal",prefs,words)
            intro.isClickable=true
            intro.elevation=dp(18).toFloat()
            root.addView(intro,FrameLayout.LayoutParams(-1,-1))
            var leaving=false
            fun dismiss(){
                if(leaving || intro.parent==null)return
                leaving=true
                intro.stopMotion()
                intro.animate().alpha(0f).scaleX(1.045f).scaleY(1.045f).setDuration(155)
                    .withEndAction{root.removeView(intro)}.start()
            }
            intro.setOnClickListener{dismiss()}
            intro.post{if(!leaving)intro.startMotion()}
            intro.postDelayed({dismiss()},if(prefs.splash=="minimal")320L else 720L)
        }
        setContentView(root)
        window.statusBarColor=skin.background;window.navigationBarColor=skin.background
        window.decorView.systemUiVisibility=if(dark)0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or (if(android.os.Build.VERSION.SDK_INT>=26)View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0)
    }
    private fun installDock(mode:String){
        val root=dockHost?:return
        val scene=dockSource?:return
        glass?.let{root.removeView(it)}
        dockMode=mode
        val dock=PrismDock(this,scene,mode,skin.surface,skin.primary,dp(prism.blur).toFloat(),dp(prism.bend).toFloat(),prism.tint,Motion.enabled(this))
        glass=dock
        budget.bind(dock,dp(prism.blur).toFloat(),dp(prism.bend).toFloat(),prism.tint)
        val nav=ComposeView(this).also{
            it.id=R.id.nexus_navigation
            it.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            it.setContent{NexusTheme{Navigation()}}
        }
        dock.addView(nav,FrameLayout.LayoutParams(-1,-1))
        val side=StudioPrefs.get(this,"hand","center")
        val anchor=when(side){"left"->Gravity.LEFT;"right"->Gravity.RIGHT;else->Gravity.CENTER_HORIZONTAL}
        val width=DockGeometry.width(resources.configuration.screenWidthDp,resources.configuration.fontScale,side=="center")
        root.addView(dock,FrameLayout.LayoutParams(dp(width),dp(dockHeight()),Gravity.BOTTOM or anchor).apply{setMargins(dp(12),0,dp(12),dp(8))})
        dock.post{refreshLens()}
    }
    private fun dockHeight()=maxOf(58,(58+36*maxOf(0f,resources.configuration.fontScale-1f)).toInt())
    override fun onResume(){
        super.onResume()
        foreground=true
        powerSaving=getSystemService(android.os.PowerManager::class.java)?.isPowerSaveMode==true
        cache.resize(budget.bytes());budget.start(powerSaving || calm || StudioPrefs.performance(this) in listOf("lite","ninja"))
        if(::prefs.isInitialized){
            ThemeScheduler.apply(this)
            val p=AppearancePrefs.load(this)
            if(fingerprint(p)!=appearanceFingerprint || (environment!="night" && p.mode=="schedule" && dark!=StudioPrefs.scheduledDark())){recreate();return}
            reloadFavorites();if(screen=="installed"||screen=="collections")refresh++;glass?.schedule()
        }
    }
    override fun onPause(){budget.stop();foreground=false;super.onPause()}
    override fun onSaveInstanceState(outState:Bundle){
        outState.putString("returnPage",returnPage)
        outState.putString("chosenApp",chosenApp)
        outState.putBoolean("classic07",vintage);outState.putString("selectedIcon",selectedIcon);outState.putString("previousPage",previousPage);outState.putString("screen",screen);outState.putString("category",selectedCategory);outState.putString("query",query)
        super.onSaveInstanceState(outState)
    }
    override fun onTrimMemory(level:Int){super.onTrimMemory(level);if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW){cache.resize(2*1024*1024);cache.evictAll(); recentStyles.evictAll()}}
    private fun legacy(page:String,icon:String?=null){
        startActivity(Intent(this,MainActivity::class.java).putExtra("renaissance_legacy",true).putExtra("legacy_page",page).apply{if(icon!=null)putExtra("legacy_icon",icon)})
    }
    @Composable private fun NexusTheme(content:@Composable ()->Unit){
        // ALL semantic M3 color roles are derived from actual colors, not the
        // library's unrelated purple defaults or the host's default black ink.
        val baseColors=if(dark)darkColorScheme() else lightColorScheme()
        val primary=ReadableColors.control(skin.background,skin.primary)
        val accentContainer=skin.container
        val neutralContainer=MaterialSkin.mix(skin.surface,skin.container,.38f)
        val variant=MaterialSkin.mix(skin.surface,skin.container,.18f)
        val border=ReadableColors.ink(skin.surface,skin.outline,3.0)
        val colors=baseColors.copy(
            primary=Color(primary),onPrimary=controlInk(primary,skin.onPrimary),
            primaryContainer=Color(accentContainer),onPrimaryContainer=mainInk(accentContainer,skin.onContainer),
            secondary=controlInk(skin.background,skin.primary),onSecondary=controlInk(primary,skin.onPrimary),
            secondaryContainer=Color(neutralContainer),onSecondaryContainer=mainInk(neutralContainer),
            tertiary=controlInk(skin.background,skin.primary),onTertiary=controlInk(primary,skin.onPrimary),
            tertiaryContainer=Color(variant),onTertiaryContainer=mainInk(variant),
            background=Color(skin.background),onBackground=mainInk(),
            surface=Color(skin.surface),onSurface=mainInk(skin.surface),
            surfaceVariant=Color(variant),onSurfaceVariant=supportingInk(variant),
            surfaceTint=Color.Transparent,outline=Color(border),outlineVariant=Color(skin.outlineVariant),
            surfaceBright=Color(MaterialSkin.mix(skin.surface,skin.foreground,if(dark).08f else .0f)),
            surfaceDim=Color(skin.background),surfaceContainerLowest=Color(skin.background),
            surfaceContainerLow=Color(skin.surface),surfaceContainer=Color(skin.surface),
            surfaceContainerHigh=Color(skin.dialog),surfaceContainerHighest=Color(neutralContainer),
            inverseSurface=Color(skin.foreground),inverseOnSurface=mainInk(skin.foreground,skin.background),
            inversePrimary=controlInk(skin.foreground,skin.background)
        )
        val base=Typography()
        fun styled(t:TextStyle,weight:FontWeight=t.fontWeight?:FontWeight.Normal)=t.copy(
            fontFamily=uiFont,fontWeight=weight,letterSpacing=0.sp,
            platformStyle=PlatformTextStyle(includeFontPadding=lang=="fa" || prefs.font=="custom")
        )
        val type=base.copy(
            displayLarge=styled(base.displayLarge,FontWeight.Bold),displayMedium=styled(base.displayMedium,FontWeight.Bold),displaySmall=styled(base.displaySmall,FontWeight.Bold),
            headlineLarge=styled(base.headlineLarge,FontWeight.Bold),headlineMedium=styled(base.headlineMedium,FontWeight.Bold),
            headlineSmall=styled(base.headlineSmall,FontWeight.SemiBold),
            titleLarge=styled(base.titleLarge,FontWeight.SemiBold),
            titleMedium=styled(base.titleMedium,FontWeight.SemiBold),titleSmall=styled(base.titleSmall,FontWeight.SemiBold),
            bodyLarge=styled(base.bodyLarge),bodyMedium=styled(base.bodyMedium),bodySmall=styled(base.bodySmall),
            labelLarge=styled(base.labelLarge,FontWeight.SemiBold),labelMedium=styled(base.labelMedium,FontWeight.Medium),
            labelSmall=styled(base.labelSmall,FontWeight.Medium)
        )
        val radius=when(style){ThemeProfile.VOID->14.dp;ThemeProfile.STEEL->8.dp;ThemeProfile.SILK->18.dp;else->prefs.theme.radius(24).dp}
        CompositionLocalProvider(LocalLayoutDirection provides if(lang=="fa")LayoutDirection.Rtl else LayoutDirection.Ltr){
            MaterialTheme(colorScheme=colors,typography=type,shapes=Shapes(medium=RoundedCornerShape(radius),large=RoundedCornerShape(radius),extraLarge=RoundedCornerShape((prefs.theme.radius(28)).dp))){
                CompositionLocalProvider(LocalContentColor provides mainInk()){content()}
            }
        }
    }
    @Composable private fun Navigation(){
        val tabs=listOf(Triple("home","Home","home"),Triple("gallery","Gallery","grid"),Triple("styles","Styles","layers"),Triple("settings","Settings","settings"))
        val index=when(screen){"gallery","detail"->1;"styles","time","pins","studio","collections","homepreview","editor","orbit"->2;"settings","plugins","dev","appearance","about","prism","profiles","changelog","installed","apply","brand"->3;else->0}
        val move=swing>0 && motionOK
        if (!dockOff) {
            GlasmioNavigationBar(tabs.map { tr(it.second) },tabs.map { it.third },index,
                skin.surface,ReadableColors.main(skin.surface,skin.foreground),skin.primary,
                dark,prism.active,move,swing/100f,prefs.haptic && !calm) { go(tabs[it].first) }
            return
        }
        val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
        val scope=rememberCoroutineScope()
        val current by rememberUpdatedState(index)
        var widthPx by remember{mutableIntStateOf(0)}
        var held by remember{mutableStateOf(false)}
        var slot by remember{mutableFloatStateOf(index.toFloat())}
                val physics=remember(scope,rtl,move,swing){
            DampedDragAnimation(
                motion=move,animationScope=scope,initialValue=index.toFloat(),valueRange=0f..3f,
                visibilityThreshold=.001f,initialScale=1f,pressedScale=1f+.00035f*swing,
                onDragStarted={point->
                    held=true
                    slot=DockGeometry.position(point.x,widthPx,rtl)
                    updateValue(slot)
                },
                onDragStopped={
                    held=false
                    val dest=slot.roundToInt().coerceIn(0,3)
                    animateToValue(dest.toFloat())
                    go(tabs[dest].first)
                },
                onDragCancelled={held=false;animateToValue(current.toFloat())},
                onDrag={bounds,point->
                    val next=DockGeometry.position(point.x,bounds.width,rtl)
                    if(slot.roundToInt()!=next.roundToInt() && prefs.haptic && !calm)
                        window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    slot=next
                    updateValue(next)
                })
        }
        LaunchedEffect(index,physics){
            if(!held && physics.targetValue!=index.toFloat())physics.animateToValue(index.toFloat())
        }
        val x=physics.value
        val preview=x.roundToInt().coerceIn(0,3)
        val glassy=!dockOff && prism.active
        val steel=(vintage||prefs.isSteel())&&!glassy
        val selectedFill=when{candy->candyFill(preview);steel->0xff314c65.toInt();voidMode->skin.foreground;isPlayful->MaterialSkin.mix(skin.surface,NexusPlayful.colors(tabs[preview].first,dark)[0],.35f+intensity*.005f);else->skin.container}
        val normal=if(steel)0xffffffff.toInt() else ReadableColors.main(skin.surface,skin.foreground)
        val labelShadow=Shadow(if(steel||dark)Color.Black else Color.White,Offset.Zero,5f)
        BoxWithConstraints(Modifier.fillMaxSize().then(if(steel)Modifier.texture{metal.navBar()} else Modifier).padding(4.dp)
            .onSizeChanged{widthPx=it.width}.then(physics.modifier)){
            val w=maxWidth/4
            val travel=if(rtl)-1f else 1f
            val highlight by androidx.compose.animation.animateColorAsState(Color(selectedFill),if(move && !voidMode)tween(115) else snap(),label="tab tint")
            Box(Modifier.width(w).fillMaxHeight().graphicsLayer{
                translationX=travel*size.width*x.coerceIn(0f,3f)
                scaleX=physics.scaleX
                scaleY=physics.scaleY
            }.clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(highlight.copy(alpha=if(glassy&&!voidMode).42f+prism.tint*.48f else 1f),highlight.copy(alpha=if(glassy&&!voidMode).24f+prism.tint*.47f else 1f))))
                .border(1.dp,Brush.verticalGradient(listOf(Color.White.copy(alpha=.36f+.28f*physics.pressProgress),Color.White.copy(alpha=.04f),Color(skin.primary).copy(alpha=.18f))),RoundedCornerShape(50)))
            Row(Modifier.fillMaxSize()){
                tabs.forEachIndexed{i,(id,title,glyph)->
                    val active=i==index
                    val highlighted=i==preview
                    val ink=if(highlighted)ReadableColors.main(selectedFill,if(voidMode)skin.background else skin.primary) else normal
                    Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).selectable(active,role=Role.Tab,onClick={go(id)}).padding(horizontal=2.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                        AndroidView(factory={MaterialSkin.Glyph(it,glyph,ink)},update={it.update(ink,false)},modifier=Modifier.size(21.dp).graphicsLayer{val lift=if(move)(1f-kotlin.math.abs(x-i)).coerceIn(0f,1f) else 0f;scaleX=1f+(.025f+.025f*physics.pressProgress)*lift;scaleY=scaleX;translationY=-lift*1.dp.toPx()})
                        Text(tr(title),maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelMedium.copy(shadow=if(!highlighted&&glassy)labelShadow else null),fontSize=11.sp,lineHeight=14.sp,fontWeight=if(highlighted)FontWeight.Bold else FontWeight.Medium,color=Color(ink),textAlign=TextAlign.Center)
                    }
                }
            }
        }
    }
    @Composable private fun PageHeading(title:String,nested:Boolean=false){
        val steel=(vintage||prefs.isSteel())
        val titleInk=if(steel)Color.White else mainInk()
        Row(Modifier.fillMaxWidth().then(if(steel)Modifier.texture{metal.toolbar()} else Modifier).padding(vertical=if(style==ThemeProfile.SILK)18.dp else 10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
            if(nested){
                val backLabel=tr("Back")
                IconButton(onClick={back()},modifier=Modifier.semantics{contentDescription=backLabel}){
                    AndroidView(factory={MaterialSkin.Glyph(it,"back",if(steel)0xffffffff.toInt() else ReadableColors.main(skin.background,skin.foreground))},modifier=Modifier.size(24.dp))
                }
            }
            if(voidMode && prefs.signalRed)Box(Modifier.size(9.dp).background(Color(skin.signal),CircleShape))
            if(voidMode&&prefs.dotMatrix&&lang=="en"&&!nested && title.length<=18){
                AndroidView(factory={DotMatrix(it,tr(title),skin.foreground).also{v->v.reveal()}},modifier=Modifier.weight(1f).height(32.dp))
            }else Text(tr(title),modifier=Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall,
                color=titleInk,fontWeight=if(style==ThemeProfile.SILK)FontWeight.Medium else FontWeight.Bold,
                fontSize=if(nested)22.sp else if(candy)28.sp else style.titleSize().sp,lineHeight=34.sp,textAlign=if(steel)TextAlign.Center else TextAlign.Start)
        }
    }
    // Record one viewport. Replay only its top strip behind the foreground controls.
    @Composable private fun GlassStack(modifier:Modifier,header:@Composable ()->Unit,body:@Composable (Dp)->Unit){
        val active=glassEnabled && !powerSaving && Build.VERSION.SDK_INT>=31
        if(!active){
            Column(modifier){header();Box(Modifier.weight(1f).fillMaxWidth()){body(0.dp)}}
            return
        }
        val scene=rememberGraphicsLayer()
        var pixels by remember{mutableIntStateOf(0)}
        val h=with(LocalDensity.current){pixels.toDp()}
        var width by remember{mutableIntStateOf(0)}
        val density=LocalDensity.current.density
        val style=prism
        val effect=remember(width,pixels,style.mode,style.blur,style.bend,density){
            if(width<=0||pixels<=0)null else runCatching{PrismDock.Header31.make(width,pixels,style,density)?.asComposeRenderEffect()}.getOrNull()
        }
        val tint=if(luminous) (style.headerTint-.10f).coerceIn(.47f,.89f) else style.headerTint
        Box(modifier){
            Box(Modifier.fillMaxSize().drawWithContent{
                scene.record{this@drawWithContent.drawContent()}
                drawLayer(scene)
            }.prismBackdrop()){body(h)}
            val curve=RoundedCornerShape(26.dp)
            Box(Modifier.fillMaxWidth().clip(curve)){
                Box(Modifier.matchParentSize().graphicsLayer{renderEffect=effect;clip=true}.drawWithContent{drawLayer(scene)})
                Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(skin.background).copy(alpha=(tint+.14f).coerceAtMost(.97f)),Color(skin.surface).copy(alpha=tint))))
                    .border(.7.dp,Brush.linearGradient(listOf(Color.White.copy(alpha=.32f),Color(skin.primary).copy(alpha=.16f),Color.White.copy(alpha=.22f))),curve)
                    .onSizeChanged{pixels=it.height;width=it.width}.padding(horizontal=8.dp,vertical=3.dp)
                    .pointerInput(Unit){awaitPointerEventScope{while(true){awaitPointerEvent()}}}){header()}
            }
        }
    }
    @Composable private fun Search(value:String,label:String,update:(String)->Unit){
        val shape=RoundedCornerShape(28.dp)
        OutlinedTextField(value,update,placeholder={Text(tr(label),color=supportingInk(skin.surface))},
            singleLine=true,shape=shape,modifier=Modifier.fillMaxWidth().semantics{contentDescription=tr(label)}
            .background(Color(skin.surface).copy(alpha=if(glassEnabled).58f else 1f),shape),
            colors=OutlinedTextFieldDefaults.colors(unfocusedBorderColor=Color(skin.primary).copy(alpha=.26f)),
            trailingIcon=if(value.isBlank())null else {{IconButton(onClick={update("")}){Text("×",fontSize=22.sp,modifier=Modifier.semantics{contentDescription=tr("Clear search")})}}})
    }
    @Composable private fun Page(title:String,footer:(@Composable ()->Unit)?=null,content:@Composable ColumnScope.()->Unit){
        val scroll=rememberScrollState()
        LaunchedEffect(scroll){snapshotFlow{scroll.value}.collect{glass?.schedule()}}
        Column(Modifier.fillMaxSize().prismBackdrop().then(if(vintage||prefs.isSteel())Modifier.texture{metal.fabric()} else Modifier).padding(horizontal=if(prefs.isSteel())0.dp else 16.dp)){
            GlassStack(Modifier.weight(1f).fillMaxWidth(),header={
            PageHeading(title,screen in setOf("plugins","dev","appearance","about","prism","detail","installed","apply","collections","profiles","time","editor","changelog","homepreview","orbit","pins","studio"))
            }){inset->
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal=if(prefs.isSteel())12.dp else 0.dp).padding(top=inset+8.dp,bottom=if(footer==null)dockPadding() else 12.dp),
                verticalArrangement=Arrangement.spacedBy(when(style){ThemeProfile.SILK->8.dp;ThemeProfile.STEEL->6.dp;ThemeProfile.VOID->10.dp;else->16.dp})){content()}
            }
            if(footer!=null)Box(Modifier.fillMaxWidth().padding(bottom=dockPadding(),top=4.dp)){footer()}
        }
    }
    @Composable private fun Action(title:String,detail:String,action:()->Unit){
        val interaction=remember{MutableInteractionSource()}
        val pressed by interaction.collectIsPressedAsState()
        val scale by animateFloatAsState(if(pressed&&motionOK) .985f else 1f,if(motionOK)tween(if(pressed)95 else 165) else snap(),label="card bounce")
        val fill=if(prefs.isSteel())metal.surface() else actionFill(title)
        val detailInk=if(prefs.isSteel())Color(metal.fg()) else supportingInk(fill)
        val glyphInk=ReadableColors.ink(fill,skin.secondary,3.0)
        Surface(shape=MaterialTheme.shapes.large,color=Color(fill),contentColor=mainInk(fill),
            modifier=Modifier.fillMaxWidth().graphicsLayer{scaleX=scale;scaleY=1f-(1f-scale)*1.85f}.clip(MaterialTheme.shapes.large).clickable(interactionSource=interaction,indication=if(motionOK)androidx.compose.foundation.LocalIndication.current else null,onClick=action)){
            Row(Modifier.panel().padding(horizontal=12.dp,vertical=if(style==ThemeProfile.SILK)9.dp else 12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Badge(when(title){"Gallery","Icon Composer","Home Preview","Borealis 2000"->"grid";"Settings","Appearance","Nexus Prism Engine"->"settings";"Favorites"->"sun";"Backup","Collections","Profile Studio"->"layers";else->"info"},title.hashCode())
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                    Text(tr(title),style=MaterialTheme.typography.titleMedium,color=mainInk(fill),fontWeight=FontWeight.SemiBold)
                    if(detail.isNotEmpty())Text(tr(detail),style=MaterialTheme.typography.bodyMedium,color=detailInk)
                }
                AndroidView(factory={MaterialSkin.Glyph(it,"chevron",glyphInk)},update={it.update(glyphInk,false)},modifier=Modifier.size(18.dp))
            }
        }
    }
    @Composable private fun QuickTile(title:String,glyph:String,index:Int,modifier:Modifier=Modifier,action:()->Unit){
        val fill=plate(index)
        val color=ReadableColors.main(fill,skin.foreground)
        val interaction=remember{MutableInteractionSource()}
        val held by interaction.collectIsPressedAsState()
        val shrink by animateFloatAsState(if(held&&motionOK).98f else 1f,if(motionOK)tween(if(held)95 else 165) else snap(),label="quick tile")
        Surface(color=Color(fill),contentColor=Color(color),shape=MaterialTheme.shapes.large,modifier=modifier.graphicsLayer{scaleX=shrink;scaleY=1f-(1f-shrink)*1.8f}.clip(MaterialTheme.shapes.large).clickable(interactionSource=interaction,indication=if(motionOK)androidx.compose.foundation.LocalIndication.current else null){touch();action()}){
            Column(Modifier.panel().padding(horizontal=5.dp,vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                Badge(glyph,index)
                Text(tr(title),style=MaterialTheme.typography.labelLarge,color=Color(color),textAlign=TextAlign.Center,maxLines=3,minLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
    }
    private val motionOK get()=foreground && !powerSaving && !calm && Motion.enabled(this)
    private var sampleRevision by mutableIntStateOf(0)
    private fun savedSamples(prefix:String):List<String>{
        val saved=StudioPrefs.get(this,"ribbon_"+prefix,"").split(",")
        return if(saved.size==4 && saved.all{it.isNotBlank()&&resources.getIdentifier(prefix+it,"drawable",packageName)!=0})saved else demoIds
    }
    private fun shuffleSamples(){
        if(!loaded||icons.size<4)return
        val ids=icons.shuffled().take(4).joinToString(","){it.id}
        StudioPrefs.set(this,"ribbon_"+era,ids);sampleRevision++
    }
    private val demoIds=listOf("ic_phone_phone_uncropped","ic_phone_messages_uncropped","ic_phone_camera_uncropped","ic_phone_settings_uncropped")
    @Composable private fun Ribbon(prefix:String,ids:List<String> = demoIds){
        val move=motionOK
        val progress=remember(prefix,ids){androidx.compose.animation.core.Animatable(if(move)0f else 1f)}
        LaunchedEffect(progress,move){
            if(move)progress.animateTo(1f,tween(370,easing=androidx.compose.animation.core.LinearEasing)) else progress.snapTo(1f)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            ids.forEachIndexed{i,id->
                val res=remember(prefix,id){resources.getIdentifier(prefix+id,"drawable",packageName)}
                if(res!=0)Image(painterResource(res),null,Modifier.weight(1f).aspectRatio(1f).graphicsLayer{
                    val phase=((progress.value-.065f*i)/.72f).coerceIn(0f,1f)
                    val rest=1f-phase
                    val lift=rest*rest
                    alpha=.5f+.5f*phase
                    translationY=lift*size.height*.17f
                    scaleX=1f-.12f*lift;scaleY=scaleX;rotationZ=(i-1.5f)*3f*lift
                })
            }
        }
    }
    @Composable private fun Showcase(prefix:String,ids:List<String> = demoIds){
        val shade=when(prefix){"eramono_"->0xff1c1c20;"erahyper_"->0xff174799;"era2010_"->0xff67442d;"era2012_"->0xff384554;"era2007_"->0xff205575;else->if(candy)0xff70325f else if(voidMode)0xff212122 else 0xff29225e}
        val tint by androidx.compose.animation.animateColorAsState(Color(shade.toInt()),if(motionOK)tween(420)else snap(),label="palette")
        val shape=MaterialTheme.shapes.extraLarge
        Column(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(listOf(tint,Color(0xff101723),tint))).drawWithCache{
            val glow=Brush.radialGradient(listOf(Color(0xff9edfff).copy(alpha=.31f),Color.Transparent),Offset(size.width*.92f,0f),size.width*.8f)
            val echo=Brush.radialGradient(listOf(Color.White.copy(alpha=.12f),Color.Transparent),Offset(0f,size.height),size.width*.56f)
            onDrawBehind{drawRect(glow);drawRect(echo);drawCircle(Color.White.copy(alpha=.1f),size.width*.51f,Offset(size.width*.89f,0f),style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))}
        }.border(1.dp,Color.White.copy(alpha=.18f),shape).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
            Text(tr(if(prefix==era)"Saved style" else "Preview"),style=MaterialTheme.typography.labelLarge,color=Color(0xffe4e7fa))
            val secret=if(screen=="home" && prefix=="era2007_" && era==prefix){
                var count by remember{mutableIntStateOf(0)}
                var last by remember{mutableStateOf(0L)}
                Modifier.clickable(interactionSource=remember{MutableInteractionSource()},indication=null){
                    val now=android.os.SystemClock.elapsedRealtime()
                    count=if(now-last>900L)1 else count+1
                    last=now
                    if(count==7){count=0;touch();travel(true)}
                }
            }else Modifier
            Text(tr(eras.first{it.first==prefix}.second),modifier=secret,color=Color.White,style=MaterialTheme.typography.headlineMedium)
            Ribbon(prefix,if(prefix!=era && (prefix=="erahyper_"||era=="erahyper_"))demoIds else ids)
        }
    }
    @Composable private fun Home(){
        Page("Nexus Icon Studio"){
            Showcase(era,remember(era,sampleRevision){savedSamples(era)})
            if(era.isEmpty())Action("Borealis 2000",packText("2,000 new icons","۲٬۰۰۰ آیکون جدید","2 000 новых значков")){selectGallery("Borealis 2000")}
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                QuickTile("Icon DNA","filter",0,Modifier.weight(1f)){autoArt=true;go("editor")}
                QuickTile("Timeline","clock",1,Modifier.weight(1f)){go("time")}
                QuickTile("Before / After","split",2,Modifier.weight(1f)){go("homepreview")}
            }
            val stats=plate(4)
            Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Color(stats)).padding(horizontal=14.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
                Text(if(loaded)icons.size.toString()+" "+packText("icons","آیکون","значков") else "…",Modifier.weight(1f),color=mainInk(stats),fontWeight=FontWeight.Bold)
                FilledTonalButton(enabled=loaded,onClick={shuffleSamples()},colors=ButtonDefaults.filledTonalButtonColors(containerColor=Color(skin.surface),contentColor=mainInk(skin.surface))){Text(packText("Shuffle preview","تغییر نمونه‌ها","Сменить примеры"))}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                listOf("Icon styles","Apply pack").forEachIndexed{i,title->
                    val fill=accent(if(i==0)1 else 2)
                    Button(onClick={go(if(i==0)"styles" else "apply")},colors=ButtonDefaults.buttonColors(containerColor=Color(fill),contentColor=mainInk(fill)),modifier=Modifier.weight(1f).heightIn(min=52.dp)){Text(tr(title),textAlign=TextAlign.Center)}
                }
            }
            val featured=remember(icons,favorites){icons.filter{it.id in favorites}.take(4).ifEmpty{icons.takeLast(4)}}
            if(featured.isNotEmpty()){
                val saved=featured.first().id in favorites
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Text(tr(if(saved)"Favorites" else "Gallery"),Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                    FilledTonalButton(colors=ButtonDefaults.filledTonalButtonColors(containerColor=Color(plate(1)),contentColor=mainInk(plate(1))),onClick={selectGallery(if(saved)CategoryGroups.FAVORITES else "All")}){Text(tr("All icons"))}
                }
                Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Color(skin.surface)).padding(8.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    featured.forEach{item->Box(Modifier.weight(1f).clip(MaterialTheme.shapes.medium).clickable{openIcon(item.id)}.padding(7.dp)){
                        Image(painterResource(item.resource),item.label,Modifier.fillMaxWidth().aspectRatio(1f))
                    }}
                    repeat(4-featured.size){Spacer(Modifier.weight(1f))}
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                QuickTile("Icon Doctor","grid",3,Modifier.weight(1f)){go("installed")}
                QuickTile("Home Preview","home",4,Modifier.weight(1f)){go("homepreview")}
                QuickTile("Studio","layers",5,Modifier.weight(1f)){go("studio")}
            }
            ExploreEnd()
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                QuickTile("Favorites","heart",0,Modifier.weight(1f)){selectGallery(CategoryGroups.FAVORITES)}
                QuickTile("What's new","clock",1,Modifier.weight(1f)){go("changelog")}
            }
        }
    }
    @Composable private fun Library(){
        val state=galleryScroll
        LaunchedEffect(state){snapshotFlow{state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset}.collect{glass?.schedule()}}
        LaunchedEffect(selectedCategory){StudioPrefs.set(this@RenaissanceActivity,"category",selectedCategory)}
        LaunchedEffect(query,selectedCategory){val filter=query to selectedCategory;if(filter!=lastFilter){lastFilter=filter;state.scrollToItem(0)}}
        val q=remember(query){UiStrings.searchKey(query)}
        val visible=remember(icons,selectedCategory,q,favorites,refresh){
            val compactQuery=UiStrings.compactKey(q)
            val dedup=StudioPrefs.store(this@RenaissanceActivity).getBoolean("hide_duplicates",false)&&q.isEmpty()&&selectedCategory !in listOf(CategoryGroups.NEW,CategoryGroups.FAVORITES)
            val seen=HashSet<String>()
            icons.filter{(!dedup||seen.add(it.stem))&&
            CategoryGroups.matches(selectedCategory,it.category,it.id,favorites)&&(q.isEmpty()||UiStrings.searchMatches(it.search,UiStrings.compactKey(it.search),q,compactQuery))
        }}
        var categoriesOpen by remember{mutableStateOf(false)}
        // Give visible cells first access. Warm only one short row after scrolling settles.
        LaunchedEffect(visible,state,foreground,powerSaving){
            if(foreground && !powerSaving && StudioPrefs.performance(this@RenaissanceActivity) !in listOf("lite","ninja")){
                snapshotFlow{if(state.isScrollInProgress)null else state.layoutInfo.visibleItemsInfo.lastOrNull()?.index}
                    .collectLatest{end->
                        if(end!=null){
                            delay(110)
                            for(i in end+1..minOf(end+4,visible.lastIndex)){
                                val rid=visible[i].resource
                                if(cache.get(rid)==null){
                                    val thumb=withContext(Dispatchers.IO){BitmapFactory.decodeResource(resources,rid,BitmapFactory.Options().apply{inScaled=false;inSampleSize=2})}
                                    if(thumb!=null)cache.put(rid,thumb)
                                }
                            }
                        }
                    }
            }
        }
        MenuBackdrop(categoriesOpen)
        Column(Modifier.fillMaxSize().prismBackdrop().padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            GlassStack(Modifier.weight(1f).fillMaxWidth(),header={
            PageHeading("Gallery")
            Search(query,"Search icons"){query=it}
            Row(verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.weight(1f)){
                    OutlinedButton(onClick={categoriesOpen=true}){Text(tr(CategoryGroups.title(selectedCategory)))}
                    DropdownMenu(shape=RoundedCornerShape(22.dp),containerColor=Color(skin.dialog).copy(alpha=if(glassEnabled).94f else 1f),expanded=categoriesOpen,onDismissRequest={categoriesOpen=false}){
                        CategoryGroups.GROUPS.forEach{group->
                            if(group.first().isNotBlank())Text(tr(group.first()),Modifier.padding(horizontal=16.dp,vertical=8.dp),style=MaterialTheme.typography.titleSmall,color=supportingInk(skin.dialog))
                            group.drop(1).forEach{category->DropdownMenuItem(text={Text(tr(CategoryGroups.title(category)),color=mainInk(skin.dialog),fontWeight=if(selectedCategory==category)FontWeight.Bold else FontWeight.Normal)},onClick={selectedCategory=category;categoriesOpen=false})}
                        }
                    }
                }
                Spacer(Modifier.width(6.dp));Text(words.icons(visible.size,visible.size.toString()),style=MaterialTheme.typography.bodyMedium,color=supportingInk(),textAlign=TextAlign.End)
            }
            }){inset->
            if(error){Column(Modifier.padding(top=inset)){Text(tr("Could not load catalog"));Button(onClick={loaded=false;error=false;refresh++}){Text(tr("Retry"))}}}
            else if(!loaded)LinearProgressIndicator(Modifier.padding(top=inset).fillMaxWidth())
            else if(visible.isEmpty())Text(tr("No matching icons"),modifier=Modifier.padding(top=inset+16.dp))
            else LazyVerticalGrid(columns=GridCells.Adaptive(if(prefs.density=="compact")92.dp else if(prefs.density=="large")148.dp else 112.dp),state=state,contentPadding=PaddingValues(top=inset+4.dp,bottom=dockPadding()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxSize()){
                items(visible,key={it.id}){entry->IconCard(entry)}
            }
            }
        }
    }
    @Composable private fun IconCard(icon:IconEntry){
        val bmp by produceState<Bitmap?>(cache.get(icon.resource),icon.resource){
            value=cache.get(icon.resource)
            if(value==null)value=withContext(Dispatchers.IO){
                cache.get(icon.resource)?:BitmapFactory.decodeResource(resources,icon.resource,BitmapFactory.Options().apply{inScaled=false;inSampleSize=2})?.also{cache.put(icon.resource,it)}
            }
            glass?.schedule()
        }
        val fill=if(candy)skin.background else cardFill(icon.category)
        val tileFill=if(candy)candyFill(icon.id.hashCode()) else fill
        Surface(color=Color(fill).copy(alpha=if(luminous) .76f else 1f),contentColor=mainInk(fill),shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth().clickable{openIcon(icon.id)}){
            Column(Modifier.panel().padding(9.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                val imageSize=if(prefs.density=="large")82.dp else if(prefs.density=="compact")46.dp else 64.dp
                Box(Modifier.then(if(candy)Modifier.size(imageSize+20.dp).background(Color(tileFill),RoundedCornerShape(22.dp)) else Modifier.size(imageSize)),contentAlignment=Alignment.Center){
                if(bmp!=null){
                    val imageModifier=Modifier.iconFlight(icon.id).size(imageSize).let{m->when(prefs.shape){"round"->m.clip(CircleShape);"rounded"->m.clip(RoundedCornerShape(18.dp));else->m}}
                    Image(bmp!!.asImageBitmap(),icon.label,modifier=imageModifier,colorFilter=if(era.isEmpty()&&prefs.monoGallery())androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply{setToSaturation(0f)}) else null)
                } else Spacer(Modifier.size(imageSize))
                }
                Text(icon.label,style=MaterialTheme.typography.bodyMedium,color=mainInk(fill),textAlign=TextAlign.Center,maxLines=2,minLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
    }
    @Composable private fun GroupPanel(title:String,entries:List<Triple<String,String,String>>,forced:Boolean=false){
        var expanded by rememberSaveable(title){mutableStateOf(title!="System")}
        val shown=forced||expanded
        val fill=plate(title.hashCode())
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Color(fill)).clickable(enabled=!forced){expanded=!expanded}.padding(16.dp),verticalAlignment=Alignment.CenterVertically){
                Text(tr(title),Modifier.weight(1f),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=mainInk(fill))
                AndroidView(factory={MaterialSkin.Glyph(it,"down",ReadableColors.main(fill,skin.foreground))},update={it.update(ReadableColors.main(fill,skin.foreground),false)},modifier=Modifier.size(19.dp).graphicsLayer{rotationZ=if(shown)180f else 0f})
            }
            if(shown)entries.forEachIndexed{i,(name,desc,dest)->
                val tint=plate(i+1)
                Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Color(tint)).clickable{navigate(dest)}.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Badge(when(dest){"appearance"->"sun";"prism","profiles","styles"->"layers";"identity","installed","collections"->"grid";"time","changelog"->"clock";"brand","backup","rescue"->"settings";"apply"->"check";"prismdemo"->"split";else->"info"},i+1)
                    Column(Modifier.weight(1f)){
                        Text(tr(name),style=MaterialTheme.typography.titleMedium,color=mainInk(tint))
                        if(desc.isNotBlank())Text(tr(desc),style=MaterialTheme.typography.bodySmall,color=supportingInk(tint))
                    }
                    AndroidView(factory={MaterialSkin.Glyph(it,"chevron",ReadableColors.main(tint,skin.foreground))},update={it.update(ReadableColors.main(tint,skin.foreground),false)},modifier=Modifier.size(18.dp))
                }
            }
        }
    }
    @Composable private fun Studio(){
        Page("Studio"){
            Action("All styles",tr(eras.first{it.first==era}.second)){go("styles")}
            Action("Nexus Orbit","Explore the experimental lab"){go("orbit")}
            Action("Retro Studio","Frames, shadows and shortcuts"){go("editor")}
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                QuickTile("Icon Composer","grid",0,Modifier.weight(1f)){legacy("composer")}
                QuickTile("Collections","layers",1,Modifier.weight(1f)){go("collections")}
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                QuickTile("Home Preview","home",4,Modifier.weight(1f)){go("homepreview")}
                QuickTile("Backup","layers",3,Modifier.weight(1f)){legacy("backup")}
            }
            GroupPanel("Tools",listOf(Triple("Icon Workshop","Create your own retro icon","workshop"),Triple("Smart Mapping 2.0","Local icon choices and request reports","mapping"),Triple("Icon Request Center","Scan visible launcher activities","installed")))
        }
    }
    @Composable private fun Profiles(){
        var name by rememberSaveable{mutableStateOf("")}
        var saved by remember{mutableStateOf(StudioPrefs.get(this,"saved_profiles","{}"))}
        val records=remember(saved){MigrationEngine.obj(saved)}
        var pending by remember{mutableStateOf<Pair<String,org.json.JSONObject>?>(null)}
        var deletion by remember{mutableStateOf<String?>(null)}
        val history=remember{runCatching{JSONArray(StudioPrefs.get(this,"profile_history","[]"))}.getOrDefault(JSONArray())}
        fun notifyUser(msg:String){Toast.makeText(this@RenaissanceActivity,tr(msg),Toast.LENGTH_SHORT).show()}
        fun snapshot()=org.json.JSONObject().put("appearance",AppearancePrefs.load(this).json()).put("studio",StudioPrefs.exportProfile(this))
        fun storeProfiles(){saved=records.toString();StudioPrefs.set(this,"saved_profiles",saved)}
        fun description(item:org.json.JSONObject):String{
            val appearance=item.optJSONObject("appearance")
            val studio=item.optJSONObject("studio")
            val theme=ThemeProfile.from(appearance?.optString("theme")?:"",ThemeProfile.MATERIAL)
            val variant=studio?.optString("era")?:era
            return tr(theme.title)+" · "+tr(eras.find{it.first==variant}?.second?:"Original")+" · "+tr(skies.find{it.first==studio?.optString("sky")}?.second?:skies.find{it.first==environment}?.second?:"Aurora")
        }
        Page("Profile Studio"){
            Text(tr("Current profile"),style=MaterialTheme.typography.titleLarge)
            Text(description(snapshot()))
            Action("Timeline","Gallery and exports"){go("styles")}
            Text(tr("Save appearance and glass settings. Restoring a profile pauses the theme schedule."))
            if(records.length()==0)Text(tr("No saved profiles yet"))
            OutlinedTextField(name,{name=it.take(48)},singleLine=true,label={Text(tr("Profile name"))},modifier=Modifier.fillMaxWidth())
            Button(onClick={
                val n=name.trim()
                when{
                    n.isBlank()->notifyUser("Profile name")
                    records.has(n)->notifyUser("Name already used")
                    records.length()>=24->notifyUser("Profile limit reached")
                    else->{records.put(n,snapshot());storeProfiles();name="";notifyUser("Saved")}
                }
            },modifier=Modifier.fillMaxWidth()){Text(tr("Save current profile"))}
            records.keys().asSequence().toList().sorted().forEach{n->
                records.optJSONObject(n)?.let{item->
                    HorizontalDivider()
                    Text(n,style=MaterialTheme.typography.titleMedium)
                    Text(description(item))
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        FilledTonalButton(onClick={pending=n to item}){Text(tr("Restore"))}
                        TextButton(onClick={deletion=n}){Text(tr("Delete"))}
                    }
                }
            }
            Text(tr("Appearance timeline"),style=MaterialTheme.typography.titleLarge)
            if(history.length()==0)Text(tr("Restoring a profile adds a checkpoint here."))
            repeat(minOf(history.length(),12)){i->history.optJSONObject(i)?.let{data->
                val title=description(data)
                Action(title,"Restore previous appearance"){pending=title to data}
            }}
        }
        deletion?.let{n->AlertDialog(onDismissRequest={deletion=null},title={Text(tr("Delete"))},text={Text(n)},confirmButton={TextButton(onClick={records.remove(n);storeProfiles();deletion=null}){Text(tr("Delete"))}},dismissButton={TextButton(onClick={deletion=null}){Text(tr("Cancel"))}})}
        pending?.let{(n,item)->AlertDialog(onDismissRequest={pending=null},title={Text(tr("Restore"))},text={Text(n+"\n"+description(item))},confirmButton={TextButton(onClick={
            pending=null
            runCatching{
                val appearance=AppearancePrefs.parse(item.getJSONObject("appearance"))
                val data=item.getJSONObject("studio")
                val next=JSONArray().put(snapshot())
                repeat(minOf(11,history.length())){next.put(history.get(it))}
                StudioPrefs.set(this@RenaissanceActivity,"profile_history",next.toString())
                StudioPrefs.importProfile(this@RenaissanceActivity,data)
                notifyUser("Profile restored")
                applyChanges(appearance)
            }.onFailure{notifyUser("Restore failed")}
        }){Text(tr("Restore"))}},dismissButton={TextButton(onClick={pending=null}){Text(tr("Cancel"))}})}
    }
    @Composable private fun Settings(){
        var advanced by remember{mutableStateOf(StudioPrefs.number(this,"advanced",0,1)==1)}
        var search by rememberSaveable{mutableStateOf("")}
        val groups=remember{listOf(
            "Personalization" to listOf(Triple("Appearance","Theme, font, language & motion","appearance"),Triple("Adaptive Brand Engine","Automatic device identity","brand"),Triple("App Icon Studio","Change the Nexus launcher icon","identity"),Triple("Nexus Prism Engine","Glass dock and visual effects","prism"),Triple("Prism Demo","Scroll to see the lens distort the colors beneath the dock.","prismdemo"),Triple("Profile Studio","Save and restore appearance profiles","profiles"),Triple("Theme Scheduler","Day and night theme","scheduler")),
            "Icon pack" to listOf(Triple("Icon styles","Gallery and exports","styles"),Triple("Timeline","2007 · 2010 · 2012 · 2026","time"),Triple("Retro Studio","Frames, shadows and shortcuts","editor"),Triple("Apply icon pack","Launcher setup guide","apply"),Triple("Icon Doctor","Coverage analyzer","installed"),Triple("Smart Mapping 2.0","Local icon choices and request reports","mapping"),Triple("Backup","Export brand-specific ZIP","backup"),Triple("Collections","Your own icon collections","collections"),Triple("Icon Composer","Make a retro icon","composer"),Triple("Home Preview","Preview your home screen","homepreview")),
            "System" to listOf(Triple("Performance Lab","Speed and night schedule","performance"),Triple("Migration Center","Move your profile to the next version","migration"),Triple("Nexus Vault","Encrypted migration backup","vault"),Triple("Privacy","Launcher visibility and recovery","privacy"),Triple("Nexus Diagnostics","Compatibility and integrity checks","diagnostics"),Triple("Nexus Rescue","Restore settings safely","rescue")),
            "Support" to listOf(Triple("Nexus Academy","Interactive guides","academy"),Triple("What's new","2.0.2 Borealis","changelog"),Triple("About Nexus Icon Studio","About the developer","about"))
        )}
        Page("Settings"){
            Search(search,"Search settings"){search=it}
            if(search.isBlank()||"icon pack plugins پلاگین‌های آیکون به‌روزرسانی حذف плагины значков".contains(search.lowercase()))Action(packText("Icon pack plugins","پلاگین‌های آیکون","Плагины значков"),packText("Install, update or remove","نصب، به‌روزرسانی یا حذف","Установка, обновление и удаление")){go("plugins")}
            val q=UiStrings.searchKey(search)
            if(q.isEmpty()){
                Toggle("Advanced mode",advanced){advanced=it;StudioPrefs.set(this@RenaissanceActivity,"advanced",if(it)1 else 0)}
                Action("Profile Studio",tr(eras.first{it.first==era}.second)+" · "+tr(style.title)){go("profiles")}
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    QuickTile("Appearance","sun",0,Modifier.weight(1f)){go("appearance")}
                    QuickTile("Nexus Prism Engine","layers",1,Modifier.weight(1f)){go("prism")}
                }
            }
            var found=false
            groups.forEach{(group,entries)->
                val rows=entries.filter{(name,desc,dest)->if(q.isEmpty()) advanced||dest in setOf("appearance","brand","identity","prism","styles","time","apply","installed","backup","rescue","academy","changelog","about") else UiStrings.matches("$group ${tr(group)} $name ${tr(name)} $desc ${tr(desc)}",q)}
                if(rows.isNotEmpty()){
                    found=true
                    key(group){GroupPanel(group,rows,forced=q.isNotEmpty())}
                }
            }
            if(q.isEmpty())Action("Nexus Museum", "Aurora  ·  2007"){go("museum")}
            if(!found)Text(tr("No matching settings"),color=supportingInk())
        }
    }
    @Composable private fun Choice(title:String,value:String,pairs:List<Pair<String,String>>,change:(String)->Unit){
        var open by remember{mutableStateOf(false)}
        MenuBackdrop(open)
        val valueText=tr(pairs.firstOrNull{it.first==value}?.second?:value)
        val fill=plate(title.hashCode())
        Surface(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.medium,color=Color(fill),contentColor=mainInk(fill)){
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=6.dp)){
                val availableWidth=maxWidth
                val stack=availableWidth<290.dp || LocalDensity.current.fontScale>1.25f
                val selection:@Composable ()->Unit={
                    Box{
                        TextButton(onClick={open=true}){
                            Text(valueText,style=MaterialTheme.typography.bodyMedium,color=controlInk(fill,skin.primary),textAlign=TextAlign.End)
                            AndroidView(factory={MaterialSkin.Glyph(it,"down",ReadableColors.control(fill,skin.primary))},modifier=Modifier.size(17.dp))
                        }
                        DropdownMenu(shape=RoundedCornerShape(22.dp),containerColor=Color(skin.dialog).copy(alpha=if(glassEnabled).94f else 1f),expanded=open,onDismissRequest={open=false}){
                            pairs.forEach{(key,name)->DropdownMenuItem(text={Text(tr(name),color=mainInk(skin.dialog))},onClick={change(key);open=false})}
                        }
                    }
                }
                if(stack)Column{
                    Text(tr(title),style=MaterialTheme.typography.titleMedium,color=mainInk(fill))
                    selection()
                }else Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    Text(tr(title),modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleMedium,color=mainInk(fill))
                    Box(Modifier.widthIn(max=availableWidth*.52f)){selection()}
                }
            }
        }
    }
    @Composable private fun Toggle(title:String,checked:Boolean,change:(Boolean)->Unit){
        val tint=if(checked)plate(2) else skin.surface
        Surface(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.medium,color=Color(tint),contentColor=mainInk(tint)){
            Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Text(tr(title),Modifier.weight(1f),style=MaterialTheme.typography.titleMedium,color=mainInk(tint))
                Switch(checked=checked,onCheckedChange=change,colors=SwitchDefaults.colors(checkedTrackColor=Color(accent(2)),checkedThumbColor=mainInk(accent(2))))
            }
        }
    }
    @Composable private fun Appearance(){
        var draft by remember{mutableStateOf(prefs.copy())}
        fun edit(change:(AppearancePrefs)->Unit){draft=draft.copy().also(change)}
        var mood by remember{mutableStateOf(personality)}
        var joy by remember{mutableFloatStateOf(intensity.toFloat())}
        var bounce by remember{mutableFloatStateOf(swing.toFloat())}
        var group by rememberSaveable{mutableIntStateOf(0)}
        Column(Modifier.fillMaxSize().background(Color(skin.background)).padding(horizontal=16.dp)){
            PageHeading("Appearance",true)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                listOf("Theme","Typography","Motion","Gallery").forEachIndexed{i,label->
                    FilterChip(selected=group==i,onClick={group=i;touch()},label={Text(tr(label))})
                }
            }
            val saveDraft:()->Unit={
            StudioPrefs.store(this@RenaissanceActivity).edit().putString("personality",mood).putInt("joy",joy.roundToInt()).putInt("swing",bounce.roundToInt()).apply()
            draft.playful=mood=="play"
            applyChanges(draft)}
            key(group){
            val reveal=remember{androidx.compose.animation.core.Animatable(if(motionOK)0f else 1f)}
            LaunchedEffect(Unit){if(motionOK)reveal.animateTo(1f,tween(220,easing=androidx.compose.animation.core.FastOutSlowInEasing))else reveal.snapTo(1f)}
            Column(Modifier.weight(1f).fillMaxWidth().graphicsLayer{alpha=.9f+.1f*reveal.value;translationY=5.dp.toPx()*(1f-reveal.value)}.verticalScroll(rememberScrollState()).padding(vertical=10.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){

            val night=when(draft.mode){"dark"->true;"light"->false;"schedule"->StudioPrefs.scheduledDark();else->(applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES}
            if(group==0){
            val sample=remember(draft.theme,draft.accent,night,draft.pureBlack,draft.signalRed){runCatching{MaterialSkin(this@RenaissanceActivity,night,draft.accentColor(),draft.theme,draft.pureBlack,draft.signalRed)}.getOrDefault(skin)}
            val swatch by androidx.compose.animation.animateColorAsState(Color(sample.surface),if(motionOK)tween(340) else snap(),label="theme preview")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(swatch).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Text(tr(draft.theme.title),color=mainInk(sample.surface,sample.foreground),style=MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    listOf(sample.primary,sample.container,sample.secondary,sample.foreground).forEach{c->Box(Modifier.size(34.dp).background(Color(c),CircleShape))}
                }
            }
            Choice("Theme",if(draft.autoTheme)"auto" else draft.theme.id,listOf("auto" to "Automatic theme")+ThemeProfile.values().map{it.id to it.title}){v->edit{if(v=="auto"){it.autoTheme=true;it.resolveTheme()}else it.chooseTheme(ThemeProfile.from(v,ThemeProfile.NEXUS))}}
            Choice("Visual style",mood,listOf("play" to "Playful","minimal" to "Minimal","night" to "Midnight")){mood=it}
            }
            if(group==2){
            if(mood=="play"){
                Text(tr("Playfulness")+"  "+joy.roundToInt()+"%")
                Slider(joy,{joy=it},valueRange=0f..100f)
            }
            if(mood!="minimal"){
                Text(tr("Dock motion")+"  "+bounce.roundToInt()+"%")
                Slider(bounce,{bounce=it},valueRange=0f..100f)
            }
            }
            if(group==0){
            Choice("Color mode",draft.mode,listOf("system" to "System","light" to "Light","dark" to "Dark","schedule" to "Night schedule")){v->edit{it.mode=v}}
            Choice("Accent color",draft.accent,listOf("dynamic" to "Theme / dynamic","blue" to "Blue","green" to "Green","purple" to "Purple","orange" to "Orange","rose" to "Rose","mono" to "Monochrome")){v->edit{it.accent=v}}
            }
            if(group==1){
            Choice("Language",draft.lang,listOf("system" to "System default","en" to "English","fa" to "Persian","ru" to "Russian")){v->edit{it.lang=v}}
            Choice("Font",draft.font,listOf("auto" to "Recommended","system" to "System default","classic" to "Classic Sans","google" to "Google Sans","shabnam" to "Shabnam","custom" to "Custom font")){v->if(v=="custom"&&!java.io.File(filesDir,"custom-ui-font").isFile()){legacy("appearance")}else edit{it.font=v}}
            }
            if(group==3){
            Choice("Gallery layout",draft.density,listOf("compact" to "Compact","comfortable" to "Comfortable","large" to "Large")){v->edit{it.density=v}}
            }
            if(group==2){
            Choice("Animations",draft.motion,listOf("theme" to "Theme default","swing" to "Swing","smooth" to "Smooth","flow" to "Flow","signal" to "Signal","classic" to "Classic","off" to "Off")){v->edit{it.motion=v}}
            Toggle("Haptic feedback",draft.haptic){v->edit{it.haptic=v}}
            }
            if(group==3){
            Choice("Icon shape preview",draft.shape,listOf("original" to "Original","round" to "Round","rounded" to "Rounded square")){v->edit{it.shape=v}}
            }
            if(group==2){
            Choice("Splash screen",draft.splash,listOf("studio" to "Studio","minimal" to "Minimal","off" to "Off")){v->edit{it.splash=v}}
            }
            if(group==0 && draft.theme==ThemeProfile.VOID){
                Toggle("Dot matrix",draft.dotMatrix){v->edit{it.dotMatrix=v}}
                Toggle("Signal red",draft.signalRed){v->edit{it.signalRed=v}}
                Toggle("Pure black",draft.pureBlack){v->edit{it.pureBlack=v}}
                Toggle("Mono preview",draft.monoPreview){v->edit{it.monoPreview=v}}
            }
            if(group==1)Action("Import font / profile",""){legacy("appearance")}
            if(group==0)Text(tr("Automatic theme")+" · "+tr(AppearancePrefs.deviceTheme().title),style=MaterialTheme.typography.bodySmall)
            }}
            Button(onClick=saveDraft,modifier=Modifier.fillMaxWidth().padding(bottom=dockPadding()).heightIn(min=48.dp)){Text(tr("Save"))}
        }
    }
    @Composable private fun Prism(){
        var sky by remember{mutableStateOf(environment)}
        var hand by remember{mutableStateOf(StudioPrefs.get(this,"hand","center"))}
        var mode by remember{mutableStateOf(StudioPrefs.get(this,"dock","auto"))}
        var blur by remember{mutableStateOf(StudioPrefs.number(this,"blur",8,24).toFloat())}
        var bend by remember{mutableStateOf(StudioPrefs.number(this,"refraction",22,40).toFloat())}
        var opacity by remember{mutableStateOf(StudioPrefs.number(this,"opacity",35,65).toFloat())}
        var renderer by remember{mutableStateOf(glass?.renderer()?:"Off")}
        LaunchedEffect(mode,blur,bend,opacity){
            delay(35)
            val host=this@RenaissanceActivity
            val wanted=StudioPrefs.resolve(host,prefs,mode)
            syncPrism(PrismStyle(wanted,blur.roundToInt(),bend.roundToInt(),opacity.roundToInt()))
            delay(240)
            renderer=glass?.renderer()?:"Off"
        }
        DisposableEffect(Unit){
            onDispose{
                if(!isFinishing && !isDestroyed && !isChangingConfigurations){
                    val ctx=this@RenaissanceActivity
                    syncPrism(PrismStyle.read(ctx,StudioPrefs.dock(ctx,prefs)))
                }
            }
        }
        val savePrism:()->Unit={
            StudioPrefs.store(this@RenaissanceActivity).edit().putString("sky",sky).putString("hand",hand).putString("dock",mode)
                .putInt("blur",blur.roundToInt()).putInt("refraction",bend.roundToInt()).putInt("opacity",opacity.roundToInt()).apply()
            recreate()
        }
        Page("Nexus Prism Engine",footer={Button(onClick=savePrism,modifier=Modifier.fillMaxWidth()){Text(tr("Save"))}}){
            if(dockOff||mode=="off")Text(tr("Save to change navigation placement."))
            Choice("Environment",sky,skies){sky=it}
            Text(tr("Dock renderer")+" · "+tr(renderer),color=supportingInk())
            Choice("Dock position",hand,listOf("left" to "Left","center" to "Center","right" to "Right")){hand=it}
            Text(tr("Slide across the dock and release to switch tabs."),color=supportingInk())
            Choice("Glass style",mode,listOf("auto" to "Automatic","liquid" to "Liquid Glass","frost" to "Frosted Glass","solid" to "Solid Dock","off" to "Off")){mode=it}
            Text(tr("Glass applies to the dock, headers, menus and supported dialogs."),color=supportingInk())
            val resolved=remember(mode){StudioPrefs.resolve(this@RenaissanceActivity,prefs,mode)}
            val live=remember(resolved,blur,bend,opacity){PrismStyle(resolved,blur.roundToInt(),bend.roundToInt(),opacity.roundToInt())}
            var showLens by remember(mode){mutableStateOf(true)}
            if(live.active){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Text(packText("Drag the lens · tap to center","عدسی رو بکش، برای برگشت بزن روش","Перетащите линзу · нажмите для сброса"),Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
                    TextButton(onClick={showLens=!showLens}){Text(if(showLens)packText("Before","قبل","До") else packText("After","بعد","После"))}
                }
                key(resolved,icons.size,dark){
                    AndroidView(factory={ctx->PrismPreview(ctx,live,skin.surface,skin.primary,IntArray(3){NexusPlayful.colors("demo"+it,dark)[0]},icons.take(12).map{it.resource}.toIntArray(),packText("Glass lens","عدسی شیشه‌ای","Стеклянная линза"))},
                        update={it.update(live,showLens)},modifier=Modifier.fillMaxWidth().height(174.dp))
                }
                Column(verticalArrangement=Arrangement.spacedBy(0.dp)){
                    Text(tr("Blur intensity")+" · "+blur.roundToInt());Slider(value=blur,onValueChange={blur=it},valueRange=0f..24f)
                    if(resolved=="liquid"){Text(tr("Refraction")+" · "+bend.roundToInt());Slider(value=bend,onValueChange={bend=it},valueRange=0f..40f)}
                    Text(tr("Glass opacity")+" · "+opacity.roundToInt());Slider(value=opacity,onValueChange={opacity=it},valueRange=0f..65f)
                }
                TextButton(onClick={blur=8f;bend=22f;opacity=35f;showLens=true}){Text(packText("Reset sliders","بازنشانی اسلایدرها","Сбросить параметры"))}
            }else if(mode=="solid"||mode=="off"||mode=="auto"&&prefs.isSteel()){
                FilledTonalButton(onClick={mode="liquid"}){Text(packText("Try Liquid Glass","تست شیشهٔ مایع","Проверить Liquid Glass"))}
            }else Text(packText("Check performance mode, device temperature and Android version to enable glass.","برای فعال شدن شیشه، حالت عملکرد، دمای گوشی و نسخهٔ اندروید رو بررسی کن.","Проверьте режим производительности, температуру и версию Android."))
        }
    }
    @Composable private fun IconDetail(){
        var variant by rememberSaveable(selectedIcon){mutableStateOf(era)}
        val selected=icons.firstOrNull{it.id==selectedIcon}
        val entry=remember(selected,variant){selected?.let{it.copy(resource=resources.getIdentifier(variant+it.id,"drawable",packageName)).takeIf{v->v.resource!=0}?:it}}
        var picking by remember{mutableStateOf(false)}
        val scope=rememberCoroutineScope()
        val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")){uri->
            if(uri!=null&&entry!=null)scope.launch{
                val ok=withContext(Dispatchers.IO){try{val bitmap=BitmapFactory.decodeResource(resources,entry.resource);try{contentResolver.openOutputStream(uri)?.use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}?:false}finally{bitmap.recycle()}}catch(e:Exception){false}}
                Toast.makeText(this@RenaissanceActivity,tr(if(ok)"PNG exported" else "Export failed"),Toast.LENGTH_SHORT).show()
            }
        }
        Page(entry?.label?:"Gallery"){
            if(entry==null){if(loaded)Text(tr("No matching icons"))else LinearProgressIndicator();return@Page}
            val tone by produceState(skin.surface,entry.resource){
                value=withContext(Dispatchers.IO){
                    val tiny=BitmapFactory.decodeResource(resources,entry.resource,BitmapFactory.Options().apply{inSampleSize=16})
                    if(tiny==null)skin.surface else try{
                        var r=0;var g=0;var b=0;var n=0
                        for(y in 0 until tiny.height)for(x in 0 until tiny.width){
                            val c=tiny.getPixel(x,y)
                            if(android.graphics.Color.alpha(c)>150){r+=android.graphics.Color.red(c);g+=android.graphics.Color.green(c);b+=android.graphics.Color.blue(c);n++}
                        }
                        if(n==0)skin.surface else android.graphics.Color.rgb(r/n,g/n,b/n)
                    }finally{tiny.recycle()}
                }
            }
            val hue by androidx.compose.animation.animateColorAsState(Color(tone),if(motionOK)tween(220) else snap(),label="icon tint")
            Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(Brush.radialGradient(listOf(hue.copy(alpha=.58f),Color(skin.surface)))).padding(24.dp),contentAlignment=Alignment.Center){
                Box(Modifier.iconFlight(entry.id).size(156.dp)){
                    if(motionOK)AnimatedContent(targetState=entry.resource,transitionSpec={
                        fadeIn(if(motionOK)tween(170) else snap()) togetherWith fadeOut(if(motionOK)tween(130) else snap())
                    },label="compare"){rid->Image(painterResource(rid),entry.label,Modifier.fillMaxSize())}
                    else Image(painterResource(entry.resource),entry.label,Modifier.fillMaxSize())
                    Glint()
                }
            }
            Text(tr(CategoryGroups.title(entry.category)),color=supportingInk())
            EpochSlider(entry.id)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                eras.forEach{(prefix,name)->
                    val rid=remember(prefix,entry.id){resources.getIdentifier(prefix+entry.id,"drawable",packageName)}
                    if(rid==0)return@forEach
                    Column(Modifier.width(104.dp).clip(MaterialTheme.shapes.medium).background(Color(skin.surface)).then(if(variant==prefix)Modifier.border(2.dp,Color(skin.primary),MaterialTheme.shapes.medium)else Modifier).selectable(variant==prefix,role=Role.RadioButton){variant=prefix;touch()}.padding(9.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        Image(painterResource(rid),tr(name),Modifier.size(52.dp))
                        Text(tr(name),color=mainInk(skin.surface),style=MaterialTheme.typography.labelSmall,textAlign=TextAlign.Center)
                    }
                }
            }
            if(variant!=era)FilledTonalButton(onClick={activateStyle(variant,"gallery")},modifier=Modifier.fillMaxWidth()){Text(tr("Use in gallery and exports"))}
            Button(onClick={toggleFavorite(entry.id)},modifier=Modifier.fillMaxWidth()){Text(tr(if(entry.id in favorites)"Remove from favorites" else "Add to favorites"))}
            FilledTonalButton(onClick={export.launch(entry.id+".png")},modifier=Modifier.fillMaxWidth()){Text(tr("Export PNG"))}
            OutlinedButton(onClick={picking=true},modifier=Modifier.fillMaxWidth()){Text(tr("Add to collection"))}
            if(picking){
                val data=remember{MigrationEngine.obj(StudioPrefs.get(this@RenaissanceActivity,"collections","{}"))}
                var name by remember{mutableStateOf("")}
                fun add(n:String){
                    if(n.isBlank())return
                    val arr=data.optJSONArray(n)?:JSONArray()
                    if((0 until arr.length()).none{arr.optString(it)==entry.id})arr.put(entry.id)
                    data.put(n,arr)
                    StudioPrefs.set(this@RenaissanceActivity,"collections",data.toString())
                    picking=false
                    Toast.makeText(this@RenaissanceActivity,n,Toast.LENGTH_SHORT).show()
                }
                AlertDialog(onDismissRequest={picking=false},title={DialogFrost();Text(tr("Add to collection"))},text={
                    Column(Modifier.verticalScroll(rememberScrollState())){
                        OutlinedTextField(name,{name=it.take(48)},singleLine=true,label={Text(tr("Collection name"))})
                        data.keys().asSequence().toList().sorted().forEach{n->TextButton(onClick={add(n)}){Text(n)}}
                    }
                },confirmButton={TextButton(enabled=name.isNotBlank(),onClick={add(name.trim())}){Text(tr("Create"))}},dismissButton={TextButton(onClick={picking=false}){Text(tr("Cancel"))}})
            }
            Action("Icon Composer","Icon variants · Collections"){legacy("gallery",entry.id)}
        }
    }
    @Composable private fun About(){
        var taps by remember{mutableIntStateOf(0)}
        var egg by remember{mutableStateOf(false)}
        var notices by remember{mutableStateOf(false)}
        Page("About"){
            Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
                var museumHits by remember{mutableIntStateOf(0)}
                Image(painterResource(R.drawable.universal_original),tr("Nexus Retro Icons"),Modifier.size(88.dp).clickable{if(++museumHits>=5){museumHits=0;go("museum")}})
                var logoTaps by remember { mutableIntStateOf(0) }
                var lastTap by remember { mutableLongStateOf(0L) }
                Text("Nexus Icon Studio",style=MaterialTheme.typography.headlineMedium,
                    modifier=Modifier.clickable {
                        val now=android.os.SystemClock.elapsedRealtime()
                        logoTaps=if(now-lastTap<=700L)logoTaps+1 else 1
                        lastTap=now
                        if(logoTaps>=7){logoTaps=0; devSession.lock(); go("dev")}
                    })
                Text("Studio  ·  2.0.2 Borealis",modifier=Modifier.clickable{taps++;if(taps==7){egg=true;taps=0;NexusDiscovery.unlock(this@RenaissanceActivity,"java")}}.padding(14.dp))
                Text(tr("Made by Kiyarash Farhid"))
                Text(tr("Code: GPL-3.0-or-later"))
                Text(tr("Artwork and fonts have separate terms."),textAlign=TextAlign.Center)
                TextButton(onClick={
                    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Telegram","@linuxzte"))
                    Toast.makeText(this@RenaissanceActivity,tr("Telegram ID copied"),Toast.LENGTH_SHORT).show()
                }){Text(tr("Telegram ID: @linuxzte"))}
            }
            Action("Software licenses","Dock by Nexus, adapted from KernelSU"){notices=true}
            if(notices){
                val files=remember{listOf("NOTICE.txt","GPL-3.0.txt","Apache-2.0.txt","ASSET_CREDITS.md","LAWNICONS-NOTICE.txt","fonts/GoogleSans-OFL.txt","fonts/Shabnam-LICENSE.txt","fonts/Liberation-COPYRIGHT.txt")}
                var file by remember{mutableStateOf(files.first())}
                val lines by produceState<List<String>>(emptyList(),file){
                    value=withContext(Dispatchers.IO){assets.open(file).bufferedReader().use{it.readText()}.split("\n\n")}
                }
                AlertDialog(onDismissRequest={notices=false},title={DialogFrost();Text(tr("Software licenses"))},text={
                    Column{
                        Row(Modifier.horizontalScroll(rememberScrollState())){
                            files.forEach{item->TextButton(onClick={file=item}){Text(item.substringAfterLast("/").substringBeforeLast("."),fontWeight=if(item==file)FontWeight.Bold else FontWeight.Normal)}}
                        }
                        key(file){CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
                            LazyColumn(Modifier.heightIn(max=400.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                                items(lines.size){i->Text(lines[i],style=MaterialTheme.typography.bodySmall)}
                            }
                        }}
                    }
                },confirmButton={TextButton(onClick={notices=false}){Text(tr("Close"))}})
            }
            Action("Artwork & source credits","Licenses"){legacy("about")}
            Action("Nexus Diagnostics","Compatibility and integrity checks"){legacy("diagnostics")}
            if(egg)AlertDialog(onDismissRequest={egg=false},title={DialogFrost();Text(tr("The Java Era"))},text={
                Column(horizontalAlignment=Alignment.CenterHorizontally){
                    var flash by remember{mutableStateOf(false)}
                    LaunchedEffect(flash){if(flash){delay(5100);flash=false;egg=false}}
                    AnimatedContent(targetState=flash,label="Archive"){old->
                        if(old) Column(Modifier.fillMaxWidth().background(Color(0xff263143)).padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
                            Text("Nexus Retro 1.0",color=Color.White)
                            Row{icons.take(4).forEach{Image(painterResource(it.resource),null,Modifier.weight(1f).padding(3.dp).background(Color.White))}}
                            Text("Remember where we started?\n400 icons. One crazy idea.\nMade with love by Kiyarash.",color=Color.White,textAlign=TextAlign.Center)
                        }else Box(Modifier.fillMaxWidth().height(190.dp)){
                            AndroidView(factory={JavaEraView(it)},modifier=Modifier.fillMaxSize())
                            Box(Modifier.matchParentSize().pointerInput(Unit){detectTapGestures(onLongPress={touch();flash=true;NexusDiscovery.unlock(this@RenaissanceActivity,"origin")})})
                        }
                    }
                    Text(tr("From 400 icons to Nexus Studio."))
                    Text(tr("Every ending is a new beginning."))
                    Text("Renaissance · Kotlin + Compose")
                }
            },confirmButton={TextButton(onClick={egg=false}){Text(tr("Close"))}})
        }
    }
    private data class AppMatch(val label:String,val component:String,val state:String,val suggestion:String)
    @Composable private fun Installed(){
        val installedScroll=rememberLazyListState()
        LaunchedEffect(installedScroll){snapshotFlow{installedScroll.firstVisibleItemIndex to installedScroll.firstVisibleItemScrollOffset}.collect{refreshLens()}}
        var list by remember{mutableStateOf<List<AppMatch>>(emptyList())}
        var loading by remember{mutableStateOf(true)}
        var missingOnly by remember{mutableStateOf(false)}
        val previous=remember{StudioPrefs.get(this,"lastCoverage","—")}
        var flagged by remember{mutableStateOf(emptyList<String>())}
        LaunchedEffect(icons,refresh){
            if(icons.isEmpty())return@LaunchedEffect
            val lookup=icons.associateBy{it.id}
            val result=withContext(Dispatchers.IO){
                val flags=assets.open("margins.txt").bufferedReader().useLines{lines->lines.mapNotNull{
                    if(if(era.isEmpty())it.startsWith("era") else !it.startsWith(era))return@mapNotNull null
                    val parts=it.split(" ");val id=parts.first().removePrefix(era)
                    if(parts.first()==era+id && id in lookup && parts.drop(1).any{it.toInt() !in 3..14})id else null
                }.toList()}
                val packages=org.json.JSONObject(assets.open(if(era=="erahyper_")"hyper_packages.json" else "packages.json").bufferedReader().use{it.readText()})
                val manual=MigrationEngine.obj(StudioPrefs.get(this@RenaissanceActivity,"manual_mappings","{}"))
                val labels=icons.associateBy{UiStrings.searchKey(it.label)}
                val scan=packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).map{info->
                    val component=keyOf(info);val pkg=info.activityInfo.packageName
                    val name=runCatching{info.loadLabel(packageManager).toString()}.getOrDefault(pkg)
                    val state=when{component in mappings->"Mapped";manual.optString(component) in lookup->"Local suggestion";packages.optString(pkg) in lookup->"Possible activity change";else->"Unmapped"}
                    val key=UiStrings.searchKey(name)
                    val id=mappings[component]?:manual.optString(component).takeIf{it in lookup}?:packages.optString(pkg).takeIf{it in lookup}?:run{
                        labels[key]?.id?:icons.firstOrNull{key.length>2 && it.search.contains(key)}?.id.orEmpty()
                    }
                    AppMatch(name,component,state,id)
                }.distinctBy{it.component}.sortedBy{it.label.lowercase(Locale.ROOT)}
                flags to scan
            }
            flagged=result.first;list=result.second;loading=false
            StudioPrefs.set(this@RenaissanceActivity,"lastCoverage","2.0.2 Borealis · "+list.count{it.state=="Mapped"}+"/"+list.size)
        }
        Column(Modifier.fillMaxSize().prismBackdrop().padding(horizontal=16.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            GlassStack(Modifier.weight(1f).fillMaxWidth(),header={
            PageHeading("Icon Doctor",true)
            Text((if(list.isEmpty())"—" else (100*list.count{it.state=="Mapped"}/list.size).toString()+"%")+" · "+tr("Mapped")+": "+list.count{it.state=="Mapped"}+" · "+tr("Unmapped")+": "+list.count{it.state!="Mapped"})
            Toggle("Only unmapped",missingOnly){missingOnly=it}
            FilledTonalButton(onClick={
                val report=list.filter{it.state!="Mapped"}.joinToString("\n","Nexus Retro 2.0.2 Borealis · ${Build.MODEL} · Android ${Build.VERSION.RELEASE} · $launcherName\n"){it.label+" | "+it.component}
                getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Nexus",report))
                Toast.makeText(this@RenaissanceActivity,tr("Copy"),Toast.LENGTH_SHORT).show()
            },modifier=Modifier.fillMaxWidth()){Text(tr("Copy unmapped"))}
            }){inset->
            if(loading)LinearProgressIndicator(Modifier.padding(top=inset).fillMaxWidth())
            else LazyColumn(state=installedScroll,modifier=Modifier.fillMaxSize(),contentPadding=PaddingValues(top=inset+8.dp,bottom=dockPadding()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                item{
                    Text(tr("Previous scan")+" · "+previous)
                    Text(tr("Margin check")+" · "+(icons.size-flagged.size)+"/"+icons.size)
                    flagged.forEach{id->TextButton(onClick={openIcon(id)}){Text(tr("Review")+" · "+icons.firstOrNull{it.id==id}?.label)}}
                }
                items(list.filter{!missingOnly||it.state!="Mapped"},key={it.component}){app->
                    Surface(shape=MaterialTheme.shapes.medium,color=Color(skin.surface),contentColor=mainInk(skin.surface),modifier=Modifier.fillMaxWidth()){
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(app.label,style=MaterialTheme.typography.titleMedium,color=mainInk(skin.surface));Text(tr(app.state),color=supportingInk(skin.surface));Text(app.component,style=MaterialTheme.typography.bodySmall,color=supportingInk(skin.surface))
                            if(app.state!="Mapped"){
                                icons.firstOrNull{it.id==app.suggestion}?.let{e->
                                    TextButton(onClick={openIcon(e.id)}){Image(painterResource(e.resource),null,Modifier.size(36.dp));Text("  "+tr("Suggested")+" · "+e.label)}
                                }
                                TextButton(onClick={chosenApp=app.component;autoArt=true;go("editor")}){Text(packText("Generate offline","ساخت آیکون آفلاین","Создать офлайн"))}
                            }
                        }
                    }
                }
            }
        }
        }
    }

    private fun packText(en:String,fa:String,ru:String)=when(lang){"fa"->fa;"ru"->ru;else->en}
    @Composable private fun LauncherPackPanel(prefix:String,compact:Boolean=false){
        val edition=LauncherEdition.id(prefix)
        val label=LauncherEdition.label(prefix)
        var current by remember(edition){mutableIntStateOf(-2)}
        val installed=current>=LauncherEdition.target(prefix)
        val upgrade=current in 1 until LauncherEdition.target(prefix)
        var busy by remember(edition){mutableStateOf(false)}
        var message by remember(edition){mutableStateOf("")}
        val scope=rememberCoroutineScope()
        LaunchedEffect(edition,foreground){if(foreground){current=withContext(Dispatchers.IO){LauncherEdition.current(this@RenaissanceActivity,prefix)};if(installed)message=""}}
        Surface(shape=MaterialTheme.shapes.large,color=Color(skin.surface),contentColor=mainInk(skin.surface)){
            Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                if(!compact)Text(packText("Launcher icon pack","پک آیکون لانچر","Набор значков лаунчера"),style=MaterialTheme.typography.titleMedium)
                Text(label,fontWeight=FontWeight.Bold)
                if(edition.isNotEmpty()){
                    val bundled=LauncherEdition.version(prefix)
                    val existing=when(current){37->"2.5.0";38->"2.6.0";40->"3.1.0";34->"2.3.1";else->"#$current"}
                    Text(when{
                        current==-2->"…"
                        current==-1->packText("Signature mismatch","امضای متفاوت","Другая подпись")
                        current==0->packText("Not installed","نصب نشده","Не установлен")+" · "+bundled
                        upgrade->existing+" → "+bundled
                        else->packText("Installed","نصب شده","Установлен")+" · "+existing+" ✓"
                    })
                    if(edition=="hyper")Text(packText("73 icons · Other apps keep their own icons","۷۳ آیکون · سایر برنامه‌ها با آیکون اصلی خودشان","73 значка · остальные значки штатные"),style=MaterialTheme.typography.bodySmall)
                }
                if(!compact && current>=0)Text(if(installed)packText("Installed · select this exact pack in launcher settings","نصب شده · همین پک را در تنظیمات لانچر انتخاب کنید","Установлен · выберите этот набор в лаунчере") else packText("Install or update this pack. Select its exact name in your launcher. Gallery changes alone do not change launcher icons.","پک را نصب یا به‌روز کنید و همین نام را در تنظیمات لانچر انتخاب کنید. تغییر گالری به‌تنهایی آیکون‌های لانچر را عوض نمی‌کند.","Установите или обновите набор и выберите его в лаунчере. Галерея меняется отдельно."),style=MaterialTheme.typography.bodySmall)
                if((upgrade||current==0) && edition.isNotEmpty())Button(enabled=!busy,onClick={
                    if(!LauncherEdition.canInstall(this@RenaissanceActivity)){
                        message=packText("Allow installation from Nexus Icon Studio, then tap Install again.","اجازه نصب از Nexus Icon Studio را بدهید و دوباره نصب را بزنید.","Разрешите установку из Nexus Icon Studio и нажмите снова.")
                        runCatching{LauncherEdition.permission(this@RenaissanceActivity)}.onFailure{message=it.message?:"Settings unavailable"}
                    }else{
                        busy=true;message=""
                        scope.launch {
                            try {
                                val apk=withContext(Dispatchers.IO){LauncherEdition.prepare(this@RenaissanceActivity,prefix)}
                                LauncherEdition.install(this@RenaissanceActivity,apk)
                                message=packText("Confirm installation in Android, then select the pack in your launcher.","در اندروید نصب را تایید کنید و سپس پک را در لانچر انتخاب کنید.","Подтвердите установку Android и выберите набор в лаунчере.")
                            }catch(e:Exception){message=packText("Could not prepare the pack. Please retry.","آماده‌سازی پک ناموفق بود. دوباره تلاش کنید.","Не удалось подготовить набор. Повторите попытку.")}
                            finally{busy=false}
                        }
                    }
                },modifier=Modifier.fillMaxWidth()){Text(if(busy)packText("Preparing verified pack…","در حال آماده‌سازی پک…","Подготовка набора…") else if(upgrade)packText("Update plugin","به‌روزرسانی پلاگین","Обновить плагин") else packText("Install launcher pack","نصب پک لانچر","Установить набор"))}
                if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
                if(message.isNotBlank())Text(message,style=MaterialTheme.typography.bodySmall)
                if(edition.isNotEmpty() && (current>0||current == -1))OutlinedButton(enabled=!busy,onClick={
                    runCatching{LauncherEdition.remove(this@RenaissanceActivity,prefix)}.onFailure{
                        runCatching{startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+LauncherEdition.packageId(prefix))))}.onFailure{message=packText("Open Android app settings","تنظیمات برنامه را در اندروید باز کنید","Откройте настройки Android")}
                    }
                }){Text(packText("Uninstall plugin","حذف پلاگین","Удалить плагин"))}
                if(!compact && installed)FilledTonalButton(onClick={
                    runCatching{startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
                    Toast.makeText(this@RenaissanceActivity,packText("Open icon pack settings in your launcher","تنظیمات آیکون پک لانچر را باز کنید","Откройте настройки значков лаунчера"),Toast.LENGTH_LONG).show()
                },modifier=Modifier.fillMaxWidth()){Text(packText("Open home screen","رفتن به صفحه اصلی","Открыть главный экран"))}
                if(!compact)Text(packText("Nothing: Home screen → Customization → Icon Pack. Choose the name above. Other launchers may use a different menu.","ناثینگ: صفحه اصلی → Customization → Icon Pack. نام بالا را انتخاب کنید. منوی سایر لانچرها ممکن است متفاوت باشد.","Nothing: главный экран → Customization → Icon Pack. Выберите имя выше. В других лаунчерах меню может отличаться."),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    @Composable private fun ApplyPack(){
        Page("Apply pack"){
            Action("All styles",tr(eras.first{it.first==era}.second)){go("styles")}
            if(MtzBuilder.xiaomi(this@RenaissanceActivity)){
                MtzPanel(era,lang)
                if(!MtzBuilder.stock(this@RenaissanceActivity))LauncherPackPanel(era)
                else Text(packText("The Xiaomi system launcher uses Themes. Use an APK pack only with a compatible launcher.","لانچر فابریک شیائومی از Themes استفاده می‌کند. پلاگین APK فقط برای لانچرهای سازگار است.","Штатный лаунчер Xiaomi использует Темы. APK-набор нужен совместимому лаунчеру."))
            }else{
                LauncherPackPanel(era)
                MtzPanel(era,lang)
            }
            Text(tr("Choose the icon pack in your launcher settings. Launcher support varies."))
            Text(tr("Nothing: long-press Home, open Customization, then Icon Pack. Samsung: use Theme Park if supported. ColorOS: check Personalizations or the home launcher icon settings."))
            Text(packText("If your launcher caches icons, switch to default and reselect the chosen pack. Unsupported launchers require manual icons.","اگر لانچر آیکون‌ها را کش کرده، ابتدا پک پیش‌فرض و سپس پک انتخابی را دوباره اعمال کنید. در لانچرهای ناسازگار انتخاب دستی لازم است.","Если лаунчер кэширует значки, выберите стандартный набор и снова нужный набор. Неподдерживаемые лаунчеры требуют ручной настройки."))
            Button(onClick={
                AdaptiveBrandEngine.state(this@RenaissanceActivity).edit().putBoolean("pack_applied",true).apply()
                if(AdaptiveBrandEngine.mode(this@RenaissanceActivity)=="pack" && !AdaptiveBrandEngine.sync(this@RenaissanceActivity,prefs)){Toast.makeText(this@RenaissanceActivity,tr("Icon change failed"),Toast.LENGTH_SHORT).show();return@Button}
                Toast.makeText(this@RenaissanceActivity,tr("Saved"),Toast.LENGTH_SHORT).show()
            },modifier=Modifier.fillMaxWidth()){Text(tr("I selected the pack in my launcher"))}
        }
    }
    @Composable private fun CollectionsScreen(){
        var collection by remember{mutableStateOf<String?>(null)}
        var revision by remember{mutableIntStateOf(0)}
        var adding by remember{mutableStateOf(false)}
        var name by remember{mutableStateOf("")}
        val data=remember(revision,refresh){MigrationEngine.obj(StudioPrefs.get(this@RenaissanceActivity,"collections","{}"))}
        Page("Collections"){
            if(collection==null){
                Button(onClick={adding=true},modifier=Modifier.fillMaxWidth()){Text(tr("New collection"))}
                val names=data.keys().asSequence().toList().sorted()
                names.forEach{n->Action(n,words.icons(data.optJSONArray(n)?.length()?:0,(data.optJSONArray(n)?.length()?:0).toString())){collection=n}}
                Action("Favorites","Saved icons"){selectedCategory=CategoryGroups.FAVORITES;go("gallery")}
                Action("Collections","Export ZIP"){legacy("collections")}
            }else{
                TextButton(onClick={collection=null}){Text(tr("Back"))}
                Text(collection.orEmpty(),style=MaterialTheme.typography.titleLarge)
                val arr=data.optJSONArray(collection.orEmpty())?:JSONArray()
                if(arr.length()==0)Text(tr("Open any gallery icon and add it to a collection."))
                for(i in 0 until arr.length())icons.firstOrNull{it.id==arr.optString(i)}?.let { icon ->
                    Action(icon.label,tr(CategoryGroups.title(icon.category))){openIcon(icon.id)}
                }
            }
            if(adding)AlertDialog(onDismissRequest={adding=false},title={DialogFrost();Text(tr("New collection"))},text={OutlinedTextField(name,{name=it.take(48)},label={Text(tr("Collection name"))},singleLine=true)},confirmButton={
                TextButton(onClick={val n=name.trim();if(n.isNotEmpty()&&!data.has(n)){data.put(n,JSONArray());StudioPrefs.set(this@RenaissanceActivity,"collections",data.toString());revision++};adding=false;name=""}){Text(tr("Create"))}
            },dismissButton={TextButton(onClick={adding=false}){Text(tr("Cancel"))}})
        }
    }
    private val wallColors by lazy {
        val fallback=Color(skin.primary) to Color(0xff8198bc)
        if(Build.VERSION.SDK_INT<27) fallback else runCatching {
            val colors=android.app.WallpaperManager.getInstance(this).getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM)
            if(colors==null)fallback else Color(colors.primaryColor.toArgb()) to Color(colors.secondaryColor?.toArgb()?:skin.primary)
        }.getOrDefault(fallback)
    }
    private val launcherName by lazy {
        runCatching{packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName}.getOrNull()?:"—"
    }
    private val inventory by lazy {
        packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
            .distinctBy{it.activityInfo.packageName+"/"+it.activityInfo.name}.map{it to it.loadLabel(packageManager).toString()}.sortedBy{it.second.lowercase()}
    }
    private fun keyOf(a:android.content.pm.ResolveInfo)=a.activityInfo.packageName+"/"+a.activityInfo.name
    private val regularMappings by lazy{readMappings(R.xml.appfilter)}
    private val miMappings by lazy{readMappings(R.xml.hyper_filter)}
    private val commonMappings by lazy{regularMappings.filterValues{CategoryGroups.supports("era2007_",it)}}
    private val mappings get()=when(era){"erahyper_"->miMappings;""->regularMappings;else->commonMappings}
    private fun readMappings(xml:Int):Map<String,String>{
        val map=HashMap<String,String>()
        val x=resources.getXml(xml)
        try{while(x.eventType!=org.xmlpull.v1.XmlPullParser.END_DOCUMENT){
            if(x.eventType==2 && x.name=="item")map[x.getAttributeValue(null,"component").removePrefix("ComponentInfo{").removeSuffix("}")]=x.getAttributeValue(null,"drawable")
            x.next()
        }}finally{x.close()}
        return map
    }
    @Composable private fun Welcome(){
        var sky by remember{mutableStateOf(environment)}
        var fly by remember{mutableStateOf(false)}
        LaunchedEffect(Unit){delay(150);fly=true}
        val distance by animateFloatAsState(if(fly||!motionOK)0f else 8f,if(motionOK)tween(280) else snap(),label="Logo")
        val count by produceState("…"){
            value=withContext(Dispatchers.IO){runCatching{inventory.count{keyOf(it.first) in mappings}.toString()+" / "+inventory.size}.getOrDefault("—")}
        }
        fun finish(save:Boolean){
            StudioPrefs.set(this,"welcomed",1);showWelcome=false
            if(save && sky!=environment){
                StudioPrefs.set(this,"sky",sky)
                StudioPrefs.set(this,"personality",when(sky){"night"->"night";else->"play"})
                recreate()
            }
        }
        AlertDialog(onDismissRequest={finish(false)},title={Text("Nexus Icon Studio")},text={
            Column(Modifier.verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
                Box(Modifier.size(110.dp),contentAlignment=Alignment.Center){
                    Image(painterResource(R.drawable.universal_original),null,Modifier.size(86.dp).graphicsLayer{translationY=distance.dp.toPx();rotationZ=0f}.clip(RoundedCornerShape(24.dp)))
                }
                Text(tr("Choose your backdrop"),textAlign=TextAlign.Center)
                Text(tr("Mapped")+" · "+count)
                Choice("Environment",sky,skies){sky=it}
            }
        },confirmButton={TextButton(onClick={finish(true)}){Text(tr("Start"))}},dismissButton={TextButton(onClick={finish(false)}){Text(tr("Skip"))}})
    }
    private fun activateStyle(id:String,destination:String){
        val next=StudioPrefs.validEra(id)
        if(next==era){if(destination!=screen)go(destination);return}
        StudioPrefs.store(this).edit().putString("era",next).putString("previous_style",era).putString("category","All").apply()
        if(AdaptiveBrandEngine.mode(this)=="pack"&&!AdaptiveBrandEngine.sync(this,prefs))Toast.makeText(this,tr("Icon change failed"),Toast.LENGTH_SHORT).show()
        appearanceFingerprint=fingerprint(prefs)
        selectedCategory="All";query="";selectedIcon=null;lastFilter=null
        if(next!=era){
            era=next
            icons=emptyList();loaded=false;error=false
            cache.evictAll()
            refresh++
        }
        go(destination)
    }
    private data class PinTarget(val component:String,val label:String,val res:Int)
    @Composable private fun PinBoard(){
        var filter by rememberSaveable{mutableStateOf("")}
        var busy by remember{mutableStateOf(false)}
        var status by remember{mutableStateOf("")}
        val scope=rememberCoroutineScope()
        val manager=if(Build.VERSION.SDK_INT>=26)getSystemService(android.content.pm.ShortcutManager::class.java) else null
        val supported=Build.VERSION.SDK_INT>=26 && manager?.isRequestPinShortcutSupported==true
        val targets by produceState<List<PinTarget>?>(null,icons){
            if(icons.isEmpty())return@produceState
            value=withContext(Dispatchers.IO){
                val index=icons.associateBy{it.id}
                val manual=MigrationEngine.obj(StudioPrefs.get(this@RenaissanceActivity,"manual_mappings","{}"))
                val packages=org.json.JSONObject(assets.open(if(era=="erahyper_")"hyper_packages.json" else "packages.json").bufferedReader().use{it.readText()})
                inventory.mapNotNull{(info,label)->
                    val key=keyOf(info)
                    val id=manual.optString(key).takeIf{it in index}?:mappings[key]?:packages.optString(info.activityInfo.packageName)
                    index[id]?.let{PinTarget(key,label.ifBlank{info.activityInfo.packageName},it.resource)}
                }
            }
        }
        val visible=remember(targets,filter){targets.orEmpty().filter{it.label.contains(filter,true)||it.component.contains(filter,true)}}
        fun install(target:PinTarget?,bulk:Boolean){
            if(Build.VERSION.SDK_INT<26||manager==null||busy)return
            busy=true;status=""
            scope.launch{
                try{
                    status=withContext(Dispatchers.IO){
                        val pins=manager.pinnedShortcuts.map{it.id}.toSet()
                        val chosen=if(bulk)targets.orEmpty().filter{"nx:"+it.component in pins} else listOfNotNull(target)
                        if(chosen.isEmpty())return@withContext "No saved Nexus shortcuts"
                        val changes=chosen.map{a->
                            val launch=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(requireNotNull(ComponentName.unflattenFromString(a.component))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            android.content.pm.ShortcutInfo.Builder(this@RenaissanceActivity,"nx:"+a.component)
                                .setShortLabel(a.label).setIntent(launch)
                                .setIcon(android.graphics.drawable.Icon.createWithResource(this@RenaissanceActivity,a.res)).build()
                        }
                        if(bulk||changes.first().id in pins){
                            if(manager.updateShortcuts(changes))"Shortcuts updated" else "Try again later"
                        }else if(manager.requestPinShortcut(changes.first(),null))"Confirm in your launcher" else "Shortcut unavailable"
                    }
                }catch(e:Exception){status="Shortcut unavailable"}finally{busy=false}
            }
        }
        Column(Modifier.fillMaxSize().prismBackdrop().padding(horizontal=16.dp).padding(bottom=dockPadding()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            PageHeading("Home shortcuts",true)
            Text(tr(eras.first{it.first==era}.second),style=MaterialTheme.typography.titleLarge)
            if(!supported){Text(tr("Shortcut unavailable"));TextButton(onClick={selectGallery()}){Text(tr("Gallery"))}}
            else{
                Text(tr("Tap an app to pin it. Update changes only shortcuts made here."),style=MaterialTheme.typography.bodySmall)
                FilledTonalButton(enabled=!busy&&!targets.isNullOrEmpty(),onClick={install(null,true)}){Text(tr("Update pinned icons"))}
                if(status.isNotEmpty())Text(tr(status),style=MaterialTheme.typography.bodySmall)
                Search(filter,"Search apps"){filter=it}
                if(targets==null||busy)LinearProgressIndicator(Modifier.fillMaxWidth())
                if(targets!=null&&visible.isEmpty())Text(tr("No matching icons"))
                LazyColumn(Modifier.weight(1f)){
                    items(visible,key={it.component}){a->
                        Row(Modifier.fillMaxWidth().clickable(enabled=!busy){install(a,false)}.padding(vertical=7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            Image(painterResource(a.res),null,Modifier.size(48.dp))
                            Text(a.label,Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
                            Text("+",fontSize=24.sp)
                        }
                    }
                }
            }
        }
    }
    @Composable private fun TimeMachine(historic:Boolean=true){
        val choices=eras.filter{it.first.startsWith("era20")==historic}
        val trial=choices.find{it.first==era}?.first?:choices.first().first
        val samples=remember(trial,sampleRevision){savedSamples(trial)}
        Page(if(historic)"Timeline" else "Icon styles"){
            Showcase(trial,samples)
            if(historic){
                EpochSlider(demoIds[2])
            }
            Text(packText("Tap a style to save it in Studio. Apply it separately in your launcher.","برای ذخیره در استودیو روی سبک بزن. اعمال روی لانچر جداست.","Нажмите стиль для сохранения. В лаунчере примените отдельно."),color=supportingInk(),style=MaterialTheme.typography.bodyMedium)
            choices.forEach{(id,name)->
                val chosen=era==id
                val fill by androidx.compose.animation.animateColorAsState(Color(if(chosen)skin.container else skin.surface),if(motionOK)tween(290)else snap(),label="selected finish")
                Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(fill).selectable(chosen,role=Role.RadioButton){activateStyle(id,screen);touch()}.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Image(painterResource(resources.getIdentifier(id+"ic_phone_camera_uncropped","drawable",packageName)),null,Modifier.size(44.dp))
                    Text(tr(name),Modifier.weight(1f),color=mainInk(if(chosen)skin.container else skin.surface),style=MaterialTheme.typography.titleMedium)
                    RadioButton(selected=chosen,onClick=null)
                }
            }
            val prev=StudioPrefs.get(this@RenaissanceActivity,"previous_style","?")
            if(prev!=era && eras.any{it.first==prev})TextButton(onClick={activateStyle(prev,if(prev.startsWith("era20"))"time" else "styles")}){Text(packText("Restore","بازگردانی","Вернуть")+" · "+tr(eras.first{it.first==prev}.second))}
            if(!historic)ExploreEnd()
            if(!historic)Action("Timeline","2007 · 2010 · 2012 · 2026"){go("time")}
            Button(onClick={activateStyle(trial,"gallery")},modifier=Modifier.fillMaxWidth()){Text(tr("Use in gallery and exports"))}
            FilledTonalButton(onClick={activateStyle(trial,"pins")},modifier=Modifier.fillMaxWidth()){Text(tr("Home shortcuts"))}
            if(MtzBuilder.xiaomi(this@RenaissanceActivity)){
                MtzPanel(trial,lang)
                if(!MtzBuilder.stock(this@RenaissanceActivity))LauncherPackPanel(trial)
            }else LauncherPackPanel(trial)
            TextButton(enabled=loaded && trial==era,onClick={shuffleSamples()}){Text(tr("Surprise me"))}
        }
    }
    @Composable private fun History(){
        Page("Release Vault"){
            Text("2.0.2   /   Borealis",style=MaterialTheme.typography.headlineSmall)
            Text(packText("Simplified Home and style navigation","ساده‌سازی خانه و انتخاب سبک","Упрощена навигация по стилям"))
            HorizontalDivider()
            Text("2.0.1   /   Borealis",style=MaterialTheme.typography.headlineSmall)
            Text(packText("Color cards and new icons in Settings","کارت‌های رنگی و آیکون‌های جدید تنظیمات","Цветные карточки и значки настроек"))
            HorizontalDivider()
            Text("2.0.0   /   Borealis",style=MaterialTheme.typography.headlineSmall)
            Text(packText("2,000 new Original icons · Style-aware backups, MTZ and Icon Doctor · Safer wallpaper imports","۲٬۰۰۰ آیکون جدید در Original · اصلاح بکاپ، MTZ و تشخیص آیکون‌ها برای هر سبک · بهبود بارگذاری تصویر","2 000 новых значков Original · Исправления экспорта, диагностики и загрузки обоев"))
            TextButton(onClick={activateStyle("","home");selectGallery("Borealis 2000")}){Text("Borealis 2000")}
            HorizontalDivider()
            Text("1.0.2   /   Aurora",style=MaterialTheme.typography.headlineSmall)
            Text("Discover · Dock lighting")
            HorizontalDivider()
            Text("1.0.1   /   Aurora",style=MaterialTheme.typography.headlineSmall)
            Text("Aurora 4000 · Liquid lens")
            TextButton(onClick={activateStyle("","home");selectGallery("Aurora 4000")}){Text("Aurora 4000")}
            HorizontalDivider()
            Text("1.0   /   Aurora",style=MaterialTheme.typography.headlineSmall)
            Text("Reboot · Liquid navigation · Icon DNA · Adaptive effects")
            HorizontalDivider()
            Text("Legacy   /   1.0 – 3.4.0",style=MaterialTheme.typography.titleLarge)
            listOf("3.4.0" to "Glass dock · New splash · Faster style switching","3.3.1" to "8 app fixes · All styles","3.3.0" to "Auto-save","3.2.0" to "Motion polish","3.1.0" to "MTZ · Launcher compatibility","3.0 Hotfix" to "Prism","2.6.0" to "Xiaomi · Plugins","2.5.0" to "Hyper · Mono","2.3.1" to "Nexus Icon Studio","2.3.0" to "Nexus Universal","2.2.0" to "All styles","2.1.0" to "Nexus Hyper 4 · Nexus Mono","2.0.1" to "Profile Studio","2.0.0" to "Timeline","2.0 RC6 · 1,500" to "Copypus · Maglev","2.0 RC5" to "Liquid Glass","1.99" to "The Java Era","1.7 · 1,037" to "Collections","1.0 · 400" to "Original").forEach{(v,n)->
                Text(v,style=MaterialTheme.typography.titleMedium);Text(tr(n));HorizontalDivider()
            }
            Button(onClick={selectGallery(CategoryGroups.NEW)}){Text(tr("What's new"))}
        }
    }
    private fun savePicture(uri:android.net.Uri,image:Bitmap,zip:Boolean):Boolean=runCatching{
        contentResolver.openOutputStream(uri)?.use{out->
            if(zip)java.util.zip.ZipOutputStream(out).use{z->z.putNextEntry(java.util.zip.ZipEntry("Nexus.png"));check(image.compress(Bitmap.CompressFormat.PNG,100,z));z.closeEntry()}
            else check(image.compress(Bitmap.CompressFormat.PNG,100,out))
        }?:error("No output")
        true
    }.getOrDefault(false)
    @Composable private fun SavePicture(image:Bitmap?,zip:Boolean=false,overlay:Bitmap?=null,amount:Float=0f){
        val scope=rememberCoroutineScope()
        val picker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(if(zip)"application/zip" else "image/png")){uri->
            if(uri!=null&&image!=null)scope.launch{
                val ok=withContext(Dispatchers.IO){
                    val output=if(overlay==null)image else image.copy(Bitmap.Config.ARGB_8888,true).also{
                        val c=android.graphics.Canvas(it);c.clipRect(0,0,(it.width*amount).toInt(),it.height);c.drawBitmap(overlay,0f,0f,null)
                    }
                    savePicture(uri,output,zip)
                }
                Toast.makeText(this@RenaissanceActivity,tr(if(ok)"Saved" else "Export failed"),Toast.LENGTH_SHORT).show()
            }
        }
        FilledTonalButton(enabled=image!=null,onClick={picker.launch(if(zip)"Nexus.zip" else "Nexus.png")}){Text(if(zip)"ZIP" else "PNG")}
    }
    @Composable private fun Editor(){
        val apps by produceState<List<Pair<android.content.pm.ResolveInfo,String>>>(emptyList()){value=withContext(Dispatchers.IO){inventory}}
        var search by rememberSaveable{mutableStateOf("")}
        val app=apps.find{keyOf(it.first)==chosenApp}?:apps.firstOrNull()
        var gloss by rememberSaveable{mutableFloatStateOf(StudioPrefs.number(this,"edit_gloss",50,100).toFloat())}
        var corners by rememberSaveable{mutableFloatStateOf(StudioPrefs.number(this,"edit_corners",74,100).toFloat())}
        var size by rememberSaveable{mutableFloatStateOf(StudioPrefs.number(this,"edit_size",84,100).toFloat())}
        var shade by rememberSaveable{mutableFloatStateOf(StudioPrefs.number(this,"edit_shade",40,100).toFloat())}
        var frame by rememberSaveable{mutableStateOf(StudioPrefs.get(this,"edit_frame","metal"))}
        SideEffect{val sp=StudioPrefs.store(this);if(sp.getString("edit_frame","")!=frame||listOf("gloss" to gloss,"corners" to corners,"size" to size,"shade" to shade).any{sp.getInt("edit_"+it.first,-1)!=it.second.roundToInt()})sp.edit().putString("edit_frame",frame).putInt("edit_gloss",gloss.roundToInt()).putInt("edit_corners",corners.roundToInt()).putInt("edit_size",size.roundToInt()).putInt("edit_shade",shade.roundToInt()).apply()}
        val original by key(app){produceState<Bitmap?>(null,app){
            value=null
            value=withContext(Dispatchers.IO){runCatching{app?.let{IconWorkshop.fromDrawable(it.first.loadIcon(packageManager))}}.getOrNull()}
        }
        }
        var body by rememberSaveable(era){mutableIntStateOf(epoch())}
        var depth by rememberSaveable(era){mutableIntStateOf(epoch())}
        val accents=listOf(0xff239ede.toInt(),0xffa35e32.toInt(),0xff95aac2.toInt(),0xff8167f5.toInt(),0xfffe804d.toInt(),0xff999999.toInt(),0)
        var shadeId by rememberSaveable(era){mutableIntStateOf(if(wallpaperInk!=0)7 else epoch())}
        val pigment=if(shadeId==7)wallpaperInk else accents[shadeId]
        val custom by key(app,original,autoArt,body,depth,pigment,gloss,corners,size,shade,frame){
            produceState<Bitmap?>(null){
                val source=original?:return@produceState
                delay(48)
                value=withContext(Dispatchers.Default){
                    if(autoArt)AuroraArt.mix(source,body,depth,pigment)
                    else IconWorkshop.styled(source,corners.toInt(),gloss.toInt(),size.toInt(),shade.toInt(),frame)
                }
            }
        }
        Page("Retro Studio"){
            Box(Modifier.size(122.dp).align(Alignment.CenterHorizontally)){
                custom?.let{Image(it.asImageBitmap(),app?.second,Modifier.fillMaxSize());Glint()}
            }
            Row(verticalAlignment=Alignment.CenterVertically){Text("Icon DNA",Modifier.weight(1f));Switch(checked=autoArt,onCheckedChange={autoArt=it})}
            if(autoArt){
                val names=epochs.mapIndexed{i,v->i.toString() to v}
                Choice(packText("Body","بدنه","Форма"),body.toString(),names){body=it.toInt()}
                Choice("Shadow",depth.toString(),names){depth=it.toInt()}
                Choice(packText("Palette","رنگ‌بندی","Палитра"),shadeId.toString(),if(wallpaperInk!=0)names+("7" to tr("Wallpaper")) else names){shadeId=it.toInt()}
            }
            Search(search,"Search apps"){search=it}
            val picks=(listOfNotNull(app)+apps.filter{it.second.contains(search,true)||keyOf(it.first).contains(search,true)}).distinctBy{keyOf(it.first)}
            if(search.isNotEmpty()&&picks.none{it.second.contains(search,true)||keyOf(it.first).contains(search,true)})Text(tr("No matching icons"))
            if(picks.isNotEmpty())Choice("App",app?.let{keyOf(it.first)}?:"",picks.map{keyOf(it.first) to it.second}){chosenApp=it;StudioPrefs.set(this@RenaissanceActivity,"edited_app",it);search=""}
            Text(app?.second?:"…")
            if(!autoArt){
            Choice("Frame",frame,listOf("metal" to "Steel","glass" to "Glass","classic" to "Classic")){frame=it}
            Text(tr("Gloss"));Slider(gloss,{gloss=it},valueRange=0f..100f)
            Text(tr("Corner radius"));Slider(corners,{corners=it},valueRange=0f..100f)
            Text(tr("Icon size"));Slider(size,{size=it},valueRange=45f..100f)
            Text(tr("Shadow"));Slider(shade,{shade=it},valueRange=0f..100f)
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){SavePicture(custom);SavePicture(custom,true)}
            if(Build.VERSION.SDK_INT>=26 && custom!=null && app!=null){
                val manager=getSystemService(android.content.pm.ShortcutManager::class.java)
                if(manager?.isRequestPinShortcutSupported==true)Button(onClick={
                    runCatching{
                        val launch=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(ComponentName.unflattenFromString(keyOf(app.first))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        val shortcut=android.content.pm.ShortcutInfo.Builder(this@RenaissanceActivity,"retro-"+java.util.UUID.randomUUID()).setShortLabel(app.second).setIcon(android.graphics.drawable.Icon.createWithBitmap(checkNotNull(custom))).setIntent(launch).build()
                        check(manager.requestPinShortcut(shortcut,null))
                    }.onFailure{Toast.makeText(this@RenaissanceActivity,tr("Export failed"),Toast.LENGTH_SHORT).show()}
                }){Text(tr("Pin shortcut"))}
            }
        }
    }
    private fun previewLayer(grid:String,wall:Bitmap?,after:Boolean,library:Map<String,IconEntry>,size:Int):Bitmap{
        val result=Bitmap.createBitmap(900,1530,Bitmap.Config.ARGB_8888)
        val c=android.graphics.Canvas(result)
        val p=android.graphics.Paint(3)
        c.drawColor(0xff243952.toInt())
        if(wall!=null){
            val scale=maxOf(900f/wall.width,1530f/wall.height)
            val dx=(900-wall.width*scale)/2;val dy=(1530-wall.height*scale)/2
            c.drawBitmap(wall,null,android.graphics.RectF(dx,dy,900-dx,1530-dy),p)
        }
        val cols=grid.first().digitToInt();val rows=grid.last().digitToInt()
        val apps=inventory.sortedByDescending{keyOf(it.first) in mappings}.take(cols*rows)
        p.textSize=28f;p.textAlign=android.graphics.Paint.Align.CENTER;p.setShadowLayer(5f,0f,2f,android.graphics.Color.BLACK)
        val rad=size*1.12f
        apps.forEachIndexed{i,(app,label)->
            val x=(i%cols+.5f)*900/cols;val y=(i/cols+.5f)*1490/rows
            val entry=library[mappings[keyOf(app)]]
            val bmp=runCatching{if(after&&entry!=null)BitmapFactory.decodeResource(resources,entry.resource) else IconWorkshop.fromDrawable(app.loadIcon(packageManager))}.getOrNull()
            if(bmp!=null){
                if(after && wallpaperInk!=0)p.colorFilter=android.graphics.PorterDuffColorFilter((wallpaperInk and 0xffffff) or 0x66000000,android.graphics.PorterDuff.Mode.SRC_ATOP)
                c.drawBitmap(bmp,null,android.graphics.RectF(x-rad,y-rad,x+rad,y+rad),p)
                p.colorFilter=null
                p.color=android.graphics.Color.WHITE
                c.drawText(android.text.TextUtils.ellipsize(label,android.text.TextPaint(p),870f/cols,android.text.TextUtils.TruncateAt.END).toString(),x,y+rad+31,p)
            }
        }
        return result
    }
    @Composable private fun HomePreview(){
        var grid by rememberSaveable{mutableStateOf(StudioPrefs.get(this,"grid211","4×6").takeIf{it in listOf("4×6","5×6","5×7")} ?: "4×6")}
        var split by rememberSaveable{mutableFloatStateOf(StudioPrefs.number(this,"preview_split",50,100)/100f)}
        var size by rememberSaveable{mutableFloatStateOf(40f+StudioPrefs.number(this,"preview_size",14,24))}
        val file=remember{android.util.AtomicFile(java.io.File(filesDir,"home-preview.png"))}
        var wall by remember{mutableStateOf<Bitmap?>(null)}
        var reading by remember{mutableStateOf(true)}
        LaunchedEffect(Unit){
            wall=withContext(Dispatchers.IO){runCatching{file.openRead().use{BitmapFactory.decodeStream(it)}}.getOrNull()}
            reading=false
        }
        val scope=rememberCoroutineScope()
        val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
            if(uri!=null)scope.launch{
                reading=true
                try{
                    wall=withContext(Dispatchers.IO){
                        val b=IconWorkshop.read(contentResolver,uri)
                        val stream=file.startWrite()
                        try{
                            check(b.compress(Bitmap.CompressFormat.PNG,100,stream))
                            file.finishWrite(stream)
                        }catch(t:Throwable){file.failWrite(stream);throw t}
                        b
                    }
                    wallpaperInk=0
                    StudioPrefs.set(this@RenaissanceActivity,"wallInk",0)
                }catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){Toast.makeText(this@RenaissanceActivity,tr("Could not decode icon"),Toast.LENGTH_SHORT).show()}
                finally{reading=false}
            }
        }
        val extracted by produceState(0,wall){value=0;wall?.let{value=withContext(Dispatchers.Default){AuroraArt.palette(it)}}}
        val pair by produceState<Pair<Bitmap,Bitmap>?>(null,grid,wall,icons,size,wallpaperInk){
            value=null;delay(180)
            if(icons.isNotEmpty())value=withContext(Dispatchers.IO){
                val lib=icons.associateBy{it.id}
                previewLayer(grid,wall,false,lib,size.toInt()) to previewLayer(grid,wall,true,lib,size.toInt())
            }
        }
        Page("Home Preview"){
            Choice("Grid",grid,listOf("4×6","5×6","5×7").map{it to it}){grid=it;StudioPrefs.set(this@RenaissanceActivity,"grid211",it)}
            if(pair!=null)pair?.let{(a,b)->
                Box(Modifier.height(364.dp).aspectRatio(900f/1530f).align(Alignment.CenterHorizontally)){
                    Image(a.asImageBitmap(),tr("Home Preview"),Modifier.fillMaxSize())
                    Image(b.asImageBitmap(),null,Modifier.fillMaxSize().drawWithContent{clipRect(right=this.size.width*split){this@drawWithContent.drawContent()}})
                }
            }
            else LinearProgressIndicator()
            Text(tr("Before / After")+" · "+(100*split).roundToInt()+"%")
            Slider(split,{split=it},onValueChangeFinished={StudioPrefs.set(this@RenaissanceActivity,"preview_split",(split*100).roundToInt())})
            Text(tr("Icon size"));Slider(size,{size=it},valueRange=40f..64f,onValueChangeFinished={StudioPrefs.set(this@RenaissanceActivity,"preview_size",size.toInt()-40)})
            SavePicture(pair?.first,overlay=pair?.second,amount=split)
            Button(enabled=!reading,onClick={picker.launch("image/*")}){Text(tr("Choose wallpaper"))}
            if(Build.VERSION.SDK_INT>=27)TextButton(onClick={
                wallpaperInk=wallColors.first.toArgb()
                StudioPrefs.set(this@RenaissanceActivity,"wallInk",wallpaperInk)
            }){Text(packText("Use system wallpaper color","استفاده از رنگ پس‌زمینه گوشی","Цвет системных обоев"))}
            if(extracted!=0)Row(verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.size(30.dp).background(Color(extracted),CircleShape))
                TextButton(onClick={wallpaperInk=if(wallpaperInk==extracted)0 else extracted
                    StudioPrefs.set(this@RenaissanceActivity,"wallInk",wallpaperInk)
                }){Text(if(wallpaperInk==extracted)tr("Reset") else packText("Use in preview & Icon DNA","اعمال روی پیش‌نمایش و Icon DNA","Цвет обоев для Icon DNA"))}
            }
            TextButton(enabled=!reading,onClick={file.delete();wall=null;wallpaperInk=0;StudioPrefs.set(this@RenaissanceActivity,"wallInk",0)}){Text(tr("Reset wallpaper"))}
            Text(tr("Preview only. Your actual launcher is not changed."))
        }
    }
}
