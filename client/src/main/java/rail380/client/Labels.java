package rail380.client;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

/** Horizontal spans, baked once from typeset station signs. No system font dependency in game. */
final class Labels {
    record Mask(int w,int h,int[] spans){}
    final Map<String,Mask> signs=new HashMap<>();
    Labels(){load("letters.txt");load("loop_letters.txt");}
    private void load(String name){
        try(var br=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                  getClass().getResourceAsStream("/assets/harmony380/"+name)),StandardCharsets.UTF_8))){
            for(String line;(line=br.readLine())!=null;){
                String[] t=line.split(" ");
                int[] a=new int[t.length-3];
                for(int i=0;i<a.length;i++)a[i]=Integer.parseInt(t[i+3]);
                signs.put(t[0],new Mask(Integer.parseInt(t[1]),Integer.parseInt(t[2]),a));
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
}
