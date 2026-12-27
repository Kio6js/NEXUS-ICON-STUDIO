package io.nexus.retroicons;
public class TestDevKey {
    public static void main(String[] args) {
        String[] valid={"peigon tea","pigeon tea","PEIGON TEA","  Peigon\t tea  ","peigon\u00a0tea","\u200fpeigon tea\u200e","\u2066PEIGON\u3000TEA\u2069","ｐｅｉｇｏｎ　ｔｅａ"};
        for(String k:valid)if(!DevKey.accepts(k))throw new AssertionError(k);
        String[] invalid={null,"","peigontea","peigon teas","wrong","pigeon","a peigon tea","peigon\u200btea"};
        for(String k:invalid)if(DevKey.accepts(k))throw new AssertionError(k);
        System.out.println("PASS: Dev key canonical, legacy spelling, keyboard whitespace, RTL and invalid cases");
    }
}
