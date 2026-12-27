package io.nexus.retroicons

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.*
import org.json.JSONObject
import org.json.JSONArray

@Composable internal fun DevLab(lang:String,tab:Int,icons:List<LabIcon>,buttons:ButtonColors,fields:TextFieldColors){
 val c=LocalContext.current
 val prefs=remember{c.getSharedPreferences("studio_lab",0)}
 val scope=rememberCoroutineScope()
 fun t(en:String,fa:String,ru:String)=when(lang){"fa"->fa;"ru"->ru;else->en}
 val pack=LauncherEdition.label(StudioPrefs.era(c))
 val examples=when(tab){
  3->listOf("Shell" to "stats","BASIC" to "LET rows = (ICONS + 3) / 4\nPRINT rows","SQL" to "SELECT name FROM icons WHERE name LIKE '%cam%' LIMIT 10","Help" to "help")
  4->listOf("JSON" to """{"name":"Nexus","version":3}""","Array" to "[1,2,3]")
  5->listOf("Azure" to "#569CFF","Mint" to "#66E4B0","Lilac" to "#CFACFF")
  else->listOf("Categories" to "categories","Search" to "find cam","Count" to "SELECT count(*) FROM icons")
 }
 val key="snippet_"+tab
 var code by remember(tab){mutableStateOf(prefs.getString(key,null)?:examples.first().second)}
 var output by remember(tab){mutableStateOf("")}
 var busy by remember(tab){mutableStateOf(false)}
 var saved by remember(tab){mutableStateOf(false)}
 val color=remember(code,tab){if(tab==5&&code.matches(Regex("#[a-fA-F0-9]{6}")))android.graphics.Color.parseColor(code) else null}
 Text(when(tab){
  3->t("Local console · BASIC and SQL subsets","کنسول آفلاین · زیرمجموعهٔ BASIC و SQL","Локальная консоль · подмножества BASIC и SQL")
  4->t("Validate and format JSON","بررسی و مرتب‌سازی JSON","Проверка и форматирование JSON")
  5->t("HEX • RGB • contrast","رنگ و کنتراست","Цвет и контраст")
  else->"$pack · ${icons.size}"
 },style=MaterialTheme.typography.titleMedium)
 Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
  examples.forEach{(name,v)->Button(colors=buttons,enabled=!busy,onClick={code=v;output="";saved=false}){Text(name)}}
 }
 CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
  OutlinedTextField(code,{code=it.take(4096);saved=false;output=""},enabled=!busy,modifier=Modifier.fillMaxWidth(),minLines=if(tab==5)1 else 3,maxLines=8,colors=fields,textStyle=MaterialTheme.typography.bodyMedium.copy(fontFamily=FontFamily.Monospace))
  if(color!=null)Box(Modifier.fillMaxWidth().height(64.dp).background(Color(color),RoundedCornerShape(14.dp)))
 }
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
  Button(enabled=!busy&&code.isNotBlank(),colors=buttons,modifier=Modifier.weight(1f),onClick={
   val src=code.trim();busy=true
   scope.launch{try{
    output=withContext(Dispatchers.Default){runCatching{
     when(tab){
      4->{require(src.count{it=='['||it=='{'}<=96){"Too complex"};val tok=org.json.JSONTokener(src);val obj=tok.nextValue();require(tok.nextClean().code==0){"Trailing content"};when(obj){is JSONObject->obj.toString(2);is JSONArray->obj.toString(2);else->error("Object or array required")}}
      5->{val n=color?:error("#RRGGBB");val lum=androidx.core.graphics.ColorUtils.calculateLuminance(n)
       "RGB · ${android.graphics.Color.red(n)}, ${android.graphics.Color.green(n)}, ${android.graphics.Color.blue(n)}\n"+String.format(java.util.Locale.ROOT,"White %.2f:1  Black %.2f:1",1.05/(lum+.05),(lum+.05)/.05)}
      else->LabEngine.run(src,icons,pack)
     }.take(10000)
    }.getOrElse{"! "+(it.message?:"Invalid input").take(200)}}
   }finally{busy=false}}
  }){Text(t("Run","اجرا","Запуск"))}
  Button(colors=buttons,modifier=Modifier.weight(1f),onClick={prefs.edit().putString(key,code).apply();saved=true}){Text(if(saved)"✓" else t("Save","ذخیره","Сохранить"))}
 }
 if(output.isNotEmpty()){
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
   SelectionContainer{Text(output,Modifier.fillMaxWidth().background(Color(0xff0c1620),RoundedCornerShape(14.dp)).padding(14.dp),color=Color(0xffaff7d8),fontFamily=FontFamily.Monospace)}
  }
  Button(colors=buttons,onClick={(c.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Studio",output))}){Text(t("Copy output","کپی خروجی","Копировать"))}
 }
}
