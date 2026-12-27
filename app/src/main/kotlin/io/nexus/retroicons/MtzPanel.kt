package io.nexus.retroicons

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.io.File

@Composable internal fun MtzPanel(prefix:String,lang:String){
 val context=LocalContext.current
 val activity=context as Activity
 val scope=rememberCoroutineScope()
 fun t(en:String,fa:String,ru:String)=when(lang){"fa"->fa;"ru"->ru;else->en}
 var file by remember(prefix){mutableStateOf<File?>(null)}
 var busy by remember(prefix){mutableStateOf(false)}
 var job by remember(prefix){mutableStateOf<Job?>(null)}
 var status by remember(prefix){mutableStateOf("")}
 var progress by remember(prefix){mutableFloatStateOf(0f)}
 val save=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
  val ready=file
  if(uri!=null&&ready!=null){
   busy=true;scope.launch{
    try{
     withContext(Dispatchers.IO){
      context.contentResolver.openOutputStream(uri,"w")?.use{out->ready.inputStream().use{it.copyTo(out)}}?:error("Output unavailable")
     }
     status=t("MTZ saved. Import it in Themes if supported.","فایل MTZ ذخیره شد. اگر Themes گزینه وارد کردن دارد، فایل را انتخاب کن.","MTZ сохранён. Импортируйте в Темы, если доступно.")
    }catch(e:Exception){status=t("Export failed","ذخیره ناموفق بود","Ошибка сохранения")}
    finally{busy=false}
   }
  }
 }
 val night=MaterialTheme.colorScheme.surface.luminance()<.4f
 Surface(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),color=if(night)Color(0xff263a39)else Color(0xffd5f3e7),contentColor=if(night)Color(0xffe6fff6)else Color(0xff192e28)){
  Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Text(t("Xiaomi Themes · MTZ","تم شیائومی · MTZ","Темы Xiaomi · MTZ"),style=MaterialTheme.typography.titleLarge)
   Text(LauncherEdition.label(prefix)+" · "+MtzBuilder.themesVersion(context),style=MaterialTheme.typography.labelLarge)
   Text(t("For stock MIUI / HyperOS launchers. Creates an icons-only theme; wallpapers and system UI stay unchanged.","مخصوص لانچر فابریک MIUI و HyperOS. فقط بخش آیکون تم ساخته می‌شود؛ والپیپر و رابط سیستم دست نمی‌خورد.","Для штатного MIUI / HyperOS. Только значки, без обоев и системного интерфейса."))
   Button(enabled=!busy,onClick={
    busy=true;file=null;status="";progress=0f
    job=scope.launch{
     try{
      val owner=coroutineContext[Job]!!
      val result=withContext(Dispatchers.IO){MtzBuilder.create(context,prefix){n,total->owner.ensureActive();progress=n.toFloat()/total}}
      file=result;status=t("Theme ready","تم آماده است","Тема готова")
     }catch(e:CancellationException){status=t("Cancelled","لغو شد","Отменено");throw e}
     catch(e:Exception){status=t("MTZ generation failed","ساخت MTZ ناموفق بود","Ошибка создания MTZ")}
     finally{busy=false}
    }
   },modifier=Modifier.fillMaxWidth()){Text(t("Generate MTZ","ساخت تم MTZ","Создать MTZ"))}
   if(busy){LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth());TextButton(onClick={job?.cancel()}){Text(t("Cancel","لغو","Отмена"))}}
   file?.let{ready->
    Text(ready.name+" · "+String.format(java.util.Locale.US,"%.1f MB",ready.length()/1048576.0),style=MaterialTheme.typography.labelMedium)
    FilledTonalButton(enabled=!busy,onClick={
     status=if(MtzBuilder.importTheme(activity,ready))t("Sent to Themes. Confirm the icon-only apply there.","فایل به Themes ارسال شد. اعمال آیکون را همان‌جا تأیید کن.","Передано в Темы. Подтвердите применение значков.") else t("No local import handler. Save MTZ and check Themes → My themes → Import.","ورودی مستقیم در دسترس نیست. MTZ را ذخیره کن و در Themes دنبال Import بگرد.","Нет обработчика импорта. Сохраните MTZ и проверьте импорт в Темах.")
    },modifier=Modifier.fillMaxWidth()){Text(t("Open MTZ in Themes","باز کردن MTZ در Themes","Открыть в Темах"))}
    OutlinedButton(enabled=!busy,onClick={save.launch(ready.name)},modifier=Modifier.fillMaxWidth()){Text(t("Save MTZ","ذخیره فایل MTZ","Сохранить MTZ"))}
   }
   TextButton(onClick={if(!MtzBuilder.openThemes(activity))status=t("Themes unavailable","برنامه Themes در دسترس نیست","Темы недоступны")}){Text(t("Open Xiaomi Themes","باز کردن Themes شیائومی","Открыть Темы Xiaomi"))}
   Text(t("Local import depends on the Themes version and region. If Xiaomi rejects the file, use a theme published through Xiaomi's official theme store. No root or system modification is performed.","ورود محلی به نسخه و منطقه Themes بستگی دارد. اگر شیائومی فایل را رد کرد، باید تم از مسیر رسمی فروشگاه تم منتشر شود. هیچ روت یا تغییری در سیستم انجام نمی‌شود.","Импорт зависит от версии и региона Тем. Если файл отклонён, используйте тему из официального магазина. Root и модификации системы не нужны."),style=MaterialTheme.typography.bodySmall)
   if(status.isNotBlank())Text(status,style=MaterialTheme.typography.bodyMedium)
  }
 }
}
