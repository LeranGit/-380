package migration;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
import rail380.app.*;

/** Synthetic three-station shuttle saves, never a user's world. */
final class CheckShuttle {
    public static void main(String[] args) throws Exception {
        if(args.length!=2||!(args[0].equals("write")||args[0].equals("read")))
            throw new IllegalArgumentException("write|read FILE");
        Path fixture=Path.of(args[1]);
        if(args[0].equals("write")){
            try(var out=new DataOutputStream(Files.newOutputStream(fixture,StandardOpenOption.CREATE_NEW))){
                for(int n=0;n<16;n++){
                    var s=new Service(Line.shuttle("ABCD".substring(n%4,n%4+1),15.5,70,-6.25,90f*(n%4)));
                    s.restore((n&1)!=0,370+17*n,0,(n&2)!=0,(n&4)!=0);
                    byte[] bytes=Protocol.save(s,(n&8)!=0);
                    out.writeInt(bytes.length);out.write(bytes);out.writeDouble(s.nose());
                }
            }
            return;
        }
        try(var in=new DataInputStream(Files.newInputStream(fixture))){
            for(int n=0;n<16;n++){
                int length=in.readInt();
                if(length<4||length>4096)throw new IOException("fixture size");
                byte[] bytes=in.readNBytes(length);
                var s=Protocol.load(bytes);
                if(!s.line.shuttle()||!Arrays.equals(bytes,Protocol.save(s,Protocol.earthworks(bytes)))
                   ||Math.abs(in.readDouble()-s.nose())>1e-7||Protocol.earthworks(bytes)!=((n&8)!=0))
                   throw new AssertionError("changed state "+n);
            }
            if(in.read()!=-1)throw new AssertionError("trailing fixture");
        }
        System.out.println("Previous shuttle compatibility PASS: 16 saves, both directions, both legs, run and excavation flags.");
    }
}
