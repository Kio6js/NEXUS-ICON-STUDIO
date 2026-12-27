package io.nexus.retroicons

internal data class LabIcon(val id:String,val name:String,val category:String)
internal object LabEngine {
 fun run(input:String,icons:List<LabIcon>,pack:String):String{
  require(input.length<=4096){"4096 character limit"}
  val code=input.trim()
  val cmd=code.substringBefore(' ').lowercase()
  val arg=code.substringAfter(' ',"").trim()
  return when(cmd){
   "help"->"pack • stats • find camera • show <id> • categories\nSELECT name FROM icons WHERE category = 'Phone' LIMIT 8\nLET X = 4\nPRINT X * 3\nPRINT ICONS"
   "pack"->pack
   "stats"->"$pack\n${icons.size} icons · ${icons.distinctBy{it.category}.size} categories"
   "categories"->icons.groupingBy{it.category}.eachCount().toSortedMap().map{"${it.key}  ${it.value}"}.joinToString("\n")
   "find","show"->icons.filter{if(cmd=="show")it.id==arg else it.id.contains(arg,true)||it.name.contains(arg,true)}.take(30).joinToString("\n"){"${it.name} · ${it.category}\n${it.id}"}.ifEmpty{"0 results"}
   "select"->select(code,icons)
   else->basic(code,icons.size)
  }
 }
 private fun select(code:String,data:List<LabIcon>):String{
  val pattern=Regex("""select\s+(name|id|category|\*|count\(\*\))\s+from\s+icons(?:\s+where\s+(name|id|category)\s*(=|like)\s*'([^']*)')?(?:\s+limit\s+(\d{1,3}))?\s*;?""",RegexOption.IGNORE_CASE)
  val g=pattern.matchEntire(code)?.groupValues?:error("SELECT name FROM icons WHERE name LIKE '%cam%' LIMIT 10")
  fun col(i:LabIcon,k:String)=when(k.lowercase()){"id"->i.id;"name"->i.name;"category"->i.category;else->"${i.name} | ${i.category} | ${i.id}"}
  val rows=data.filter{val v=col(it,g[2]);val q=g[4]
   when{g[2].isEmpty()->true;g[3]=="="->v.equals(q,true);q.startsWith("%")&&q.endsWith("%")->v.contains(q.trim('%'),true);q.startsWith("%")->v.endsWith(q.drop(1),true);q.endsWith("%")->v.startsWith(q.dropLast(1),true);else->v.equals(q,true)}}
  if(g[1].equals("count(*)",true))return rows.size.toString()
  return rows.take((g[5].toIntOrNull()?:25).coerceIn(0,100)).joinToString("\n"){col(it,g[1])}.ifEmpty{"0 results"}
 }
 private fun basic(code:String,count:Int):String{
  val vars=mutableMapOf("ICONS" to count.toDouble())
  fun eval(expr:String):Double{
   var pos=0
   val s=expr.uppercase()
   fun eat(c:Char):Boolean{while(s.getOrNull(pos)?.isWhitespace()==true)pos++;if(s.getOrNull(pos)!=c)return false;pos++;return true}
   lateinit var sum:()->Double
   fun atom(depth:Int=0):Double{
    require(depth<32){"Expression too deep"}
    if(eat('-'))return -atom(depth+1)
    if(eat('(')){val n=sum();require(eat(')')){"Missing )"};return n}
    val start=pos
    while(pos<s.length&&(s[pos].isLetterOrDigit()||s[pos]=='.'||s[pos]=='_'))pos++
    val word=s.substring(start,pos)
    return word.toDoubleOrNull()?:vars[word]?:error("Unknown value: "+word.take(24))
   }
   fun product():Double{var n=atom();while(true)when{eat('*')->n*=atom();eat('/')->n/=atom();else->return n}}
   sum={var n=product();var more=true;while(more)when{eat('+')->n+=product();eat('-')->n-=product();else->more=false};n}
   require(s.count{it=='('}<=24){"Too many parentheses"}
   val n=sum();require(pos==s.length&&n.isFinite()){"Invalid expression"};return n
  }
  val output=StringBuilder()
  code.lines().forEachIndexed{i,line->
   val l=line.trim()
   val arg=l.substringAfter(' ',"").trim()
   when(l.substringBefore(' ').uppercase()){
    "","REM"->Unit
    "LET"->{val name=arg.substringBefore('=').trim().uppercase();require(name.matches(Regex("[A-Z][A-Z0-9_]{0,30}"))&&'=' in arg){"LET X = 12"};vars[name]=eval(arg.substringAfter('='))}
    "PRINT"->if(arg.length>=2&&arg.first()=='"'&&arg.last()=='"')output.appendLine(arg.drop(1).dropLast(1)) else{val n=eval(arg);output.appendLine(if(n.toLong().toDouble()==n)n.toLong().toString() else n.toString())}
    else->error("Line ${i+1} · help")
   }
  }
  return output.toString().trimEnd().ifEmpty{"OK"}
 }
}
