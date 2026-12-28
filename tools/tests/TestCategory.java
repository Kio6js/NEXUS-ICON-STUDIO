package io.nexus.retroicons;
import java.nio.file.*;
import java.util.*;
final class TestCategory{
 public static void main(String[] args)throws Exception{
  Set<String> seen=new HashSet<>();Map<String,Integer> counts=new TreeMap<>();
  for(String[] group:CategoryGroups.GROUPS) for(int i=1;i<group.length;i++) if(!seen.add(group[i]))throw new AssertionError("duplicate "+group[i]);
  List<String> rows=Files.readAllLines(Paths.get(args[0]));Set<String> fav=new HashSet<>();
  String first=rows.get(0).split("\t")[0];fav.add(first);int all=0,news=0,favorites=0;
  for(String row:rows){String[] columns=row.split("\t");String id=columns[0],cat=columns[1];
   if(!CategoryGroups.known(cat))throw new AssertionError("unknown "+cat);
   int actual=0;for(String c:seen)if(!c.equals(CategoryGroups.ALL)&&!c.equals(CategoryGroups.FAVORITES)&&!c.equals(CategoryGroups.NEW)&&CategoryGroups.matches(c,cat,id,fav))actual++;
   if(actual!=1)throw new AssertionError("group "+id+" matches "+actual);
   counts.merge(cat,1,Integer::sum);
   if(CategoryGroups.matches(CategoryGroups.ALL,cat,id,fav))all++;
   if(CategoryGroups.matches(CategoryGroups.NEW,cat,id,fav))news++;
   if(CategoryGroups.matches(CategoryGroups.FAVORITES,cat,id,fav))favorites++;
  }
  if(all!=7505||news!=2000||favorites!=1||counts.size()!=27||seen.size()!=30)throw new AssertionError("unexpected totals");
  System.out.println("PASS: "+all+" icons; "+counts.size()+" categories; "+news+" recent additions; favorites exact.");
 }
}
