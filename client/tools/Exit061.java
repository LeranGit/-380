package rail380.client;

import java.awt.*;
import java.awt.geom.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import rail380.app.Line;
import rail380.client.RailRenderer.Frame;
import rail380.geometry.Route;

/**
 * Tongcheng East walk-through from the platform to the lower, left-hand exit.
 * Every frame uses the production station geometry from the mod JAR.
 * Labels and plan are drawn in screen space, using the current camera pose.
 */
public final class Exit061 {
    private static final int FPS=24;
    private static final String[] TITLES={
        "桐城东站","1 号站台","下楼至一层","在指示牌处右转","左转前往闸机","出站闸机","平层出站","回望桐城东站"
    };
    private static final String[] NOTES={
        "从广场面向站房，出站口在左侧一层","沿绿色出站指引前行","从站台下楼，进入一层出站地道",
        "沿一层地道直行到下一个路口","转弯后沿黄色地面标线直行","通过闸机，直行到站前广场",
        "一层出站口与站前广场地面同高","左侧一层出站，中央二层进站"
    };
    private static final int[] FRAMES={77,40,68,59,59,58,63,96};
    private static final int TOTAL=Arrays.stream(FRAMES).sum();
    private static final Font LARGE=new Font("Noto Sans CJK SC",Font.BOLD,49);
    private static final Font LABEL=new Font("Noto Sans CJK SC",Font.PLAIN,29);
    private static final Font DIGITS=new Font("DejaVu Sans",Font.BOLD,24);
    private static final Color MINT=new Color(0x88eedf);
    private static final Color EXIT=new Color(0x007769);
    private static final Color HALL=new Color(0x905029);
    private static final Color INK=new Color(8,23,37,216);
    private static final double L=-4.39,F=1.11;
    private final PreviewFilm film=new PreviewFilm();
    private final Route route=Line.demo("A",0,80,0,0,false,false).route();
    private final int w=film.w,h=film.h;

    private void cam(double x,double y,double z,double X,double Y,double Z,double lens){
        film.camera(7+x,87+y,z-89.25,7+X,87+Y,Z-89.25,lens);
    }
    private static double smooth(double x){
        x=Math.clamp(x,0.,1.);
        return x*x*(3-2*x);
    }
    // A matched pair of continuous quarter-turns. Leave straight sections
    // on either side to make each change of heading easy to read.
    private void corner(double t,boolean first){
        double theta=Math.PI*.5*smooth(1.48*t-.24);
        double forward=1.-t;
        double da=8*forward*forward, db=8*t*t;
        double x=50+(first?-da:db), z=(first?-20+db:20-da);
        double angle=first?theta:Math.PI*.5-theta;
        cam(x,L+1.69,z, x+5*Math.cos(angle),L+1.64,z+5*Math.sin(angle),1130);
    }
    private void shot(int k,double t){
        double u=.42*t+.58*smooth(t);
        switch(k){
            case 0 -> cam(171-18*u,6.2-3*u,6,90,5.2-.76*u,3,1420);
            case 1 -> cam(12.5,F+1.68,2.3-3.65*u,12.5,2.75,-6.6,1085);
            case 2 -> {
                double z=-5.17-13.90*t, y=F+1.67+.5*Math.max(-11.,z+5.);
                double a=1.54*smooth((t-.7)/.30);
                cam(12.5,y,z,12.5+5*Math.sin(a),y-2.38+2.32*smooth((t-.60)/.32),z-5*Math.cos(a),1060);
            }
            case 3 -> corner(u,true);
            case 4 -> corner(u,false);
            case 5 -> cam(69+9*u,L+1.68,20,90,L+.05,20,1260);
            case 6 -> cam(96.6+18.3*u,L+1.68,20,132,L+1.99,20,1290);
            case 7 -> cam(124+10*u,-2.61+3.05*u,10.-9.*u,107,-1.19+2.73*u,20.-13.*u,1630-160*u);
            default -> throw new IllegalArgumentException();
        }
        film.landscape(204.);
        film.scene.draw(new Frame(route,0,true,"A",false,false,65,0),film.ex,film.ey,film.ez,false,film);
        contactShading();
        caption(k,t);
    }

    // Opposite depth samples reject planar slopes. A small, bounded valley
    // term softens contacts between nearby objects without extra world meshes.
    private void contactShading(){
        float[] d=film.depth;
        int[] pix=film.pixel;
        int[] samples={5,5*w,11+11*w,11-11*w,27,27*w};
        for(int y=27;y<h-27;y+=2)for(int x=27;x<w-27;x+=2){
            int i=y*w+x;
            float center=d[i];
            if(center<=0)continue;
            float sum=0;
            for(int delta:samples){
                float p=(d[i+delta]-center)/center, q=(d[i-delta]-center)/center;
                float limit=.005f+.42f*center;
                if(p>.55f || q>.55f || p<-.55f || q<-.55f)continue;
                sum+=Math.max(0f,Math.min(1f,(p+q-.002f)/(.40f*limit)))*(1f-Math.min(1f,(Math.abs(p)+Math.abs(q))*.91f));
            }
            int m=256-(int)(sum*15);
            if(m==256)continue;
            for(int r=0;r<2;r++)for(int c=0;c<2;c++){
                int j=i+r*w+c, rgb=pix[j];
                pix[j]=(((rgb&0xff00ff)*m>>>8)&0xff00ff)|(((rgb&0xff00)*m>>>8)&0xff00);
            }
        }
    }

    private Point2D.Double screen(double x,double y,double z){
        double dx=7+x-film.ex,dy=87+y-film.ey,dz=z-89.25-film.ez;
        double v=film.right*dz-film.side*dx;
        double scale=film.focal/(film.ahead*v-film.up*dy);
        return new Point2D.Double(w*.5-scale*(film.right*dx+film.side*dz),
            h*.5-scale*(film.up*v+film.ahead*dy));
    }
    private void tag(Graphics2D g, String name, Color color, Point2D.Double anchor, int offset, int lift) {
        double px=anchor.x,py=anchor.y;
        g.setFont(LABEL.deriveFont(Font.BOLD,32f));
        int dw=g.getFontMetrics().stringWidth(name),bw=dw+44;
        double mx=Math.clamp(px+offset,bw*.5+53,w-bw*.5-53);
        double my=Math.max(60,py-lift);
        Path2D p=new Path2D.Double();
        p.moveTo(px,py);p.lineTo(px,py-39);p.lineTo(mx,my+18);
        g.setStroke(new BasicStroke(7f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(new Color(10,24,32,160));g.draw(p);
        g.setStroke(new BasicStroke(3.7f));g.setColor(Color.WHITE);g.draw(p);
        g.fill(new Ellipse2D.Double(px-10,py-10,20,20));
        g.setColor(color);g.fill(new Ellipse2D.Double(px-6.7,py-6.7,13.4,13.4));
        var box=new RoundRectangle2D.Double(mx-bw*.5,my-30,bw,60,13,13);
        g.fill(box);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2.1f));g.draw(box);
        g.drawString(name,(float)(mx-dw*.5),(float)(my+12));
    }
    private void map(Graphics2D g,int k){
        final int ox=w-365,oy=48;
        g.translate(ox,oy);
        g.setColor(INK);g.fillRoundRect(0,0,306,271,25,25);
        g.setFont(LABEL.deriveFont(Font.BOLD,24f));g.setColor(Color.WHITE);
        g.drawString("出站路线示意",22,38);
        g.setFont(DIGITS.deriveFont(21f));g.setColor(MINT);
        g.drawString(k<2?"2F":k==2?"↓":"1F",248,38);
        g.setStroke(new BasicStroke(2));g.setColor(new Color(255,255,255,45));
        g.drawLine(22,55,282,55);
        double x=film.ex-7,z=film.ez+89.25;
        double r=153-4.33*z,b=90+(x-12.5)*1.53;
        g.setColor(new Color(255,255,255,55));
        g.fillRoundRect(25,80,243,20,4,4);
        g.fillRoundRect(25,220,255,18,4,4);
        Path2D p=new Path2D.Double();
        p.moveTo(145,90);p.lineTo(239.6,90);p.lineTo(239.6,147.375);
        p.lineTo(66.4,147.375);p.lineTo(66.4,237);
        g.setColor(MINT);
        g.setStroke(new BasicStroke(5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(p);
        g.setFont(LABEL.deriveFont(22f));g.setColor(Color.WHITE);
        g.drawString("站台",35,98);g.drawString("广场",226,236);
        g.setColor(MINT);g.drawString("出站口",33,260);
        g.fillRoundRect(51,221,31,13,5,5);
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(r-10.5,b-10.5,21,21));
        g.setColor(new Color(0xe07633));g.fill(new Ellipse2D.Double(r-7.4,b-7.4,14.8,14.8));
        g.translate(-ox,-oy);
    }
    private void caption(int k,double t){
        Graphics2D g=film.image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        if(k==0 || k==7){
            double alpha=k==0?1.:smooth((t-.06)*6);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)alpha));
            tag(g,"一层出站口",EXIT,screen(107.46,-.19,20),k==0?-125:-80,169);
            if(k==0||t>.58){
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)(k==0?alpha:smooth((t-.58)*6))));
                tag(g,"二层进站口",HALL,screen(91.345,5.72,0),112,152);
            }
            g.setComposite(AlphaComposite.SrcOver);
        }else map(g,k);
        g.setPaint(new GradientPaint(0,805,new Color(6,18,33,0),0,h,new Color(5,18,31,236)));
        g.fillRect(0,805,w,h-805);
        g.setColor(MINT);g.fillRoundRect(76,926,7,94,6,6);
        g.setFont(LARGE);g.setColor(Color.WHITE);g.drawString(TITLES[k],109,964);
        g.setFont(LABEL);g.setColor(new Color(0xe3edf4));g.drawString(NOTES[k],110,1014);
        g.setFont(DIGITS);g.setColor(MINT);
        String title="HARMONY 380    /    0.6.1";
        g.drawString(title,w-80-g.getFontMetrics().stringWidth(title),962);
        g.setFont(LABEL.deriveFont(25f));g.setColor(Color.WHITE);
        String info="模组离线渲染";
        g.drawString(info,w-80-g.getFontMetrics().stringWidth(info),1014);
        g.dispose();
    }
    private byte[] render(int k,double t){
        shot(k,t);
        int n=0;
        for(int c:film.pixel){
            film.raw[n++]=(byte)(c>>16);film.raw[n++]=(byte)(c>>8);film.raw[n++]=(byte)c;
        }
        return film.raw.clone();
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0){
            var v=new Exit061();
            for(int k=0;k<FRAMES.length;k++)for(String t:args){
                v.shot(k,Double.parseDouble(t));
                ImageIO.write(v.film.image,"png",new File("movie-"+k+"-"+t+".png"));
            }
            return;
        }
        int threads=Math.clamp(Runtime.getRuntime().availableProcessors()/2,1,4);
        ThreadLocal<Exit061> cameras=ThreadLocal.withInitial(Exit061::new);
        var queue=new ArrayDeque<Future<byte[]>>();
        try(var pool=Executors.newFixedThreadPool(threads);var out=new BufferedOutputStream(System.out,262144)){
            for(int j=0;j<FRAMES.length;j++){
                int k=j;
                System.err.printf("Shot %02d of %02d  %s%n",j+1,FRAMES.length,TITLES[k]);
                for(int i=0;i<FRAMES[k];i++){
                    final int shot=k;
                    final double t=i/(FRAMES[k]-1.);
                    queue.add(pool.submit(()->cameras.get().render(shot,t)));
                    if(queue.size()>=2*threads)out.write(queue.remove().get());
                }
            }
            while(!queue.isEmpty())out.write(queue.remove().get());
        }
        System.err.printf("%d frames · %.2f s%n",TOTAL,TOTAL/(double)FPS);
    }
}
