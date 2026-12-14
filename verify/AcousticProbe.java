package audio;

import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.zip.*;
import javax.sound.sampled.AudioFormat;

/**
 * Production 1.21.1 client decoder, not an equivalent command-line codec.
 * Class and aliases from the Mojang mappings pinned by verify/build.py:
 * net.minecraft.client.sounds.JOrbisAudioStream, getFormat(), read(int).
 * No game world, OpenAL device, profile, login or server connection is used.
 */
public final class AcousticProbe {
    public static void main(String[] args) throws Exception {
        var type=Class.forName("guy");
        var stream=type.getConstructor(InputStream.class);
        var format=type.getMethod("a");
        var read=type.getMethod("a",int.class);
        int clips=0, shortest=Integer.MAX_VALUE,longest=0,peak=0,worstGap=0;
        long samples=0;
        try(var jar=new ZipFile(args[0])){
            for(var line:java.nio.file.Files.readAllLines(java.nio.file.Path.of(args[1]))){
                String[] fields=line.split("\t");
                String path=fields[0]; int expected=Integer.parseInt(fields[1]);
                var entry=jar.getEntry(path);
                if(entry==null)throw new IOException(path);
                int count=0, level=0, gap=0; long power=0;
                try(var in=jar.getInputStream(entry);var voice=(AutoCloseable)stream.newInstance(in)){
                    var f=(AudioFormat)format.invoke(voice);
                    if(f.getChannels()!=1 || f.getSampleRate()!=16000 || f.getSampleSizeInBits()!=16)
                        throw new AssertionError("unexpected format: "+f);
                    while(true){
                        ByteBuffer buf=(ByteBuffer)read.invoke(voice,32768);
                        if(!buf.hasRemaining())break;
                        buf.order(f.isBigEndian()?ByteOrder.BIG_ENDIAN:ByteOrder.LITTLE_ENDIAN);
                        while(buf.hasRemaining()){
                            int value=Math.abs((int)buf.getShort());
                            if(value<33)gap++;else gap=0;
                            worstGap=Math.max(worstGap,gap);
                            power+=(long)value*value;
                            level=Math.max(level,value);
                            count++;
                        }
                        if(count>=119200)throw new AssertionError("overrun "+path+" / "+count);
                    }
                }
                if(Math.abs(count-expected)>2 || level>=32767 || level<1000 || power<count*300L*300)
                    throw new AssertionError("decode "+path+" expected="+expected+" got="+count+" peak="+level+" rms="+Math.sqrt((double)power/count));
                clips++;samples+=count;
                peak=Math.max(level,peak);
                shortest=Math.min(shortest,count);longest=Math.max(longest,count);
            }
        }
        if(clips!=807||worstGap>16000)throw new AssertionError("clips="+clips+" worst quiet span="+worstGap);
        System.out.printf(Locale.ROOT,"Minecraft 1.21.1 JOrbis PASS %d clips; mono 16 kHz, %d samples, %.4f..%.4f s, peak=%d, longest quiet span=%.3f s.%n",
            clips,samples,shortest/16000.,longest/16000.,peak,worstGap/16000.);
    }
}
