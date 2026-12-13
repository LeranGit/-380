package rail380.client;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Full-colour, single-sided light boxes along the underground exit walls. */
final class ExitPosters {
    record Face(double x,double y,double z,double dx,double dz,double hh,
                float u,float v,float U,float V) {}
    static final Face[] ALL=load();

    private static Face[] load(){
        var result=new ArrayList<Face>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                ExitPosters.class.getResourceAsStream("/assets/harmony380/posters.txt")),StandardCharsets.US_ASCII))){
            for(String line;(line=in.readLine())!=null;){
                var a=Arrays.stream(line.split(" ")).mapToDouble(Double::parseDouble).toArray();
                if(a.length!=10 || a[3]*a[4]!=0 || a[5]<=0 || a[6]<0 || a[7]<0 ||
                        a[8]<=0 || a[9]<=0 || a[6]+a[8]>1024 || a[7]+a[9]>1024)
                    throw new IOException("Invalid exit poster face");
                result.add(new Face(a[0],a[1],a[2],a[3],a[4],a[5],
                        (float)(a[6]/1024),(float)(a[7]/1024),
                        (float)((a[6]+a[8])/1024),(float)((a[7]+a[9])/1024)));
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        return result.toArray(Face[]::new);
    }
}
