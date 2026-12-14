package rail380.client;

import rail380.app.PassengerInfo;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Textured quads, with both edges clipped to the physical display.
 * The Chinese message sits still first. The English name rests at the end.
 * No client fonts, generated textures or new render passes per character. */
final class Marquee {
    static final int WIDTH=160;
    private static final int[] cells=new int[65536];
    static{
        try(var in=Marquee.class.getResourceAsStream("/assets/harmony380/pa-glyphs.txt")){
            if(in==null)throw new IOException("Missing LED font");
            String[] rows=new String(in.readAllBytes(),StandardCharsets.US_ASCII).strip().split("\\R");
            for(int i=0;i<rows.length;i++){
                String[] fields=rows[i].split(" ");
                cells[Integer.parseInt(fields[0])]=i*32+Integer.parseInt(fields[1]);
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    static int width(String s){
        int w=0;
        for(int i=0;i<s.length();i++){
            int n=cells[s.charAt(i)]%32;
            if(n==0)throw new IllegalArgumentException("Missing LED glyph: "+s.charAt(i));
            w+=n;
        }
        return w;
    }
    /** Slide continuous strips but rest on full phrases rather than the
     * cropped tail of a word. The long pinyin names squeeze at rest, never
     * scroll off the right edge. All displays share immutable page layouts. */
    private record Page(String text,double scale,double lead){}
    private static final Page[][] screens=makeScreens();
    private static Page page(String text){
        int width=width(text);
        double scale=Math.min(1.,(double)WIDTH/width);
        return new Page(text,scale,(WIDTH-width*scale)*.5);
    }
    private static Page[][] makeScreens(){
        var table=new Page[PassengerInfo.STOPS*3+1][];
        for(int j=0;j<PassengerInfo.STOPS;j++){
            var stop=PassengerInfo.station(j);
            for(int i=0;i<3;i++){
                int slot=i==0?PassengerInfo.HERE:i==1?PassengerInfo.NEXT:999;
                String en=PassengerInfo.en(slot,stop);
                table[j*3+i]=new Page[]{page(PassengerInfo.zh(slot,stop)),
                    page(en.substring(0,en.length()-stop.en().length()-1)),page(stop.en())};
            }
        }
        table[table.length-1]=new Page[]{page(PassengerInfo.zh(PassengerInfo.SMOKE,PassengerInfo.station(0))),
            page("Smoking is"),page("prohibited"),page("throughout the train")};
        return table;
    }
    private static Page[] pages(int slot,PassengerInfo.Stop stop){
        if(slot==PassengerInfo.SMOKE)return screens[screens.length-1];
        return screens[stop.index()*3+(slot==PassengerInfo.HERE?0:slot==PassengerInfo.NEXT?1:2)];
    }
    static double offset(int count,double elapsed){
        double phase=Math.clamp((elapsed+.5)*count/PassengerInfo.LENGTH-.5,0,count-1);
        int index=(int)phase;
        double t=Math.clamp((phase-index-.22)/.56,0,1);
        return WIDTH*(index+t*t*(3-2*t));
    }
    interface Strip {
        void draw(double x0,double x1,float u,float v,float U,float V);
    }
    static void draw(int slot,PassengerInfo.Stop stop,double elapsed,Strip target){
        var pages=pages(slot,stop);
        double left=offset(pages.length,elapsed);
        int i=(int)(left/WIDTH);
        run(pages[i],i*WIDTH-left,target);
        if(i+1<pages.length)run(pages[i+1],(i+1)*WIDTH-left,target);
    }
    private static void run(Page p,double x,Strip target){
        x+=p.lead;
        for(int j=0;j<p.text.length()&&x<WIDTH;j++){
            int cell=cells[p.text.charAt(j)],width=cell%32,index=cell/32;
            double end=x+width*p.scale;
            if(end>0&&end>x){
                double a=Math.max(0,x),b=Math.min(WIDTH,end);
                double u=(index%32)*32+2;
                float v=(index/32*32+1)/512f;
                target.draw(a,b,(float)((u+(a-x)/p.scale)/1024),v,
                    (float)((u+(b-x)/p.scale)/1024),v+26/512f);
            }
            x=end;
        }
    }
}
