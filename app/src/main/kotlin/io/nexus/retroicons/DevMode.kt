package io.nexus.retroicons

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.luminance
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.lifecycle.ViewModel
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.io.File
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject

internal class DevSession: ViewModel(){
 val access=mutableStateOf(false)
 val prepared=mutableStateOf<File?>(null)
 fun lock(){access.value=false;prepared.value=null}
}

@Composable internal fun DevMode(lang:String,session:DevSession,icons:List<LabIcon>) {
 val c=LocalContext.current
 val version=remember{c.packageManager.getPackageInfo(c.packageName,0).versionName}
 val prefs=remember{c.getSharedPreferences("devstudio",0)}

 fun t(en:String,fa:String,ru:String)=when(lang){"fa"->fa;"ru"->ru;else->en}
 val scope=rememberCoroutineScope()
 var unlocked by session.access
 var status by remember{mutableStateOf("")}
 var key by remember{mutableStateOf("")}
 var showKey by remember{mutableStateOf(false)}
 var keyError by remember{mutableStateOf(false)}
 val focus=LocalFocusManager.current
 fun submit(){
  if(DevKey.accepts(key)){
   unlocked=true;key="";keyError=false;showKey=false;status="";focus.clearFocus()
  }else{
   keyError=true;status=t("Key not recognized. Use the English keyboard.","کلید شناسایی نشد. از صفحه‌کلید انگلیسی استفاده کن.","Ключ не распознан. Используйте английскую раскладку.")
  }
 }
 var busy by remember{mutableStateOf(false)}
 var ready by session.prepared
 var repo by remember{mutableStateOf(prefs.getString("repo","").orEmpty())}
 var token by remember{mutableStateOf("")}
 var source by remember{mutableStateOf<ByteArray?>(null)}
 val tabs=listOf(t("Update","آپدیت","Обновить"),t("Build","ساخت","Сборка"),t("Inspect","بررسی","Отчёт"),t("Terminal","ترمینال","Терминал"),"JSON",t("Color","رنگ","Цвет"),t("Catalog","کاتالوگ","Каталог"))
 var tab by remember{mutableIntStateOf(3)}
 var files by remember{mutableStateOf(listOf<String>())}
 var report by remember{mutableStateOf("")}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null && session.access.value){
   busy=true;ready=null;source=null;files=emptyList();status=t("Checking ZIP…","بررسی بسته…","Проверка ZIP…")
   scope.launch{
    try{
     val delta=withContext(Dispatchers.IO){java.util.zip.ZipInputStream(c.contentResolver.openInputStream(uri)!!).use{it.nextEntry?.name=="update.bin"}}
     if(delta){
      tab=0
      val result=withContext(Dispatchers.IO){rebuild(c,uri)}
      if(session.access.value)ready=result.first;status=t("Verified build","بیلد تأیید شد","Сборка проверена")+" · "+result.second+" · "+result.first.length()/1048576+" MiB"
     }else{
      tab=1
      val result=withContext(Dispatchers.IO){
       c.contentResolver.openInputStream(uri)!!.use{input->
        val b=ByteArray(40961);var n=0
        while(n<b.size){val count=input.read(b,n,b.size-n);if(count<=0)break;n+=count}
        val data=b.copyOf(n);data to checkPatch(data)
       }
      }
      files=result.second;source=result.first;status="ZIP · "+files.size+" · "+result.first.size+" B"
     }
    }catch(e:CancellationException){throw e}catch(e:Exception){status=t("Rejected","بسته رد شد","Отклонено")+" · "+e.message}
    finally{busy=false}
   }
  }
 }
 val night=MaterialTheme.colorScheme.surface.luminance()<.4f
 val shade=if(night)listOf(Color(0xff253f64),Color(0xff194b43),Color(0xff49346b),Color(0xff513429)) else listOf(Color(0xffdae9ff),Color(0xffcff4e4),Color(0xffeadfff),Color(0xffffe3ca))
 val ink=if(night)Color(0xfff6f4ff) else Color(0xff191c2c)
 val accent=if(night)listOf(Color(0xffadcfff),Color(0xffa4efcf),Color(0xffe6c6ff)) else listOf(Color(0xff274f88),Color(0xff175d45),Color(0xff674097))
 val active=accent[if(unlocked)tab%3 else 2]
 val buttonColors=ButtonDefaults.buttonColors(containerColor=active,contentColor=if(night)Color(0xff102034) else Color.White)
 val textColors=ButtonDefaults.textButtonColors(contentColor=ink)
 val fieldColors=OutlinedTextFieldDefaults.colors(focusedTextColor=ink,unfocusedTextColor=ink,focusedLabelColor=ink,unfocusedLabelColor=ink,focusedBorderColor=active,unfocusedBorderColor=ink.copy(alpha=.65f),cursorColor=active)
 if(unlocked){
  listOf(listOf(3,6),listOf(4,5),listOf(0,1,2)).forEach{group->
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    group.forEach{i->
     Surface(onClick={tab=i},enabled=!busy,modifier=Modifier.weight(1f),shape=RoundedCornerShape(18.dp),color=if(tab==i)accent[i%3] else shade[i%3],contentColor=if(tab==i)if(night)Color(0xff102034) else Color.White else ink){
      Box(Modifier.heightIn(min=48.dp).padding(6.dp),contentAlignment=androidx.compose.ui.Alignment.Center){Text(tabs[i],style=MaterialTheme.typography.labelLarge)}
     }
    }
   }
  }
 }
 Surface(color=shade[if(unlocked)tab%3 else 2],contentColor=ink,shape=RoundedCornerShape(26.dp),modifier=Modifier.fillMaxWidth()){
 Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Text("Nexus Icon Studio · "+version,style=MaterialTheme.typography.titleSmall)
 if(!unlocked){
  Text(t("Developer access","دسترسی توسعه‌دهنده","Доступ разработчика"),style=MaterialTheme.typography.headlineSmall)
  Text(t("Unlock the local developer tools. Updates are independently verified.","ابزارهای توسعه‌دهنده را باز کن. امضای آپدیت‌ها جداگانه بررسی می‌شود.","Откройте инструменты разработчика. Подпись обновлений проверяется отдельно."))
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
   OutlinedTextField(key,{key=it.take(128);keyError=false;status=""},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(17.dp),
    label={Text(t("Developer key","کلید توسعه‌دهنده","Ключ разработчика"))},singleLine=true,isError=keyError,
    textStyle=MaterialTheme.typography.bodyLarge.copy(textDirection=TextDirection.Ltr),
    visualTransformation=if(showKey)VisualTransformation.None else PasswordVisualTransformation(),
    keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.None,autoCorrect=false,keyboardType=KeyboardType.Password,imeAction=ImeAction.Done),
    keyboardActions=KeyboardActions(onDone={submit()}),colors=fieldColors,
    trailingIcon={TextButton(colors=textColors,onClick={showKey=!showKey}){Text(if(showKey)t("Hide","پنهان","Скрыть") else t("Show","نمایش","Показать"))}})
  }
  Button(modifier=Modifier.fillMaxWidth(),colors=buttonColors,enabled=key.isNotBlank(),onClick={submit()}){Text(t("Unlock","باز کردن","Открыть"))}
 }else{
  if(tab<2)Button(colors=buttonColors,enabled=!busy,onClick={picker.launch(arrayOf("*/*"))},modifier=Modifier.fillMaxWidth()){Text(t("Open ZIP · update or code","انتخاب ZIP آپدیت یا کد","ZIP · обновление или код"))}
  if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
  if(tab>=3){key(tab){DevLab(lang,tab,icons,buttonColors,fieldColors)}}else if(tab==0){
  Text(t("Offline signed update","آپدیت امضاشدهٔ آفلاین","Локальное обновление"),style=MaterialTheme.typography.titleLarge)
  Text(t("Rebuild an APK from a signed Nexus delta ZIP.","بازسازی APK با ZIP تغییرات امضاشدهٔ نکسوس","Сборка APK из подписанной дельты Nexus"))
  ready?.let{apk->Button(colors=buttonColors,enabled=!busy,onClick={
    try{if(!LauncherEdition.canInstall(c)){LauncherEdition.permission(c as android.app.Activity);status=t("Allow installation and tap again","اجازهٔ نصب بده و دوباره بزن","Разрешите установку и повторите")}else LauncherEdition.install(c as android.app.Activity,apk)}
    catch(e:Exception){status=e.message?:"Installer unavailable"}
  }){Text(t("Install update","نصب آپدیت","Установить"))}}
  }else if(tab==1){
  files.take(6).forEach{Text(it.substringAfter("retroicons/"))}
  if(files.size>6)Text("+ "+(files.size-6))
  Text("app/src/main/{java,kotlin}/io/nexus/retroicons/…")
  Text("GitHub Actions",style=MaterialTheme.typography.titleLarge)
  Text(t("Upload a trusted Kotlin/Java patch to your repository. ZIP ≤ 40 KiB. Runs on main.","ارسال تغییرات مورد اعتماد Kotlin یا Java به مخزن خودت روی شاخهٔ main. حداکثر ۴۰ کیبی‌بایت.","Отправка доверенного ZIP с Kotlin/Java в ветку main вашего репозитория. До 40 КиБ."))
  OutlinedTextField(repo,{repo=it.trim()},colors=fieldColors,singleLine=true,label={Text("owner/repo")})
  OutlinedTextField(token,{token=it.trim()},colors=fieldColors,singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text("GitHub token · Actions write")})
  val valid=repo.matches(Regex("[A-Za-z0-9_-]+/[A-Za-z0-9_.-]+")) && repo.substringAfter('/') !in listOf(".","..")
  Button(colors=buttonColors,enabled=valid && !busy && token.isNotEmpty() && source!=null,onClick={
   val path=repo;prefs.edit().putString("repo",path).apply();val auth=token;val data=source!!;token="";busy=true
   scope.launch{try{withContext(Dispatchers.IO){dispatch(path,auth,data)};status=t("Build requested. See Actions.","درخواست بیلد ثبت شد. نتیجه را در Actions ببین.","Запрос отправлен. См. Actions.")}
   catch(e:Exception){status=e.message?:"GitHub error"}finally{busy=false}}
  }){Text(t("Upload and compile","ارسال و کامپایل","Отправить и собрать"))}
  TextButton(colors=textColors,enabled=valid,onClick={runCatching{c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/"+repo+"/actions")))}}){Text("GitHub Actions ↗")}
  }else{
   fun refreshReport(){
    busy=true
    scope.launch{try{
     report=withContext(Dispatchers.IO){buildString{
      appendLine("Android "+android.os.Build.VERSION.SDK_INT+" · "+version)
      appendLine(LauncherEdition.label(StudioPrefs.era(c)))
      val own=c.packageManager.getPackageInfo(c.packageName,64)
      val methods=JSONObject(c.assets.open("new_styles.json").bufferedReader().use{it.readText()}).getJSONObject("methods")
      appendLine("Hyper · 73 / Mono · "+methods.length())
      for(id in listOf("hyper","mono","2007","2010","2012","2026")){
       val prefix="era"+id+"_"
       val p=runCatching{c.packageManager.getPackageInfo("io.nexus.retroicons.era"+id,64)}.getOrNull()
       val state=when{p==null->"—";p.signatures.isNullOrEmpty()|| !p.signatures.contentEquals(own.signatures)->"⚠ signature";p.versionCode<LauncherEdition.target(prefix)->"↑";else->"✓"}
       appendLine(LauncherEdition.label(prefix)+" · "+(p?.versionName?:"")+" "+state)
      }
     }}
    }catch(e:Exception){status=e.message?:"Error"}finally{busy=false}}
   }
   LaunchedEffect(Unit){refreshReport()}
   Text(report)
   Text(t("✓ Current   ↑ Update   — Not installed","✓ به‌روز   ↑ نیاز به آپدیت   — نصب نیست","✓ Актуально   ↑ Обновить   — Нет"))
   TextButton(colors=textColors,enabled=!busy,onClick={refreshReport()}){Text(t("Refresh","بررسی دوباره","Обновить"))}
   TextButton(colors=textColors,enabled=report.isNotEmpty()&&!busy,onClick={
    (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Nexus",report))
    status=t("Copied","کپی شد","Скопировано")
   }){Text(t("Copy report","کپی گزارش","Копировать отчёт"))}
   OutlinedButton(colors=ButtonDefaults.outlinedButtonColors(contentColor=ink),enabled=!busy,onClick={
    busy=true;ready=null
    scope.launch{try{
     val n=withContext(Dispatchers.IO){File(c.cacheDir,"launcher-packs").listFiles()?.filter{it.isFile&&it.extension in listOf("apk","tmp")}?.sumOf{val size=it.length();if(it.delete())size else 0L}?:0L}
     status=t("Freed","فضای آزادشده","Освобождено")+" · "+n/1024+" KiB"
    }finally{busy=false}}
   }){Text(t("Clear cached installers","پاک کردن فایل‌های نصب موقت","Очистить кеш установщиков"))}
  }
  HorizontalDivider()
  TextButton(colors=textColors,enabled=!busy,onClick={session.lock();key="";showKey=false;keyError=false;files=emptyList();report="";tab=3;source=null;token="";ready=null;status=""}){Text(t("Lock","قفل کردن","Закрыть"))}
 }
 }
 }
 if(status.isNotEmpty())Surface(color=shade[3],contentColor=ink,shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()){Text(status,Modifier.padding(14.dp))}
}
@Synchronized private fun rebuild(c:Context,uri:Uri):Pair<File,Int>{
 val dir=File(c.cacheDir,"launcher-packs").apply{mkdirs()}
 val tmp=File(dir,"update.tmp.apk")
 val version=c.packageManager.getPackageInfo(c.packageName,0).versionCode
 val pub=c.resources.openRawResource(R.raw.update_public).use{it.readBytes()}
 try{
  val v=c.contentResolver.openInputStream(uri)!!.use{DeltaReader.build(File(c.applicationInfo.sourceDir),it,pub,tmp,version)}
  val info=c.packageManager.getPackageArchiveInfo(tmp.path,64)
  val own=c.packageManager.getPackageInfo(c.packageName,64)
  check(info!=null && info.packageName==c.packageName && info.versionCode==v && !info.signatures.isNullOrEmpty() && info.signatures.contentEquals(own.signatures)){"Package or certificate mismatch"}
  val out=File(dir,"studio-update.apk")
  check(tmp.renameTo(out))
  return out to v
 }finally{tmp.delete()}
}
private fun dispatch(repo:String,token:String,data:ByteArray){
 val api=URL("https://api.github.com/repos/"+repo+"/actions/workflows/studio-patch.yml/dispatches").openConnection() as HttpsURLConnection
 try{
  api.requestMethod="POST";api.instanceFollowRedirects=false;api.connectTimeout=15000;api.readTimeout=30000
  api.setRequestProperty("Authorization","Bearer "+token);api.setRequestProperty("Content-Type","application/json")
  api.doOutput=true
  val payload=JSONObject().put("ref","main").put("inputs",JSONObject().put("patch",android.util.Base64.encodeToString(data,android.util.Base64.NO_WRAP)))
  api.outputStream.use{it.write(payload.toString().toByteArray())}
  check(api.responseCode in 200..299){"GitHub HTTP "+api.responseCode}
 }finally{api.disconnect()}
}