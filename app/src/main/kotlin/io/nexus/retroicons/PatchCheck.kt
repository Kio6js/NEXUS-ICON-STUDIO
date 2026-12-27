package io.nexus.retroicons
import java.util.zip.ZipInputStream
internal fun checkPatch(data:ByteArray):List<String>{
 require(data.size in 4..40960){"ZIP ≤ 40 KiB"}
 val names=linkedSetOf<String>()
 val valid=Regex("""app/src/main/(?:java|kotlin)/io/nexus/retroicons/(?:[A-Za-z0-9_]+/)*[A-Za-z0-9_]+\.(?:java|kt)""")
 ZipInputStream(data.inputStream()).use{z->
  var count=0;var total=0
  val buf=ByteArray(8192)
  while(true){
   val e=z.nextEntry?:break
   require(++count<=100){"Max 100"}
   if(e.isDirectory){require(z.read()==-1);continue}
   require(valid.matches(e.name)&&names.add(e.name)){"Invalid or duplicate source path"}
   val out=java.io.ByteArrayOutputStream()
   while(true){
    val n=z.read(buf);if(n<0)break
    total+=n;require(total<=2097152&&out.size()+n<=524288){"Source size limit"}
    out.write(buf,0,n)
   }
   Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(out.toByteArray()))
  }
 }
 require(names.isNotEmpty()){"No source files"}
 return names.toList()
}
