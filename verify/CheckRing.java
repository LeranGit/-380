package migration;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
import rail380.app.*;

/** Builds or checks synthetic fixtures. Never pass a real world to this program. */
final class CheckRing {
    public static void main(String[] args) throws Exception {
        if(args.length!=2||!(args[0].equals("write")||args[0].equals("read")))
            throw new IllegalArgumentException("write|read FILE");
        Path fixture=Path.of(args[1]);
        if(args[0].equals("write")){
            try(var out=new DataOutputStream(Files.newOutputStream(fixture,StandardOpenOption.CREATE_NEW))){
                for(int n=0;n<16;n++){
                    byte[] terrain=new byte[Circuit.STOPS];
                    for(int i=0;i<terrain.length;i++)terrain[i]=(byte)((i+n/4)%4);
                    var line=Line.shuttle("ABCD".substring(n%4,n%4+1),15.5,70,-6.25,90f*(n%4));
                    var f=new Fleet(new Circuit(line,891202689L+n,terrain));
                    f.running(true);
                    for(int k=0;k<4200+19*n;k++)f.tick(k%733==0?1:0);
                    f.running(n%2==0);
                    byte[] bytes=f.save(n%3==0);
                    out.writeInt(bytes.length);out.write(bytes);
                    for(int i=0;i<Circuit.STOPS;i++)out.writeUTF(f.route.name(i));
                    for(int i=0;i<Circuit.TRAINS;i++){
                        out.writeUTF(f.route.variant(i));out.writeInt(f.clock(i));out.writeDouble(f.train(i).nose());
                    }
                }
            }
            return;
        }
        try(var in=new DataInputStream(Files.newInputStream(fixture))){
            for(int n=0;n<16;n++){
                int length=in.readInt();
                if(length<4||length>4096)throw new IOException("fixture size");
                byte[] bytes=in.readNBytes(length);
                var f=Fleet.restore(bytes);
                if(!Arrays.equals(bytes,f.save(Fleet.earth(bytes)))||f.running()!=(n%2==0)||Fleet.earth(bytes)!=(n%3==0))
                    throw new AssertionError("changed state "+n);
                for(int i=0;i<Circuit.STOPS;i++)if(!in.readUTF().equals(f.route.name(i)))throw new AssertionError("name "+i);
                for(int i=0;i<Circuit.TRAINS;i++){
                    if(!in.readUTF().equals(f.route.variant(i))||in.readInt()!=f.clock(i)
                      ||Math.abs(in.readDouble()-f.train(i).nose())>1e-7)throw new AssertionError("train "+i);
                }
                bytes[length/2]^=1;
                try{ Fleet.restore(bytes);throw new AssertionError("CRC ignored"); }
                catch(IllegalArgumentException expected){ if(!expected.getMessage().contains("checksum"))throw expected; }
            }
            if(in.read()!=-1)throw new AssertionError("trailing fixture");
        }
        System.out.println("Previous loop compatibility PASS: 16 saves, 368 names, 432 train states, 16 CRC controls.");
    }
}
