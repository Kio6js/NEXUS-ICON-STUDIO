// SPDX-License-Identifier: GPL-3.0-or-later
package io.nexus.retroicons

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal object NexusDiscovery {
    val ids=listOf("quantum","1987","java","pocket","budget","mono","dev","origin","desktop","candy","ru","zero","gold")
    fun read(context: Context): Set<String> = context.getSharedPreferences("nexus_discovery",Context.MODE_PRIVATE)
        .getStringSet("found",emptySet())?.toSet()?:emptySet()
    fun unlock(context:Context,id:String):Set<String>{
        if(id !in ids) return read(context)
        var found=read(context)+id
        if(found.containsAll(ids.dropLast(1))) found=found+"gold"
        context.getSharedPreferences("nexus_discovery",Context.MODE_PRIVATE).edit().putStringSet("found",found).apply()
        return found
    }
}
private data class Capsule(val id:String,val en:String,val fa:String,val ru:String,val glyph:String,val accent:Color)
private val capsules=listOf(
    Capsule("1987","Memory cartridge","کارت حافظه","Картридж памяти","87",Color(0xfff4b56f)),
    Capsule("java","Old workshop","کارگاه قدیمی","Старая мастерская","☕",Color(0xffefb38f)),
    Capsule("pocket","Pocket galaxy","کهکشان جیبی","Карманная галактика","✦",Color(0xff9cd6fc)),
    Capsule("budget","Studio accounting","حسابداری استودیو","Бюджет студии","$",Color(0xff9be9ab)),
    Capsule("mono","Silent signal","سیگنال خاموش","Тихий сигнал","••",Color(0xffe9e9ed)),
    Capsule("dev","Debug console","کنسول آزمایشی","Отладочная консоль",">_",Color(0xffb1f0d4)),
    Capsule("origin","First sketches","اولین طرح‌ها","Первые эскизы","400",Color(0xffffcb9d)),
    Capsule("desktop","Desktop archive","آرشیو دسکتاپ","Архив рабочего стола","▦",Color(0xffa4c4fa)),
    Capsule("candy","Celebration","جشن کوچک","Праздник","✿",Color(0xfff5adc7)),
    Capsule("ru","Language station","ایستگاه زبان","Языковая станция","Я",Color(0xffc1c3ff)),
    Capsule("zero","Archive checksum","امضای آرشیو","Контрольная сумма","0",Color(0xffbec7d1))
)
@Composable internal fun NexusOrbit(context: Context, lang:String, onJava:()->Unit, onBack:()->Unit){
    fun t(en:String,fa:String,ru:String)=when(lang){"fa"->fa;"ru"->ru;else->en}
    var found by remember { mutableStateOf(NexusDiscovery.read(context)) }
    var selected by rememberSaveable { mutableStateOf("") }
    var pocket by rememberSaveable { mutableIntStateOf(0) }
    var code by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var candy by rememberSaveable { mutableIntStateOf(0) }
    var showGold by rememberSaveable { mutableStateOf(false) }
    fun unlock(id:String){found=NexusDiscovery.unlock(context,id)}
    val titleColor=Color(0xfff6f7ff)
    val starColors=listOf(Color(0xffd2e6ff),Color(0xfffbcefa),Color.White)
    val stars=remember{List(88){Triple(Random(it*47+13).nextFloat(),Random(it*57+91).nextFloat(),1f+(it%4)*.45f)}}
    Box(Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(listOf(Color(0xff07152a),Color(0xff332653),Color(0xff17213e))))) {
        Canvas(Modifier.matchParentSize()){
            stars.forEachIndexed{i,(x,y,r)->drawCircle(starColors[i%3].copy(alpha=.35f+(i%6)*.1f),r.dp.toPx(),Offset(x*size.width,y*size.height))}
            val c=Offset(size.width*.5f,size.height*.35f)
            val a=size.minDimension*.22f
            drawCircle(Brush.radialGradient(listOf(Color(0xff89c8ff),Color(0xff5844a5),Color.Transparent),c,a*1.8f),a*1.8f,c)
            drawCircle(Color(0xffd4ecff).copy(alpha=.6f),a*1.1f,c,style=Stroke(1.5.dp.toPx()))
            drawCircle(Color(0xffa4d3ff).copy(alpha=.35f),a*1.36f,c,style=Stroke(1.dp.toPx()))
            for(i in 0..5){
                val angle=i*PI/3
                drawCircle(starColors[i%3],3.dp.toPx(),Offset(c.x+(cos(angle)*a*1.36).toFloat(),c.y+(sin(angle)*a*1.36).toFloat()))
            }
            drawCircle(Brush.radialGradient(listOf(Color.White,Color(0xff80b7ef),Color(0xff272e67)),c,a),a,c)
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("Quantum Engine",color=titleColor,fontSize=25.sp,fontWeight=FontWeight.Bold)
            Button(onClick={
                unlock("quantum")
                val intent=Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
                runCatching{context.startActivity(intent)}.onFailure{
                    Toast.makeText(context,t("No video player available","پخش‌کننده در دسترس نیست","Нет приложения для видео"),Toast.LENGTH_SHORT).show()
                }
            },colors=ButtonDefaults.buttonColors(containerColor=Color(0xffe3e9ff),contentColor=Color(0xff192342)),modifier=Modifier.fillMaxWidth()){
                Text(t("Activate","فعال‌سازی","Активировать"))
            }
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){
            Text(t("Discovery archive","آرشیو کشف‌ها","Архив открытий"),style=MaterialTheme.typography.titleLarge)
            Text(t("Every capsule holds a secret.","هر کپسول یه راز داره.","В каждой капсуле секрет."),style=MaterialTheme.typography.bodySmall)
        }
        Text("${found.size} / ${NexusDiscovery.ids.size}",fontWeight=FontWeight.Bold)
    }
    LinearProgressIndicator(progress={found.size.toFloat()/NexusDiscovery.ids.size},modifier=Modifier.fillMaxWidth().height(6.dp).clip(CircleShape))
    capsules.chunked(2).forEach{pair->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            pair.forEach { cap ->
                val opened=cap.id in found
                Surface(Modifier.weight(1f).heightIn(min=108.dp).clickable{
                    selected=cap.id;message="";code="";pocket=0;candy=0
                },shape=RoundedCornerShape(23.dp),color=MaterialTheme.colorScheme.surfaceVariant){
                    Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Box(Modifier.size(36.dp).clip(CircleShape).background(cap.accent),contentAlignment=Alignment.Center){
                            Text(if(opened)cap.glyph else "?",color=Color(0xff18212e),fontWeight=FontWeight.Bold)
                        }
                        Text(t(cap.en,cap.fa,cap.ru),fontWeight=FontWeight.Medium)
                    }
                }
            }
            if(pair.size==1)Spacer(Modifier.weight(1f))
        }
    }
    if("gold" in found){
        Button(onClick={showGold=true},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Color(0xffe7bd64),contentColor=Color(0xff30220b))){Text(t("Golden Nexus","نکسوس طلایی","Золотой Nexus"))}
    }
    if(showGold)AlertDialog(onDismissRequest={showGold=false},title={Text("✦ Nexus Completionist")},text={Text(t("All secrets discovered. You're part of Nexus history.","تمام رازها رو کشف کردی. حالا بخشی از تاریخ نکسوسی.","Все секреты раскрыты. Вы часть истории Nexus."))},confirmButton={TextButton(onClick={showGold=false}){Text(t("Close","بستن","Закрыть"))}})
    if(selected.isNotEmpty()){
        val cap=capsules.first{it.id==selected}
        AlertDialog(onDismissRequest={selected=""},title={Text(t(cap.en,cap.fa,cap.ru))},text={
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
                when(selected){
                    "1987"->{
                        Text(t("Enter the forgotten year.","سال فراموش‌شده رو وارد کن.","Введите забытый год."))
                        OutlinedTextField(code,{code=it.take(4)},singleLine=true,label={Text("19••")})
                        Button(onClick={if(code=="1987"){unlock("1987");message="NEXUS // 8-BIT"}else message=t("Try again","دوباره تلاش کن","Попробуйте снова")}){Text(t("Decode","رمزگشایی","Декодировать"))}
                    }
                    "java"->{
                        Text("Java → Kotlin → Compose")
                        Text(t("Tap the version in About seven times to revisit the original workshop.","برای برگشت به کارگاه قدیمی، روی نسخه توی About هفت بار بزن.","Нажмите версию в разделе «О программе» семь раз."))
                        TextButton(onClick={selected="";onJava()}){Text(t("About","درباره","О программе"))}
                    }
                    "pocket"->{
                        Text(t("Collect five stars.","پنج ستاره جمع کن.","Соберите пять звёзд.")+"  $pocket/5")
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Color(0xff132444)).padding(8.dp)){
                            repeat(3){r->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){repeat(3){c->
                                val target=(pocket*7+4)%9
                                Box(Modifier.size(54.dp).clickable{if(r*3+c==target && pocket<5){pocket++;if(pocket==5){unlock("pocket");message="★ ★ ★ ★ ★"}}},contentAlignment=Alignment.Center){Text(if(r*3+c==target&&pocket<5)"✦" else "·",fontSize=26.sp,color=if(r*3+c==target)Color(0xffffd283)else Color(0xff577399))}
                            }}}
                        }
                    }
                    "budget"->{Text("NEXUS STUDIO\nBudget   $0\nCoffee   $0\nIdeas    ∞",fontSize=20.sp);Button(onClick={unlock("budget");message="WE HAVE NO MONEY 😂"}){Text(t("Approve budget","تأیید بودجه","Утвердить бюджет"))}}
                    "mono"->{Box(Modifier.fillMaxWidth().height(120.dp).background(Color(0xff171717),RoundedCornerShape(20.dp)).pointerInput(Unit){detectTapGestures(onLongPress={unlock("mono");message="NEXUS • SIGNAL OK"})},contentAlignment=Alignment.Center){Text("•• •• •••\n•  •• •  •",color=Color.White,fontSize=28.sp,textAlign=TextAlign.Center)};Text(t("Hold the signal.","سیگنال رو نگه دار.","Удерживайте сигнал."))}
                    "dev"->{Text("NEXUS sandbox // read-only");OutlinedTextField(code,{code=it.take(24)},singleLine=true,label={Text("help")});Button(onClick={message=when(code.trim().lowercase()){"help"->"help · status · coffee";"status"->"All systems imaginary.";"coffee"->{unlock("dev");"☕ OK — no root required"};else->"Unknown command"}}){Text(t("Run demo","اجرای دمو","Демо"))}}
                    "origin"->{Text("400 → 1,500 → 10,500",fontSize=24.sp,fontWeight=FontWeight.Bold);Text(t("Nexus started with 400 hand-made icons.","نکسوس با ۴۰۰ آیکون دستی شروع شد.","Nexus начинался с 400 значков."));Button(onClick={unlock("origin");message="400 CLUB"}){Text(t("Keep the memory","ثبت خاطره","Сохранить память"))}}
                    "desktop"->{Surface(color=Color(0xff234766),shape=RoundedCornerShape(12.dp)){Column(Modifier.padding(14.dp)){Text("NEXUS DESKTOP",color=Color.White);HorizontalDivider();Text("A:\\ NEXUS.TXT",color=Color(0xffc8e7ff),modifier=Modifier.clickable{unlock("desktop");message="FILE RESTORED"}.padding(vertical=20.dp));Text(t("Open the old file","فایل قدیمی رو باز کن","Откройте старый файл"),color=Color.White)}}}
                    "candy"->{Text(listOf("🍰","🧁","🍬","🎉")[candy.coerceAtMost(3)],fontSize=64.sp,modifier=Modifier.align(Alignment.CenterHorizontally).clickable{candy++;if(candy>=3){unlock("candy");message="PARTY TIME"}});Text(t("Tap the treat three times.","سه بار روی شیرینی بزن.","Нажмите на сладость трижды."))}
                    "ru"->{Text("Привет, разработчик!");Button(onClick={unlock("ru");message="Спасибо! ♥"}){Text("Здравствуйте")}}
                    "zero"->{Text("0000 : NEXUS_ARCHIVE");OutlinedTextField(code,{code=it.take(4)},label={Text("0000")},singleLine=true);Button(onClick={if(code=="0000"){unlock("zero");message="ARCHIVE ZERO // OK"}else message="CHECKSUM MISMATCH"}){Text(t("Verify","بررسی","Проверить"))}}
                }
                if(message.isNotEmpty())Text(message,style=MaterialTheme.typography.bodyLarge,fontWeight=FontWeight.Bold)
            }
        },confirmButton={TextButton(onClick={selected=""}){Text(t("Close","بستن","Закрыть"))}})
    }
}
