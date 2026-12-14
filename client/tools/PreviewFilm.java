package rail380.client;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.*;
import java.util.Arrays;
import java.util.Locale;
import javax.imageio.ImageIO;
import rail380.app.Line;
import rail380.geometry.Route;
import rail380.sim.Pilot;

/**
 * Offline footage of actual RailScene geometry and fractional Pilot positions.
 * The procedural landscape, light, labels and camera path belong only to this preview.
 */
public final class PreviewFilm implements RailScene.Output {
    final int w=1920, h=1080;
    final BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
    final int[] pixel=((DataBufferInt)image.getRaster().getDataBuffer()).getData();
    final byte[] raw=new byte[3*w*h];
    final float[] depth=new float[w*h];
    final Line line=Line.demo("A",0,80,0,0,false,true);
    final Route route=line.route();
    final Pilot pilot=line.plan(route,false);
    final RailScene scene=new RailScene();

    double up, ahead, side, right, focal;
    double ex,ey,ez;
    int count;
    double opacity=1;
    private final int[] plates=readAtlas("station_plates");
    public void beginPlates(){begin(plates);}
    private final int[] station=readAtlas("station_ink");
    private final double daylight=StationLight.daylight(Long.getLong("h380.hour",6000));
    private final int hazeColor=blend(0x203448,0xcddedd,daylight);
    public double daylight(){return daylight;}
    public void beginStation(){begin(station);}
    private final int[] led=readAtlas("pa_led");
    private final int[] infos=readAtlas("passenger_info");
    private final int[] rails=readAtlas("track"),seats=readAtlas("seats"),cabin=readAtlas("cabin");
    private final int[] posters=readAtlas("posters");
    private int[] atlas=rails;
    private int atlasHeight=1024;
    private double tu,tv;
    private boolean textured;
    private static int[] readAtlas(String key){
        try(var in=PreviewFilm.class.getResourceAsStream("/assets/harmony380/textures/"+key+".png")){
            var texture=ImageIO.read(in);
            if(texture.getWidth()!=1024||texture.getHeight()!=(key.equals("passenger_info")?2048:key.equals("cabin")||key.equals("pa_led")?512:1024))
                throw new IOException("Unexpected texture dimensions: "+key);
            return texture.getRGB(0,0,1024,texture.getHeight(),null,0,1024);
        }catch(IOException e){ throw new UncheckedIOException(e); }
    }
    private void begin(int[] texture){atlas=texture;atlasHeight=texture.length/1024;textured=true;}
    public void beginTrack(){begin(rails);}
    public void beginSeats(){begin(seats);}
    public void beginMarquee(){begin(led);}
    public void beginInfo(){begin(infos);}
    public void beginCabin(){begin(cabin);}
    public void beginPosters(){begin(posters);}
    public void endTrack(){textured=false;tu=tv=0;}
    public void tex(float x,float y,float z,int c,float u,float v){
        tu=u*1024-.5;tv=v*atlasHeight-.5;vertex(x,y,z,c);
    }
    private int surface(double u,double v,int c){
        int a=Math.clamp((int)u,0,1022), b=Math.clamp((int)v,0,atlasHeight-2);
        int k=1024*b+a;
        double x=Math.clamp(u-a,0,1), y=Math.clamp(v-b,0,1);
        int col=blend(blend(atlas[k],atlas[k+1],x),blend(atlas[k+1024],atlas[k+1025],x),y);
        return ((col>>16&255)*(c>>16&255)/255<<16)|((col>>8&255)*(c>>8&255)/255<<8)|(col&255)*(c&255)/255;
    }
    record Vertex(double x,double y,double z,int rgb,double u,double v) {
        Vertex near(Vertex other) {
            double t=(.045-z)/(other.z-z);
            return new Vertex(x+t*(other.x-x),y+t*(other.y-y),.045,blend(rgb,other.rgb,t),u+t*(other.u-u),v+t*(other.v-v));
        }
    }
    final Vertex[] quad=new Vertex[4], clipped=new Vertex[8];

    private static int blend(int a,int b,double weight) {
        double r=1-weight;
        return (int)((a>>16&255)*r+(b>>16&255)*weight)<<16 |
               (int)((a>>8 &255)*r+(b>>8 &255)*weight)<<8 |
               (int)((a&255)*r+(b&255)*weight);
    }
    private static double ease(double x) {
        x=Math.clamp(x,0,1);
        return x*x*(3-2*x);
    }
    private static int random(int x,int z) {
        int a=x*217237+z*391621;
        a=(a^(a>>>16))*0x7feb352d;
        a=(a^(a>>>15))*0x846ca68b;
        return (a^(a>>>16))&0x7fffffff;
    }

    void camera(double x,double y,double z,double tx,double ty,double tz,double f) {
        ex=x; ey=y; ez=z;
        double dx=tx-x, dy=ty-y, dz=tz-z, dist=Math.hypot(dx,dz);
        right=dz/dist;
        side=-dx/dist;
        double norm=Math.hypot(dist,dy);
        ahead=dist/norm;
        up=-dy/norm;
        focal=f;
        Arrays.fill(depth,0);
        // Sky and distant stepped mountain silhouettes, atmospheric perspective.
        double horizon=h*.5-up*focal/ahead;
        for (int j=0; j<h; j++) {
            int color=blend(blend(0x08102b,0x639ac5,daylight),blend(0x31435b,0xe7f0ec,daylight),ease((j-horizon+700)/735));
            Arrays.fill(pixel,j*w,j*w+w,color);
        }
        for(int i=0;i<w;i+=5) {
            double ang=Math.atan2(-side,right)+Math.atan((w*.5-i)/focal);
            for(int l=0;l<3;l++) {
                double u=ang+.6*l+(ex+ez)*.00014*(l+1);
                double rise=.13-l*.035+(.045-.006*l)*Math.sin(10*u)+.013*Math.sin(29*u)+.006*Math.cos(91*u);
                int edge=(int)(horizon-focal*rise)/5*5;
                int color=blend(l==0?0x25374b:l==1?0x1f3040:0x182a37,l==0?0xb7ced8:l==1?0xa9c4cb:0x93b2b5,daylight);
                for (int j=Math.max(0,edge);j<h;j++) {
                    int at=j*w+i;
                    pixel[at]=pixel[at+1]=pixel[at+2]=pixel[at+3]=pixel[at+4]=color;
                }
            }
        }
    }

    public boolean visible(double x,double y,double z,double r,double below) {
        return (z-ez)*right-(x-ex)*side > -r*1.5;
    }
    public void vertex(float x,float y,float z,int argb) {
        double horizontal=right*z-side*x;
        quad[count++]=new Vertex(-right*x-side*z,up*horizontal+ahead*y,ahead*horizontal-up*y,argb & 0xffffff,tu,tv);
        if (count<4) return;
        count=0;
        int n=0;
        Vertex a=quad[3];
        double sum=0;
        for(Vertex b : quad) {
            if ((a.z>=.045)!=(b.z>=.045)) clipped[n++]=a.near(b);
            if(b.z>=.045) clipped[n++]=b;
            sum+=b.z;
            a=b;
        }
        if(n<3)return;
        opacity=(argb>>>24)/255.;
        double haze=siteMode?.78*ease((sum*.25-76)/488):.89*ease((sum*.25-47)/375);
        int color=blend(argb,hazeColor,haze);
        for (int i=2; i<n; i++) triangle(clipped[0],clipped[i-1],clipped[i],color,haze);
    }

    // Linear inverse depth and incremental barycentric coordinates.
    private void triangle(Vertex a,Vertex b,Vertex c,int color,double haze) {
        boolean grad=a.rgb!=b.rgb||a.rgb!=c.rgb;
        double izA=1/a.z,izB=1/b.z,izC=1/c.z;
        double ax=w*.5+a.x*focal*izA, ay=h*.5-a.y*focal*izA;
        double bx=w*.5+b.x*focal*izB, by=h*.5-b.y*focal*izB;
        double cx=w*.5+c.x*focal*izC, cy=h*.5-c.y*focal*izC;
        double area=(by-cy)*(ax-cx)+(cx-bx)*(ay-cy);
        if(textured?Math.abs(area)<1e-7:area>=-1e-7)return;
        int left=(int)Math.max(0,Math.min(ax,Math.min(bx,cx)));
        int top=(int)Math.max(0,Math.min(ay,Math.min(by,cy)));
        int bottom=(int)Math.min(h-1,Math.max(ay,Math.max(by,cy)));
        int limit=(int)Math.min(w-1,Math.max(ax,Math.max(bx,cx)));
        if(left>limit||top>bottom)return;
        double uix=(by-cy)/area, uiy=(cx-bx)/area;
        double vix=(cy-ay)/area, viy=(ax-cx)/area;
        for(int y=top;y<=bottom;y++) {
            double u=uix*(left-cx)+uiy*(y-cy),v=vix*(left-cx)+viy*(y-cy);
            int dst=y*w+left;
            for (int x=left;x<=limit;x++,dst++,u+=uix,v+=vix) {
                if (u<0||v<0||u+v>1) continue;
                float inv=(float)(izC+u*(izA-izC)+v*(izB-izC));
                if(inv>depth[dst]) {
                    if(grad){
                        double du=u*izA/inv,dv=v*izB/inv;
                        double rest=Math.max(0,1-du);
                        int bc=blend(c.rgb,b.rgb,Math.clamp(dv/Math.max(1.e-8,rest),0,1));
                        color=blend(blend(bc,a.rgb,du),hazeColor,haze);
                    }
                    if(textured){
                        double du=u*izA/inv,dv=v*izB/inv;
                        double tx=c.u+(a.u-c.u)*du+(b.u-c.u)*dv;
                        double ty=c.v+(a.v-c.v)*du+(b.v-c.v)*dv;
                        color=blend(surface(tx,ty,grad?color:a.rgb),hazeColor,haze);
                    }
                    if(opacity>=.999){depth[dst]=inv;pixel[dst]=color;}
                    else pixel[dst]=blend(pixel[dst],color,opacity);
                }
            }
        }
    }

    private void point(double x,double y,double z,int c) {
        vertex((float)(x-ex),(float)(y-ey),(float)(z-ez),c|0xff000000);
    }
    private void top(double x,double y,double z,double X,double Z,int c) {
        point(x,y,Z,c);point(X,y,Z,c);point(X,y,z,c);point(x,y,z,c);
    }
    private void block(double x,double y,double z,double X,double Y,double Z,int color) {
        top(x,Y,z,X,Z,color);
        int c=blend(color,0x294654,ex<x?.35:.15);
        if(ex<x) {
            point(x,y,z,c);point(x,y,Z,c);point(x,Y,Z,c);point(x,Y,z,c);
        } else if(ex>X) {
            point(X,y,Z,c);point(X,y,z,c);point(X,Y,z,c);point(X,Y,Z,c);
        }
        c=blend(color,0x284150,ez<z?.21:.43);
        if(ez<z) {
            point(X,y,z,c);point(x,y,z,c);point(x,Y,z,c);point(X,Y,z,c);
        } else if(ez>Z) {
            point(x,y,Z,c);point(X,y,Z,c);point(X,Y,Z,c);point(x,Y,Z,c);
        }
    }
    // An explicit model base at the public stair's landing. Unlike landscape(),
    // no houses or trees are invented near the station for these stills.
    boolean siteMode;
    void modelBase(double ground,int tint){
        siteMode=true;
        tint=blend(0x192b38,tint,daylight);
        int pale=blend(tint,0xf3e7c6,.16*daylight);
        for(int j=0;j<h;j++){
            double v=(h*.5-j-.5)/focal,den=v*ahead-up;
            if(den>=0)continue;
            double dist=(ground-ey)/den;
            if(dist<=0||dist>2200)continue;
            double along=ahead+up*v;
            double mist=.84*ease((dist-130)/620);
            for(int i=0;i<w;i++){
                double u=(i+.5-w*.5)/focal;
                double x=ex-dist*(u*right+along*side),z=ez+dist*(along*right-u*side);
                int cx=(int)Math.floor(x/32),cz=(int)Math.floor(z/32);
                int shade=random(cx,cz)%9;
                int tone=blend(tint,pale,shade/8.);
                if(dist<260&&(x-cx*32<.18||z-cz*32<.18))tone=blend(tone,0x5d786f,.25);
                int at=j*w+i;
                pixel[at]=blend(tone,blend(0x192c39,0x94b2b4,daylight),mist);
                depth[at]=(float)(1/dist);
            }
        }
    }
    void shadow(double x,double z,double X,double Z,double ground){
        top(x,ground+.015,z,X,Z,blend(0x10202b,0x788c75,daylight));
    }
    void landscape(double nose) {
        final int[] colors={0x9cba73,0x83b589,0xbed184,0x9ac3a1,0xb5c980,0xc6cc82,0xa9c979,0x86ae76};
        final int[] trees={0x638d53,0x39775f,0x78a763,0x599066,0x9db360};
        int x0=(int)Math.floor(ex/24),z0=(int)Math.floor(ez/24);
        for(int i=x0-13;i<=x0+13;i++)for(int k=z0-13;k<=z0+13;k++) {
            double x=i*24, z=k*24;
            if(!visible(x+12,62,z+12,19,25))continue;
            int seed=random(i,k);
            boolean water=(k+9)%19==0 || (k>=128 && k<133);
            int base=water?0x55a9b8:colors[seed%8];
            top(x,65,z,x+24,z+24,water?base:0x79a370);
            if(water) {
                top(x+2,65.03,z+seed%19,x+9, z+seed%19+.24,0x83cdcf);
                continue;
            }
            top(x+.5,65.01,z+.5,x+23.5,z+23.5,base);
            if((seed&7)==1 || (seed&7)==2) {
                for(int m=1;m<6;m++)top(x+m*4,65.035,z+.6,x+m*4+.55,z+23.4,blend(base,0xb2994d,.3));
            }
            if(seed%5==0 && i%2!=0) {
                block(x+7,65,z+6,x+16,70,z+13,0xf0e5ce);
                block(x+6.6,70,z+5.6,x+16.4,70.8,z+13.4,0x4c6775);
                block(x+7.2,70.8,z+7.3,x+15.8,71.8,z+11.7,0x405666);
                block(x+8,67,z+5.9,x+11,68.7,z+6.1,0x405960);
            }
            for (int m=0;m<(seed%4);m++) {
                int b=random(i*7+m,k*5-m);
                double X=x+2+b%7,Z=z+2+(b/7)%19,H=4+(b/41)%7;
                int green=trees[(b/7)%5];
                top(X-2,65.04,Z-2,X+4,Z+3,0x669766);
                block(X-.48,65,Z-.48,X+.48,65+H-.5,Z+.48,0x765943);
                block(X-2.5,65+H-3,Z-2.5,X+2.5,65+H,Z+2.5,green);
                block(X-1.54,65+H,Z-1.54,X+1.54,66.7+H,Z+1.54,blend(green,0xb0d279,.14));
            }
        }
        // The shadow follows the same curved track as the train.
        for(double s=Math.max(0,nose-352);s<Math.min(route.length(),nose+320);s+=8) {
            var a=route.at(s);var b=route.at(Math.min(route.length(),s+8));
            int color=0x628e76;
            point(a.x()+1,65.06,a.z(),color);point(b.x()+1,65.06,b.z(),color);
            point(b.x()+7,65.06,b.z(),color);point(a.x()+7,65.06,a.z(),color);
        }
    }
    private void overlay(int shot,double seconds,double travel,double speed) {
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0,0,new Color(7,22,45,157),0,201,new Color(7,22,45,0)));
        g.fillRect(0,0,w,201);
        g.setPaint(new GradientPaint(0,h-232,new Color(7,22,45,0),0,h,new Color(7,22,45,220)));
        g.fillRect(0,h-232,w,232);
        g.setColor(new Color(0x67efe6));
        g.fillRect(80,56,6,47);
        g.setColor(Color.WHITE);
        g.setFont(new Font("DejaVu Sans",Font.BOLD,43));
        g.drawString("CRH380A",107,95);
        g.setFont(new Font("Noto Sans CJK SC",Font.PLAIN,31));
        g.drawString("和谐号   /   八辆编组",362,93);
        String status="离线渲染   ·   非游戏实录";
        g.drawString(status,w-80-g.getFontMetrics().stringWidth(status),93);
        g.setColor(new Color(0x67efe6));
        g.setFont(new Font("DejaVu Sans",Font.BOLD,29));
        g.drawString("0"+(shot+1)+"   /   03",80,h-124);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Noto Sans CJK SC",Font.BOLD,48));
        g.drawString(new String[]{"站台发车","弯道限速","驾驶室视角"}[shot],80,h-57);
        g.setFont(new Font("Noto Sans CJK SC",Font.PLAIN,31));
        g.drawString(String.format(Locale.ROOT,"演示线   ·   已行驶 %.2f km",travel/1000.),430,h-60);
        g.setFont(new Font("DejaVu Sans",Font.PLAIN,34));
        g.drawString("km/h",1740,h-62);
        g.setFont(new Font("DejaVu Sans",Font.BOLD,93));
        String k=String.valueOf(Math.round(speed));
        g.drawString(k,1715-g.getFontMetrics().stringWidth(k),h-59);
        g.setColor(new Color(0x67efe6));
        g.fillRect(0,h-5,(int)(w*seconds/19.),5);
        double edge=Math.min(seconds,19-seconds);
        double cut=Math.min(Math.abs(seconds-5.5),Math.abs(seconds-12.5));
        double fade=Math.max(1-ease(edge/.45),.78*(1-ease(cut/.19)));
        if(fade>0) {
            g.setColor(new Color(10,28,45,(int)(fade*255)));
            g.fillRect(0,0,w,h);
        }
        g.dispose();
    }

    private void draw(double t) {
        int shot=t<5.5?0:t<12.5?1:2;
        double ticks=20*(shot==0?t:shot==1?t+37:t+91.5);
        double distance=pilot.positionAt(ticks);
        double nose=distance+204;
        double kmh=(pilot.positionAt(ticks+.5)-pilot.positionAt(ticks-.5))*72;
        var p=route.at(nose);
        if(shot==0) {
            double s=ease(t/5.5);
            var look=route.at(nose-5.-s*3);
            camera(p.x()+4.25+s*10,90.50+s*4.3,p.z()+12+s*3,look.x(),89.0,look.z(),1510);
        } else if(shot==1) {
            double s=ease((t-5.5)/7);
            var look=route.at(nose-33+s*24);
            double yaw=Math.toRadians(p.yaw());
            double side=68-49*s, front=49-s*34;
            camera(p.x()+Math.cos(yaw)*side-Math.sin(yaw)*front,87+30-s*22,
                    p.z()+Math.sin(yaw)*side+Math.cos(yaw)*front,look.x(),88.7,look.z(),1610);
        } else {
            p=route.car(nose-12.75,17.5);
            double yaw=Math.toRadians(p.yaw()), dx=-Math.sin(yaw),dz=Math.cos(yaw);
            double pan=1.10*Math.sin((t-12.5)*.93);
            camera(p.x()+dx*4.4,89.55,p.z()+dz*4.4,p.x()+dx*14.4+dz*pan,89.12,p.z()+dz*14.4-dx*pan,1190);
        }
        landscape(nose);
        scene.draw(new RailRenderer.Frame(route,nose,false,"A",shot==2,false,0,kmh),ex,ey,ez,shot==2,this);
        overlay(shot,t,distance,kmh);
    }

    public static void main(String[] args) throws IOException {
        PreviewFilm film=new PreviewFilm();
        if (args.length>0) {
            for (String t : args) {
                film.draw(Double.parseDouble(t));
                ImageIO.write(film.image, "png", new File("build/frame-"+t+".png"));
            }
            return;
        }
        try (var out=new BufferedOutputStream(System.out,262144)) {
            for(int i=0;i<19*30;i++) {
                film.draw(i/30.);
                int offset=0;
                for(int rgb:film.pixel) {
                    film.raw[offset++]=(byte)(rgb>>16);
                    film.raw[offset++]=(byte)(rgb>>8);
                    film.raw[offset++]=(byte)rgb;
                }
                out.write(film.raw);
            }
        }
    }
}
