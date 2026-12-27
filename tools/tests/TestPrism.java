package io.nexus.retroicons;
public class TestPrism {
 public static void main(String[] args){
  int n=0;
  for(String mode:new String[]{"off","solid","frost","liquid"}){
   for(int b=-1;b<=25;b++)for(int r=-1;r<=41;r++)for(int o=-1;o<=66;o++){
    PrismStyle s=new PrismStyle(mode,b,r,o);
    if(s.blur<0||s.blur>24||s.bend<0||s.bend>40||s.opacity<0||s.opacity>65)throw new AssertionError();
    if(s.active!=("liquid".equals(mode)||"frost".equals(mode)))throw new AssertionError();
    if(!"liquid".equals(mode)&&s.bend!=0)throw new AssertionError();
    if(s.headerTint<.5f||s.headerTint>.95f||s.tint<.16f||s.tint>.92f)throw new AssertionError();
    n++;
   }
  }
  System.out.println("PASS "+n+" Prism combinations");
 }
}
