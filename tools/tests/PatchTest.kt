package io.nexus.retroicons
import java.util.zip.*
import java.io.*
fun main(args:Array<String>){
 val good="app/src/main/kotlin/io/nexus/retroicons/Foo.kt"
 fun pack(path:String,size:Int=16):ByteArray{
 val bytes=ByteArrayOutputStream()
 ZipOutputStream(bytes).use{it.putNextEntry(ZipEntry(path));it.write(ByteArray(size){65})}
 return bytes.toByteArray()
 }
 check(checkPatch(pack(good))==listOf(good))
 check(checkPatch(File(args[0]).readBytes()).isNotEmpty())
 listOf(pack("../Foo.kt"),pack(good,524289),pack("update.bin"),ByteArray(40961),pack(good.replace(".kt",".so")),pack("app/src/main/kotlin/io/nexus/retroicons/../Bad.kt")).forEach{d->check(runCatching{checkPatch(d)}.isFailure)}
 println("PASS 2 valid, 6 rejected")
}
