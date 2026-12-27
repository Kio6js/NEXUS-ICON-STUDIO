package io.nexus.retroicons
fun main(){
 val icons=listOf(LabIcon("cam","Camera","Phone"),LabIcon("chrome","Chrome","Apps"))
 fun run(s:String)=LabEngine.run(s,icons,"Mono")
 check(run("pack")=="Mono")
 check(run("LET x = 5 + 2 * 3\nPRINT (x + ICONS) / 2")=="6.5")
 check(run("PRINT \"Hello\"")=="Hello")
 check(run("select count(*) from icons")=="2")
 check(run("SELECT id FROM icons WHERE name LIKE '%am%' LIMIT 2")=="cam")
 check(run("SELECT name FROM icons WHERE category = 'Apps'")=="Chrome")
 check(run("find CAM").contains("Camera"))
 listOf("DROP TABLE icons","SELECT * FROM icons; DELETE","PRINT 1/0","PRINT ("+"(".repeat(200)+"1","PRINT UNKNOWN","PRINT "+"x".repeat(4097)).forEach{check(runCatching{run(it)}.isFailure)}
 println("PASS 13 offline console checks")
}
