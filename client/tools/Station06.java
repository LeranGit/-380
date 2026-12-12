package rail380.client;

import java.awt.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import rail380.app.Line;
import rail380.client.RailRenderer.Frame;
import rail380.geometry.Route;
import rail380.sim.Pilot;

/**
 * Short film using the production Java client mesh, station, door clock and
 * train motion. Cameras, contact shading, terrain and captions are film-only.
 */
public final class Station06 {
    private static final int FPS=24;
    private static final String[] TITLES={
        "桐城东站","一层至二层","落客层两侧的玻璃廊","进站大厅","候车厅扶梯","候车大厅信息屏",
        "2 站台","1 站台","双语站牌","站台黄线","车厢地标","屏蔽门与车门","和谐号驶离桐城东","跨线天桥"
    };
    private static final String[] NOTES={
        "合安高铁   /   两台四线","从架空层沿侧向扶梯上行","从中轴两侧向外上行","过安检后向左右两侧上楼",
        "宽步梯与扶梯并行","检票口与站台导向","按 2023 年首发列车照片布置","开往安庆西的演示列车",
        "桐城东站  /  Tongchengdong","站台边缘的警示标识与盲道","与八节编组的车门对齐","两组门同步关闭","CRH380A   /   八节编组","连接上层候车廊和 2 站台"
    };
    private static final int[] FRAMES={64,54,53,61,64,55,68,73,47,48,48,55,85,56};
    private static final int[] ORDER={0,1,2,3,4,5,13,6,9,8,10,7,11,12};
    private static final int TOTAL=Arrays.stream(FRAMES).sum();
    private static final Font LARGE=new Font("Noto Sans CJK SC",Font.BOLD,49);
    private static final Font LABEL=new Font("Noto Sans CJK SC",Font.PLAIN,29);
    private static final Font DIGITS=new Font("DejaVu Sans",Font.BOLD,24);
    private static final Color MINT=new Color(0x88eedf);

    private final PreviewFilm film=new PreviewFilm();
    private final Line line=Line.demo("A",0,80,0,0,false,false);
    private final Route route=line.route();
    private final Pilot pilot=line.plan(route,false);
    private final int w=film.w, h=film.h;
    private void cam(double x,double y,double z,double X,double Y,double Z,double lens){
        film.camera(7+x,87+y,z-89.25,7+X,87+Y,Z-89.25,lens);
    }

    private void shot(int k,double t) {
        double u=.33*t+.67*t*t*(3-2*t), a=u-.5;
        double ticks=k==12?t*(FRAMES[k]-1)*20./FPS:0.;
        double travel=pilot.positionAt(ticks), nose=204.+travel;
        double speed=(pilot.positionAt(ticks+.5)-pilot.positionAt(ticks-.5))*72;
        // At the initial stop the inbound leg is complete. The consist is
        // still marked reverse until the departure tick flips its active cab.
        double dwell=switch(k){
            case 7 -> Math.min(65.,(FRAMES[11]+(1.-t)*(FRAMES[7]-1))*20./FPS);
            case 11 -> (1.-t)*(FRAMES[11]-1)*20./FPS;
            case 12 -> 0;
            default -> 65;
        };
        switch(k) {
            case 0 -> cam(183-11*u,14.-3*u,12*a,84,7.9,0,1450);
            case 1 -> cam(89.4,-2.69+u*2.84,28.54+u*6.84,89.4,2.40,39.9,1110);
            case 2 -> cam(114+a,4.3,35.6-6*a,89,2.9,35.2,1560);
            case 3 -> cam(78-3.2*u,6.74,0,48,6.11,0,537);
            case 4 -> cam(57.79-1.18*u,3.15+.12*u,-5.6-3.65*u,51.75,5.35,-23,1170);
            case 5 -> cam(61-2.3*u,3.64+.77*u,1.6*a,48.43,6.4,0,1290);
            case 6 -> cam(-19.36+.86*u,2.87+.23*u,-41.9-2.34*u,-19.97+1.56*u,3.73,-48,1560);
            case 7 -> cam(4.42+.45*a,2.94+.21*u,44.96-2.33*u,4.35,3.9,38.25,1410);
            case 8 -> cam(4.13,2.69,-38.25+.87*a,7.55,2.74,-38.25,1340);
            case 9 -> cam(-19.58+.46*u,2.81,-38.25+.5*a,-17.62,1.11,-38.25,1030);
            case 10 -> cam(4.91-.34*u,2.81,23.93+.31*a,3.58,1.11,23.93,1200);
            case 11 -> cam(5.77-.24*u,2.54,23.93+1.34*a,1.94,2.31,23.93,1130);
            case 12 -> cam(3.41+6.27*u,3.76+2.1*u,111.5+travel,0,1.87,97.44+travel,1540);
            case 13 -> cam(-52+u*6.2,17.6-4.4*u,40.2-9*u,0,7.4,1,1450);
            default -> throw new IllegalArgumentException();
        }
        film.landscape(nose);
        film.scene.draw(new Frame(route,dwell>0?0:nose,dwell>0,"A",false,false,dwell,speed),film.ex,film.ey,film.ez,false,film);
        contactShading();
        caption(k);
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

    private void caption(int k){
        Graphics2D g=film.image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0,805,new Color(6,18,33,0),0,h,new Color(5,18,31,235)));
        g.fillRect(0,805,w,h-805);
        g.setColor(MINT);
        g.fillRoundRect(76,926,7,94,6,6);
        g.setFont(LARGE);g.setColor(Color.WHITE);
        g.drawString(TITLES[k],109,964);
        g.setFont(LABEL);g.setColor(new Color(0xe3edf4));
        g.drawString(NOTES[k],110,1014);
        g.setFont(DIGITS);
        g.setColor(MINT);
        String title="HARMONY 380    /    0.6";
        g.drawString(title,w-80-g.getFontMetrics().stringWidth(title),962);
        g.setFont(LABEL.deriveFont(25f));
        g.setColor(Color.WHITE);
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
            var v=new Station06();
            for(int k=0;k<FRAMES.length;k++)for(String t:args){
                v.shot(k,Double.parseDouble(t));
                ImageIO.write(v.film.image,"png",new File("movie-"+k+"-"+t+".png"));
            }
            return;
        }
        int threads=Math.clamp(Runtime.getRuntime().availableProcessors()/2,1,4);
        ThreadLocal<Station06> cameras=ThreadLocal.withInitial(Station06::new);
        var queue=new ArrayDeque<Future<byte[]>>();
        try(var pool=Executors.newFixedThreadPool(threads);var out=new BufferedOutputStream(System.out,262144)){
            for(int j=0;j<ORDER.length;j++){
                int k=ORDER[j];
                System.err.printf("Shot %02d of %02d  %s%n",j+1,ORDER.length,TITLES[k]);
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
