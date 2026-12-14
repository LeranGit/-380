package rail380.client;

import java.io.File;
import java.util.Arrays;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageIO;
import rail380.app.*;
import rail380.client.RailRenderer.Frame;
import static rail380.app.Circuit.*;

/**
 * Offline regression views using actual production draw calls, textures,
 * passenger information and fleet packets. PreviewFilm supplies the software
 * rasterizer and procedural background only, not Minecraft terrain or FPS.
 */
public final class RingPreview implements RailScene.Output {
    private final PreviewFilm buffer=new PreviewFilm();
    private final RailScene east=new RailScene(),west=new RailScene(1),loop=new RailScene();
    private final File directory;
    private String only;
    private FleetView view;
    private Frame current;
    private boolean gallery;
    private double sectionZ=Double.NEGATIVE_INFINITY, sectionRoof=Double.NaN, sectionFrom, sectionTo, sectionFloor;
    private double captureX,captureY,captureZ;
    private int faceCursor;
    private final float[][] face=new float[4][9];
    public FleetView fleet(){return view;}
    public boolean visible(double x,double y,double z,double r,double below){ return buffer.visible(x,y,z,r,below); }
    public void beginTrack(){buffer.beginTrack();}
    public void beginPlates(){buffer.beginPlates();}
    public void beginStation(){buffer.beginStation();}
    public double daylight(){return buffer.daylight();}
    public void beginSeats(){buffer.beginSeats();}
    public void beginMarquee(){buffer.beginMarquee();}
    public void beginInfo(){buffer.beginInfo();}
    public void beginCabin(){buffer.beginCabin();}
    public void beginPosters(){buffer.beginPosters();}
    public void endTrack(){buffer.endTrack();}
    public void tex(float x,float y,float z,int c,float u,float v){
        if(!Double.isFinite(sectionZ)){buffer.tex(x,y,z,c,u,v);return;}
        clipped(x,y,z,c,u,v,true);
    }
    private float[][] clip(float[][] input,int axis,double plane){
        if(input.length==0)return input;
        var keep=new java.util.ArrayList<float[]>(8);
        float[] before=input[input.length-1];
        for(float[] after:input){
            boolean b=before[axis]>=plane,a=after[axis]>=plane;
            if(a!=b){
                float fraction=(float)((plane-before[axis])/(after[axis]-before[axis]));
                float[] cut=new float[9];
                for(int i=0;i<cut.length;i++)cut[i]=before[i]+fraction*(after[i]-before[i]);
                keep.add(cut);
            }
            if(a)keep.add(after);
            before=after;
        }
        return keep.toArray(float[][]::new);
    }
    public void vertex(float x,float y,float z,int c){
        if(!Double.isFinite(sectionZ)){buffer.vertex(x,y,z,c);return;}
        clipped(x,y,z,c,0,0,false);
    }
    private void submit(float[] p,boolean textured){
        int c=Math.round(p[3])<<16|Math.round(p[4])<<8|Math.round(p[5])|Math.round(p[6])<<24;
        if(textured)buffer.tex(p[0],p[1],p[2],c,p[7],p[8]);
        else buffer.vertex(p[0],p[1],p[2],c);
    }
    private void clipped(float x,float y,float z,int c,float u,float v,boolean textured){
        float[] q=face[faceCursor];
        q[0]=x;q[1]=y;q[2]=z;q[3]=c>>16&255;q[4]=c>>8&255;q[5]=c&255;q[6]=c>>>24;q[7]=u;q[8]=v;
        if(++faceCursor==4){
            boolean croppedRoof=Double.isFinite(sectionRoof);
            for(float[] point:face)croppedRoof&=captureX+point[0]>=sectionFrom&&captureX+point[0]<=sectionTo
                    &&Math.abs(captureY+point[1]-sectionRoof)<.78;
            if(!croppedRoof){
                float[][] polygon=clip(clip(face,2,sectionZ-captureZ),1,sectionFloor-captureY);
                if(polygon.length==4)for(float[] p:polygon)submit(p,textured);
                else for(int i=1;i<polygon.length-1;i++){
                    for(int k:new int[]{0,i,i+1,i+1}){
                        float[] p=polygon[k];submit(p,textured);
                    }
                }
            }
            faceCursor=0;
        }
    }
    private RingPreview(String destination){
        directory=new File(destination);
        if(!directory.isDirectory()&&!directory.mkdirs())throw new IllegalArgumentException(destination);
    }
    private void frame(int target,boolean aboard){
        byte[] ground=new byte[STOPS];
        for(int i=0;i<STOPS;i++)ground[i]=(byte)((3+i)%4);
        var route=new Circuit(Line.shuttle("A",.5,70,.5,0),8912026L,ground);
        var f=new Fleet(route);
        int delta=phase(target-START),focus=delta/PER_PLATFORM;
        for(int i=delta%PER_PLATFORM;i>0;i--)f.tick(0);
        var player=new Playback();
        player.accept(Fleet.map(route,8),0);
        if(aboard)f.train(focus).boardAtDoor(4);
        player.accept(f.packet(8,1,focus,aboard?1:0,false,(1<<TRAINS)-1),0);
        view=player.fleet();var m=view.motion(focus);
        if(m.phase()!=phase(target))throw new AssertionError("wrong view time");
        current=new Frame(view.route.path,m.nose(),true,view.route.variant(focus),
            false,false,m.door(),m.kmh(),null,false,0,view.passage(focus),null,
            aboard?f.train(focus).along():-1,m.tick(),duration(m.from()),0,0);
    }
    private void render(String label,double x,double y,double z,double tx,double ty,double tz,double focal)throws Exception{
        if(only!=null&&!only.equals(label))return;
        buffer.camera(x,y,z,tx,ty,tz,focal);
        captureX=x;captureY=y;captureZ=z;
        if(gallery){
            int st=view.route.nearest(x,z);
            var site=view.route.site(st);
            var layout=Circuit.main(st)?null:view.route.layout(st);
            double floor=site.y()-7.76;
            int color=layout==null?0x9eb483:switch(layout.terrain()){
                case WATER->0x80aca6;
                case PLAIN->0xafbd8a;
                case HILLS->0xaab988;
                case FOREST->0x91ad82;
            };
            buffer.modelBase(floor,color);
            if(layout!=null){
                for(var b:layout.boxes())if(b.part()==LocalStation.Part.WALKABLE||b.part()==LocalStation.Part.ROOF){
                    double offset=(b.y1()+7)*.35;
                    buffer.shadow(site.x()+b.x0()-offset,site.z()+b.z0()+.7*offset,site.x()+b.x1()-offset,site.z()+b.z1()+.7*offset,floor);
                }
            }
        }
        east.draw(new Frame(view.route.axis,0,true,current.variant()),x,y,z,false,this);
        west.draw(new Frame(view.route.parallel,0,true,current.variant()),x,y,z,false,this);
        loop.drawLoop(current,x,y,z,false,this);
        if(buffer.count!=0)throw new AssertionError("incomplete quad");
        if(only==null)ImageIO.write(buffer.image,"png",new File(directory,label+".png"));
        else only="";
        System.out.println(label+" "+Circuit.number(view.focus)+" CRH380"+current.variant());
    }
    private void station(int st)throws Exception{
        frame(departure(call(st,0))-166,false);
        var layout=view.route.layout(st);
        var origin=view.route.site(st);
        var facade=layout.anchor(LocalStation.Spot.NAME_SIGN);
        double x=origin.x(),y=origin.y(),z=origin.z();
        String name="station-"+st+"-"+layout.form().name();
        render(name,x+facade.x()+42,y+8,z-18,x+facade.x()-5,y+4.7,z,1190);
        if(st==10){
            render("station-hall",x+facade.x()-3.8,y+2.65,z+.35,x+18,y+3.37,z-.7,900);
            render("station-platform",x+5.35,y+2.74,z+8.7,x+.08,y+2.44,z+16.42,1000);
            render("station-coach",x+.08,y+2.65,z+12.1,x-.04,y+2.25,z+22.14,860);
            render("station-overview",x+105,y+97,z-112,x+14,y+5,z,1175);
        }
    }
    // These are photographs of the actual meshes in the software renderer,
    // not postcard art. There is no synthetic roof, post, plant or sign layer.
    private void district(int st)throws Exception{
        frame(departure(call(st,0))-166,false);
        var layout=view.route.layout(st);
        var p=view.route.site(st);
        var sign=layout.anchor(LocalStation.Spot.NAME_SIGN);
        var entry=layout.anchor(LocalStation.Spot.ENTRY);
        double x=p.x(),y=p.y(),z=p.z(),edge=layout.design().approachX();
        String id=String.format(java.util.Locale.ROOT,"s%02d",st+1);
        System.out.println(String.join("\t","SITE",id,view.route.name(st),PassengerInfo.station(view.route,st).en(),
            layout.design().title(),layout.design().description(),layout.terrain().name(),
            Integer.toString(layout.rooms().size()),Double.toString(edge)));
        // Frame the tour around each scheme's public approach, tower or garden.
        double[] camera=switch(st+1){
            // x from track, y from rail, z from site centre. Last four: aim and focal length.
            case 2  -> new double[]{182,32,59,91,8,-4,1090};
            case 3  -> new double[]{158,51,-59,82,5,2,1000};
            case 4  -> new double[]{155,16,33,104,7,0,860};
            case 5  -> new double[]{151,49,-29,82,4,3,980};
            case 6  -> new double[]{191,66,18,102,3,-8,910};
            case 7  -> new double[]{211,41,67,110,11,2,1060};
            case 8  -> new double[]{140,31,66,76,6,-2,980};
            case 9  -> new double[]{184,50,-75,93,6,-4,920};
            case 10 -> new double[]{156,25,53,94,6,0,920};
            case 11 -> new double[]{125,19,-54,76,6,0,1000};
            case 13 -> new double[]{204,46,77,109,8,2,1060};
            case 14 -> new double[]{162,16,-13,115,5,-3,850};
            case 15 -> new double[]{157,34,-31,88,6,6,950};
            case 16 -> new double[]{246,98,65,112,7,0,1010};
            case 17 -> new double[]{152,35,47,75,5,-2,1070};
            case 18 -> new double[]{194,38,-74,102,9,2,1030};
            case 19 -> new double[]{252,83,32,107,2,-4,938};
            case 20 -> new double[]{179,27,-68,113,7,-5,1070};
            case 21 -> new double[]{193,95,-13,98,4,-6,989};
            case 22 -> new double[]{255,93,-90,111,5,3,1090};
            default -> throw new AssertionError(st);
        };
        render(id,x+camera[0],y+camera[1],z+camera[2],x+camera[3],y+camera[4],z+camera[5],camera[6]);
        if(st==10){
            render("hall",x+entry.x()-2.8,y+2.7,z+.45,x+17,y+3.4,z-1,900);
            render("platform",x+5.35,y+2.74,z+8.7,x+.08,y+2.44,z+16.42,1000);
            render("coach",x+.08,y+2.65,z+12.1,x-.04,y+2.25,z+22.14,860);
            render("entry",x+sign.x()+29,y+5,z-8,x+sign.x()-4,y+4.75,z,1175);
        }
        if(st==5||st==15||st==18||st==21){
            render(id+"-gate",x+edge+36,y+3.7,z-5,x+edge-5,y+8.5,z,1020);
            render(id+"-walk",x+edge-15,y+2.73,z+.5,x+39,y+8.0,z+2,945);
            render(id+"-aerial",x+179,y+169,z+131,x+83,y+4,z-5,1220);
        }
    }
    private void ornate(int st)throws Exception{
        gallery=true;
        district(st);
        var l=view.route.layout(st);
        var p=view.route.site(st);
        double x=p.x(),y=p.y(),z=p.z(),e=l.design().approachX();
        String n=String.format(java.util.Locale.ROOT,"s%02d",st+1);
        render(n+"-arrival",x+e+72,y+18,z-31,x+e-15,y+13,z+1,1160);
        render(n+"-threshold",x+e+12,y+2.78,z+1.9,x+e-13,y+9.7,z-.4,930);
        render(n+"-human",x+e-.45,y+2.78,z+.55,x+e-20,y+5.0,z,825);
        render(n+"-inside",x+e-7.9,y+2.78,z-1.15,x+e-27,y+6.4,z+.5,780);
        render(n+"-yard",x+e-40,y+10,z-29,x+e-10,y+14,z,900);
    }
    private void atelier(int st)throws Exception{
        gallery=true;
        frame(departure(call(st,0))-166,false);
        var l=view.route.layout(st);
        var p=view.route.site(st);
        double x=p.x(),y=p.y(),z=p.z(),e=l.design().approachX();
        double frontage=l.anchor(LocalStation.Spot.ENTRY).x()+1;
        String n=String.format(java.util.Locale.ROOT,"s%02d",st+1);
        render(n+"-approach",x+e+44,y+10.7,z-24,x+e-18,y+9.6,z+1,880);
        render(n+"-eye",x+e-.43,y+2.78,z+.20,x+e-27,y+4.6,z-.45,865);
        render(n+"-exchange",x+frontage+15.6,y+7.1,z-16.2,x+frontage-7.5,y+8.5,z+1.0,655);
        render(n+"-lobby",x+frontage-2.8,y+2.78,z+.56,x+16,y+5.2,z+1.25,805);
        render(n+"-waiting",x+28.05,y+2.78,z+11.3,x+22.3,y+7.4,z-12.0,780);
        render(n+"-platform",x+5.66,y+2.78,z+42.3,x+6.9,y+4.25,z+75.1,780);
        render(n+"-above",x+e+43,y+65,z+62,x+e*.65,y+8,z,927);
    }
        private void south(int number)throws Exception{
        int st=number-1;
        gallery=true;frame(departure(call(st,0))-166,false);
        var p=view.route.site(st);
        double x=p.x(),y=p.y(),z=p.z();
        String tag=String.format(java.util.Locale.ROOT,"s%02d-",number);
        var l=view.route.layout(st);
        var path=l.walk(LocalStation.Walk.ENTRY_TO_HALL);
        var fore=l.anchor(LocalStation.Spot.FORECOURT);
        double e=fore.x()+2.4, side=(number==13||number==15||number==20||number==21||number==22)?1:-1;
        render(tag+"whole",x+e+25,y+71,z+82*side,x+e*.543,y+4.1,z+3*side,1142);
        render(tag+"eye",x+e-1.2,y+2.73,z+1.43,x+e-29,y+8.4,z,872);
        var from=path.get(2);
        var to=path.get(3);
        double tx=to.x()-from.x(),tz=to.z()-from.z(),r=Math.sqrt(tx*tx+tz*tz);
        render(tag+"road",x+from.x(),y+from.y()+1.62,z+from.z(),x+from.x()+tx/r*18,y+from.y()+5.93,z+from.z()+tz/r*18,930);
        render(tag+"town",x+e-7,y+23.1,z-44*side,x+e*.655,y+8,z+1,971);
        render(tag+"inside",x+31.55,y+2.73,z-2.18,x+13.7,y+7.8,z+6.54,848);
    }
    private void waterGate()throws Exception{
        int st=5;
        gallery=true;frame(departure(call(st,0))-166,false);
        var p=view.route.site(st);
        double x=p.x(),y=p.y(),z=p.z();
        render("s06-gate",x+175.91,y-5.35,z-3.2,x+137,y+4,z,883);
        render("s06-water",x+181,y+8.7,z-33,x+137.4,y+3.24,z+2.01,999);
        render("s06-promenade",x+137.7,y+9.86,z-16.55,x+135.8,y+9.4,z+6.84,847);
        render("s06-peak",x+177,y+36,z+55,x+112,y+2.4,z-4.5,1016);
        render("s06-mirror",x+156,y-5.38,z-17.31,x+137,y-4.2,z-12.1,822);
        render("s06-mural",x+21.2,y-10.01,z+6.65,x+8.4,y-9.46,z+7.9,1120);
        render("s06-glow",x+57.1,y-10.02,z+1.8,x+38.5,y-8.5,z-5.6,1060);
    }
    /** Chosen viewpoints of the built objects. "walk" is always on the
     * passenger side with the eye at standing height; a "sky" camera is free. */
    private void portrait(int number)throws Exception{
        int st=number-1;
        gallery=true;frame(departure(call(st,0))-166,false);
        var p=view.route.site(st);
        double x=p.x(),y=p.y(),z=p.z();
        String tag=String.format(java.util.Locale.ROOT,"s%02d-",number);
        switch(number){
        case 2 -> {
            render(tag+"sky",x+91.34,y+34.82,z-5.61,x+61.68,y+11.73,z+16.48,1034);
            render(tag+"walk",x+58.91,y+8.73,z+23.24,x+65.4,y+9.74,z+26.01,940);
            render(tag+"hall",x+88.37,y+27.91,z+60.19,x+60.16,y+14.64,z+26.81,1136);
            render(tag+"take1",x+74.18,y+2.73,z-6.68,x+60.08,y+13.21,z+21.65,1119);
            render(tag+"take2",x+64.31,y+8.73,z+21.06,x+65.11,y+9.23,z+26.39,911);
        }
        case 3 -> {
            render(tag+"sky",x+91.29,y+33.88,z-29.95,x+55.67,y+7.66,z+0.4,1086);
            render(tag+"walk",x+69.32,y+2.73,z+3.62,x+54.12,y+6.24,z+2.23,905);
            render(tag+"hall",x+62.93,y+10.73,z+13.68,x+51.85,y+8.07,z-1.18,887);
            render(tag+"take1",x+46.11,y+33.91,z+49.52,x+58.31,y+6.86,z+3.84,1121);
            render(tag+"take2",x+68.24,y+10.73,z+8.03,x+53.11,y+9.29,z+4.11,839);
        }
        case 5 -> {
            render(tag+"sky",x+91.27,y+32.83,z+40.26,x+52.79,y+6.17,z+1.57,1073);
            render(tag+"walk",x+63.33,y-2.13,z+24.02,x+43.61,y+2.59,z+22.24,861);
            render(tag+"hall",x+75.12,y+20.56,z-53,x+51.18,y+6.64,z-16.4,987);
            render(tag+"take1",x+44.7,y-2.13,z+24.08,x+60.41,y+2.88,z+21.46,774);
            render(tag+"take2",x+62.67,y+4.23,z+29.53,x+48.71,y+5.47,z+20.61,838);
        }
        case 8 -> {
            render(tag+"sky",x+91,y+28.2,z-33,x+55.66,y+6.75,z-2.17,1004);
            render(tag+"walk",x+70.23,y+2.73,z+1.42,x+60.59,y+9.63,z+0.28,875);
            render(tag+"hall",x+53.31,y+2.73,z+0.04,x+61.91,y+7.74,z-1.43,828);
            render(tag+"take1",x+88.63,y+8.38,z+1.51,x+64.48,y+7.76,z-1.23,909);
            render(tag+"take2",x+69.19,y+6.73,z+12.81,x+56.81,y+6.76,z+10.81,836);
            render(tag+"take3",x+49.88,y+2.73,z+4.17,x+62.08,y+8.85,z+0.86,899);
        }
        case 10 -> {
            render(tag+"sky",x+92.11,y+36.26,z-22.16,x+59.54,y+7.33,z+6.77,1056);
            render(tag+"walk",x+60.85,y+2.73,z+2.95,x+61.41,y+6.76,z+19.55,1031);
            render(tag+"hall",x+61.16,y+9.13,z-.23,x+61.4,y+9.05,z+19.02,894);
            render(tag+"take1",x+60.85,y+3.96,z+22.34,x+60.88,y+8.97,z+2.66,820);
            render(tag+"take2",x+46.19,y+29.54,z-38.48,x+60.62,y+6.83,z+7.76,1091);
            render(tag+"take3",x+71.89,y+9.13,z+7.73,x+62.4,y+7.11,z+20.61,856);
        }
        case 11 -> {
            render(tag+"sky",x+94.2,y+27.49,z-29.67,x+56.61,y+8.37,z+3.4,1023);
            render(tag+"walk",x+66.91,y+2.73,z+.36,x+49.81,y+6.93,z+.58,903);
            render(tag+"hall",x+46.34,y+8.33,z+7.11,x+56.43,y+6.73,z+.47,865);
            render(tag+"take1",x+62.54,y+2.73,z+5.34,x+54.88,y+6.51,z-2.23,856);
            render(tag+"take2",x+94.23,y+7.67,z+.61,x+61.11,y+6.81,z+.55,865);
            render(tag+"take3",x+39.64,y+2.73,z+.26,x+55.81,y+7.34,z+3.66,883);
        }
        case 6 -> {
            render(tag+"sky",x+184.33,y+7.26,z-32.4,x+141.21,y+4.1,z+.22,1126);
            render(tag+"walk",x+168.67,y-5.38,z-5.06,x+137.22,y+3.15,z-.21,892);
            render(tag+"hall",x+40.76,y-10.07,z-4.86,x+53.72,y-8.11,z+6.22,944);
        }
        case 7 -> {
            render(tag+"sky",x-60.73,y+43.2,z+80.9,x+10.1,y+16.1,z+11.45,1018);
            render(tag+"walk",x-19.87,y+15.53,z+11.53,x+16.5,y+14.01,z+23.6,833);
            render(tag+"hall",x-10.12,y+3.85,z+53.47,x-7.98,y+11.56,z+8.9,1093);
        }
        case 13 -> {
            render(tag+"sky",x+154.11,y+41.63,z+59.75,x+105.21,y+8.23,z+6.61,1102);
            render(tag+"walk",x+114.84,y+2.73,z-6.4,x+93.52,y+5.34,z-1.32,940);
            render(tag+"hall",x+133.35,y-.87,z+43.92,x+104.22,y+8.91,z+.82,911);
            render(tag+"take1",x+91.94,y+2.73,z-11.7,x+97.14,y+5.6,z-0.55,906);
            render(tag+"take2",x+104.8,y+2.73,z-12.36,x+94.72,y+4.75,z-0.44,1011);
            render(tag+"take3",x+104.1,y+4.52,z-27.8,x+88.42,y+6.3,z-3.8,1093);
        }
        case 14 -> {
            render(tag+"sky",x+125.65,y+32.81,z-44.47,x+81.16,y+8.35,z+2,1105);
            render(tag+"walk",x+82.51,y+2.73,z+20.33,x+79.81,y+9.13,z+1.87,892);
            render(tag+"hall",x+109.6,y+2.73,z+2.94,x+83.92,y+9.77,z+10.31,924);
            render(tag+"take1",x+68.6,y+2.73,z+16.21,x+82.62,y+5.58,z+1.45,976);
            render(tag+"take2",x+88.55,y+2.73,z+17.07,x+76.22,y+4.74,z+1.57,941);
            render(tag+"take3",x+99.72,y+19.66,z-28.13,x+80.16,y+7.72,z+7.34,936);
        }
        case 15 -> {
            render(tag+"sky",x+150.62,y+39.36,z+49.31,x+88.31,y+11.43,z+9.4,1108);
            render(tag+"walk",x+102.51,y+2.73,z+1.86,x+80.1,y+7.31,z-1.59,976);
            render(tag+"hall",x+84.09,y+2.73,z-10.12,x+67.43,y+6.71,z-3.66,913);
        }
        case 16 -> {
            render(tag+"sky",x+172.62,y+30.32,z+12.36,x+138.92,y+6.41,z+39.22,1077);
            render(tag+"walk",x+138.4,y+2.73,z+.11,x+139.1,y+8.64,z+40.75,962);
            render(tag+"hall",x+138.4,y-2.07,z+25.57,x+139.1,y+4.43,z+40.75,894);
            render(tag+"crown",x+139.1,y+5.93,z+40.75,x+139.15,y+11.16,z+40.85,651);
            render(tag+"well",x+135.98,y+5.93,z+47.9,x+140.7,y+7.7,z+40.25,863);
        }
        case 17 -> {
            render(tag+"sky",x+130.4,y+37.21,z-34.5,x+87.4,y+13.41,z+9.46,1007);
            render(tag+"walk",x+100.81,y+2.73,z+4.94,x+82.72,y+9.11,z+12.31,924);
            render(tag+"hall",x+83.41,y+2.73,z-4.07,x+85.03,y+9.22,z+13.41,820);
            render(tag+"take1",x+85.21,y+6.73,z+4.83,x+85.21,y+10.34,z+13.18,643);
            render(tag+"take2",x+80.62,y+6.73,z+3.32,x+85.42,y+10.55,z+13.28,796);
            render(tag+"take3",x+89.31,y+6.73,z+4.66,x+85.21,y+10.55,z+13.14,722);
        }
        case 18 -> {
            render(tag+"sky",x+183.7,y+49.3,z+48.93,x+116.47,y+16.7,z-1.38,1222);
            render(tag+"walk",x+111.47,y+2.73,z+13.64,x+94.62,y+7.42,z+14.13,903);
            render(tag+"hall",x+82.11,y+2.73,z+5.47,x+67.33,y+9.14,z+2.58,915);
        }
        case 19 -> {
            render(tag+"sky",x+187.7,y+39.82,z-23.62,x+132.36,y+12.86,z+32,1081);
            render(tag+"walk",x+137.2,y+9.13,z+31.93,x+118.13,y+10.23,z+33.46,959);
            render(tag+"hall",x+91.6,y-3.67,z+29.86,x+91.6,y-3,z+47.15,943);
            render(tag+"ware",x+125.4,y+9.13,z+31.93,x+129.43,y+10.31,z+34.57,909);
            render(tag+"blue",x+121.89,y+2.73,z+9.12,x+114.97,y+15.94,z+33.78,1117);
        }
        case 20 -> {
            render(tag+"sky",x+114.81,y+24.23,z+20.66,x+84.29,y+3.92,z-18.07,1179);
            render(tag+"walk",x+99.41,y+2.73,z-10.44,x+70.65,y+6.34,z-24.16,1007);
            render(tag+"hall",x+84.59,y+2.73,z-20.24,x+66.91,y+5.05,z-26.89,981);
            render(tag+"take1",x+98.4,y+2.73,z-11.66,x+83.17,y+5.11,z-30.4,982);
            render(tag+"take2",x+86.1,y+2.73,z-13.37,x+70.38,y+5.98,z-28.51,964);
            render(tag+"take3",x+71.1,y+2.73,z-13.6,x+89.7,y+4.02,z-23.44,1117);
        }
        case 21 -> {
            render(tag+"sky",x+143.44,y+52.98,z-47.22,x+103.27,y+5.12,z+.61,1111);
            render(tag+"walk",x+120,y+2.73,z-12.64,x+97.04,y+6.22,z-16.17,979);
            render(tag+"hall",x+111.55,y+2.73,z-13.82,x+111.19,y+7.87,z-28.22,899);
            render(tag+"take1",x+105.44,y+2.73,z-13.91,x+111.72,y+7.48,z-28.3,943);
            render(tag+"take2",x+115.82,y+2.73,z-14.46,x+111.42,y+7.3,z-28.12,860);
            render(tag+"take3",x+102.11,y+2.73,z+6.31,x+110.87,y+6.22,z-0.37,804);
        }
        case 22 -> {
            render(tag+"sky",x+179.56,y+52.06,z-64.52,x+116.55,y+12.28,z+.64,1285);
            render(tag+"walk",x+184.17,y+2.73,z+1.84,x+146.91,y+11.15,z-5.1,964);
            render(tag+"hall",x+126.07,y+9.13,z-6.41,x+89.28,y+13.51,z-.25,953);
        }
        default->throw new IllegalArgumentException("no southern portrait "+number);
        }
    }
    private void spatial(int st)throws Exception{
        gallery=true;
        frame(departure(call(st,0))-166,false);
        var l=view.route.layout(st);
        var p=view.route.site(st);
        double x=p.x(),y=p.y(),z=p.z(),e=l.design().approachX();
        String n=String.format(java.util.Locale.ROOT,"s%02d",st+1);
        if(st==5){
            render(n+"-entry",x+106,y-4.25,z-12,x+89,y-6.73,z+.3,970);
            render(n+"-cavern",x+55.35,y-10.02,z-.4,x+29.6,y-9.1,z+3.8,900);
            render(n+"-art",x+54.4,y-10.02,z-1.7,x+42.7,y-8.54,z-7.2,865);
            render(n+"-under-rail",x-7.7,y-10.02,z-.24,x+7.7,y-9.62,z+.4,810);
            render(n+"-skylight",x+44.7,y-10.01,z-3.6,x+47.3,y-6.97,z+4.0,790);
            gallery=false;sectionZ=z-3.42;sectionFloor=y-12.18;sectionRoof=y-7.22;sectionFrom=x+8;sectionTo=x+75.5;
            render(n+"-section",x+63,y+16,z-83,x+31,y-4,z+4,1230);
            sectionZ=Double.NEGATIVE_INFINITY;sectionRoof=Double.NaN;gallery=true;
        }else if(st==6){
            render(n+"-through",x-10,y+3.45,z+48,x-7.2,y+12.4,z+10,950);
            render(n+"-across",x-61,y+38,z+91,x+20,y+19,z+19,1030);
            render(n+"-ensemble",x+37,y+32,z+94,x+26,y+19,z+17,1080);
            render(n+"-observation",x-20,y+15.58,z+12.82,x+1,y+9.5,z+28,920);
            render(n+"-rail-gallery",x+2.8,y+15.58,z+11.05,x-26.8,y+16.3,z+8.4,865);
            render(n+"-belvedere",x-10.62,y+15.58,z+16.42,x+3.52,y+9.71,z+29.63,900);
            render(n+"-sky-garden",x+35.1,y+15.58,z+10.52,x+8.07,y+15.18,z+12.41,870);
            render(n+"-tower-window",x+121.0,y+41.14,z-18.3,x+85.39,y+34.6,z+10.11,917);
            render(n+"-tower",x+160,y+36,z-64,x+80,y+31,z+21,943);
            render(n+"-tower-base",x+117,y+2.78,z-.4,x+78,y+22,z+28,875);
            render(n+"-tower-interior",x+88,y+15.58,z+12.2,x+43,y+16.1,z+11.0,881);
            render(n+"-upper",x+114,y+53.98,z+32.5,x+105,y+44,z+55.0,840);
            render(n+"-high",x+135,y+57,z+94,x+78,y+28,z+14.4,1030);
        }else if(st==15){
            render(n+"-retaining",x+138.4,y-2.02,z+33.6,x+122.0,y-1.3,z+24.52,970);
            render(n+"-lotus-gallery",x+120.38,y+1.58,z+49.36,x+140.83,y-2.63,z+41.8,890);
            render(n+"-court",x+174,y+18,z+51,x+131,y-.55,z+22,985);
            render(n+"-spiral",x+140.71,y+5.98,z+52.55,x+130.35,y-2.55,z+41.2,966);
            render(n+"-descent",x+138.4,y+2.78,z+11.4,x+135.5,y-2.92,z+41.4,889);
            render(n+"-below",x+140.7,y-2.02,z+35.4,x+126,y+.40,z+49,920);
            render(n+"-high",x+188,y+46,z+66,x+131,y+1.6,z+20,1120);
        }else{
            render(n+"-city",x+177,y+18,z-19,x+129,y+6,z+29,1065);
            render(n+"-upper",x+136.0,y+9.18,z+24.51,x+109,y+6,z+11.0,920);
            render(n+"-tea-street",x+171.9,y+2.78,z+1.82,x+160.5,y+3.04,z+4.62,910);
            render(n+"-market",x+170.9,y+2.78,z+1.42,x+106.1,y+4.3,z-2.27,955);
            render(n+"-town",x+169.1,y+2.79,z-15.2,x+139.0,y+5.4,z-25.0,835);
            render(n+"-covered",x+94.41,y-3.61,z+32.19,x+89.8,y-3.13,z+26.5,900);
            render(n+"-high",x+192,y+42,z+61,x+116,y+3,z+21,1200);
        }
    }
    private void realm(int st)throws Exception{
        if(st==5||st==6||st==15||st==18){spatial(st);return;}
        gallery=true;
        frame(departure(call(st,0))-166,false);
        var l=view.route.layout(st);var p=view.route.site(st);
        double x=p.x(),y=p.y(),z=p.z(),e=l.design().approachX();
        var goal=l.anchor(LocalStation.Spot.GALLERY);
        String n=String.format(java.util.Locale.ROOT,"s%02d",st+1);
        double s=Math.signum(goal.z());
        double[] c=switch(st+1){
            case 2->new double[]{74.2,2.77,-5.83,59.12,8.04,17.1,860};
            case 3->new double[]{69.32,2.78,7.88,53.42,3.82,-1.85,877};
            case 5->new double[]{64.40,-2.08,24.08,49.81,2.57,17.69,910};
            case 8->new double[]{66.29,2.77,1.2,54.42,7.81,0.08,855};
            case 10->new double[]{68.01,2.77,-7.31,59.51,7.2,23.68,950};
            case 11->new double[]{65.54,2.77,20.6,48.69,4.36,22.41,865};
            default->null;
        };
        if(c!=null)render(n+"-public-eye",x+c[0],y+c[1],z+c[2],x+c[3],y+c[4],z+c[5],c[6]);
        if(st==1)render(n+"-observatory",x+62.33,y+8.72,z+23.54,x+65.37,y+9.18,z+26.15,790);
        if(st==4)render(n+"-water-street",x+72.57,y+13.11,z+26.17,x+51.18,y+3.64,z+20.11,890);
        if(st==10)render(n+"-span",x+58.26,y+2.77,z+15.8,x+55.27,y+11.3,z-7.4,790);

        render(n+"-whole",x+e+30,y+40.1,z+41*s,x+(e+goal.x())*.52,y+goal.y()*.5,z+goal.z()*.51,988);
        render(n+"-arrival",x+e+31,y+8.85,z-18*s,x+e-23,y+3.5,z+goal.z()*.31,895);
        if(st==3){
            render(n+"-gatecraft",x+98.4,y+4.55,z+2.91,x+81.8,y+5.88,z+.62,895);
            render(n+"-drumtower",x+111.5,y+24,z-27,x+82.1,y+15.2,z-.7,900);
            render(n+"-tower-eye",x+112.5,y+2.82,z-9.4,x+84.3,y+13.3,z,860);
        }
        if(st==8){
            render(n+"-facets",x+84.2,y+3.62,z-3.9,x+69.92,y+4.22,z-13.27,945);
            render(n+"-mingtang",x+102.3,y+30.6,z-33.5,x+65.5,y+17.1,z-5.4,890);
            render(n+"-caisson",x+71.1,y+3.15,z-4.4,x+66.0,y+20.4,z-5.85,760);
            render(n+"-hall-eye",x+105.0,y+2.79,z+4.6,x+65.5,y+14.6,z-5.7,920);
        }
        var path=l.walk(LocalStation.Walk.PUBLIC_GALLERY);
        var threshold=path.get(Math.max(1,path.size()-5));
        double dy=goal.y()>=threshold.y()?1.73:1.68;
        render(n+"-approach",x+threshold.x(),y+threshold.y()+dy,z+threshold.z(),
           x+goal.x(),y+goal.y()+1.7,z+goal.z(),875);
        double tx=goal.x()-Math.copySign(Math.min(19,Math.abs(goal.x()-threshold.x())+3),goal.x()-threshold.x());
        render(n+"-from-room",x+goal.x(),y+goal.y()+1.67,z+goal.z(),x+tx,y+threshold.y()+2.1,z+threshold.z(),830);
    }
    private void display(String label,int elapsed)throws Exception{
        frame(departure(call(11,0))+elapsed,true);
        double mid=current.nose()+12.75+4*25.5;
        var from=view.route.path.at(mid+5.74);
        var to=view.route.path.at(mid+8.24);
        render(label,from.x(),from.y()+2.845,from.z(),to.x(),to.y()+2.985,to.z(),1590);
    }
    private void showcase()throws Exception{
        gallery=true;
        for(int i=0;i<STOPS;i++)if(!Circuit.main(i))district(i);
        display("next",PassengerInfo.NEXT+12);
        display("english",PassengerInfo.NEXT+85);
        display("pinyin",PassengerInfo.NEXT+150);
        display("smoke",PassengerInfo.SMOKE+15);
        display("speed",840);
        display("near",duration(call(11,0))-PassengerInfo.APPROACH+17);
        turn();
    }
    private void turn()throws Exception{
        int call=STOPS-1;
        frame(departure(call)+duration(call)/2,false);
        var p=view.route.path.at(current.nose()+65);
        double a=Math.toRadians(p.yaw()),rx=Math.cos(a),rz=Math.sin(a);
        render("turn",p.x()+39*rx+117*rz,p.y()+25,p.z()+39*rz-117*rx,p.x(),p.y(),p.z(),1330);
    }
    /** Front and interior: no camera clipping planes, no post-process lights. */
    private BufferedImage plate(int station,String lens)throws Exception{
        String n=String.format(java.util.Locale.ROOT,"s%02d-",station);
        only=n+lens;
        if(station==4||station==7||station==9)realm(station-1);
        else if(lens.equals("promenade"))waterGate();
        else portrait(station);
        if(!"".equals(only))throw new IllegalArgumentException("No camera "+only);
        only=null;
        return buffer.image;
    }
    private static void printJpeg(File output,BufferedImage image)throws Exception{
        var writer=ImageIO.getImageWritersByFormatName("jpeg").next();
        var settings=writer.getDefaultWriteParam();
        settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        settings.setCompressionQuality(.94f);
        try(var out=ImageIO.createImageOutputStream(output)){
            writer.setOutput(out);
            writer.write(null,new javax.imageio.IIOImage(image,null,null),settings);
        }finally{writer.dispose();}
    }
    /** Export paired 16:9 photographs of all 20 renderable stations using two fixed day times. */
    private static void book(String target)throws Exception{
        String[] views={
            "2 hall *take2","3 *sky walk","4 drumtower *tower-eye","5 hall *take2",
            "6 *sky promenade","7 tower *through","8 take1 *take3","9 mingtang *caisson",
            "10 sky *walk","11 take2 *take3","13 sky *take2","14 *take3 *walk",
            "15 sky *walk","16 *sky well","17 sky *take2","18 *sky *walk",
            "19 sky *hall","20 sky *hall","21 sky *hall","22 sky *walk"
        };
        System.setProperty("h380.hour","6000");
        var day=new RingPreview(target);
        System.setProperty("h380.hour","18000");
        var night=new RingPreview(target);
        for(String row:views){
            var c=row.split(" ");int i=Integer.parseInt(c[0]);
            var diptych=new BufferedImage(1928,540,BufferedImage.TYPE_INT_RGB);
            var g=diptych.createGraphics();
            g.setColor(new java.awt.Color(0xf4efe5));g.fillRect(0,0,1928,540);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            for(int k=0;k<2;k++){
                String camera=c[k+1];boolean dark=camera.startsWith("*");
                var frame=(dark?night:day).plate(i,dark?camera.substring(1):camera);
                g.drawImage(frame,k*968,0,960,540,null);
                if(i==6&&k==0)printJpeg(new File(target,"water.jpg"),frame);
            }
            g.dispose();
            printJpeg(new File(target,String.format(java.util.Locale.ROOT,"s%02d.jpg",i)),diptych);
        }
        printJpeg(new File(target,"sunken.jpg"),day.plate(6,"hall"));
        printJpeg(new File(target,"bridge.jpg"),day.plate(7,"observation"));
        printJpeg(new File(target,"theatre.jpg"),night.plate(10,"take3"));
    }
    public static void main(String[] args)throws Exception{
        if(args.length==2&&args[1].equals("book")){book(args[0]);return;}
        var job=new RingPreview(args[0]);
        if(args.length>1&&args[1].equals("south")){for(int i=2;i<args.length;i++)job.south(Integer.parseInt(args[i]));return;}
        if(args.length>1&&args[1].equals("portrait")){for(int i=2;i<args.length;i++)job.portrait(Integer.parseInt(args[i]));return;}
        if(args.length>1&&args[1].equals("lake")){job.waterGate();return;}
        if(args.length>1&&args[1].equals("showcase")){job.showcase();return;}
        if(args.length>1&&args[1].equals("ornate")){for(int i=2;i<args.length;i++)job.ornate(Integer.parseInt(args[i])-1);return;}
        if(args.length>1&&args[1].equals("realms")){if(args.length>2){for(int n=2;n<args.length;n++)job.realm(Integer.parseInt(args[n])-1);}else for(int i=0;i<STOPS;i++)if(!Circuit.main(i))job.realm(i);return;}
        if(args.length>1&&args[1].equals("spatial")){if(args.length>2){for(int n=2;n<args.length;n++)job.spatial(Integer.parseInt(args[n])-1);}else for(int i:new int[]{5,6,15,18})job.spatial(i);return;}
        if(args.length>1&&args[1].equals("atelier")){
            if(args.length>2)for(int i=2;i<args.length;i++)job.atelier(Integer.parseInt(args[i])-1);
            else for(int i=0;i<STOPS;i++)if(!Circuit.main(i))job.atelier(i);
            return;
        }
        for(int i:new int[]{7,8,9,10})job.station(i);
        job.turn();
    }
}
