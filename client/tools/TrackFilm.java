package rail380.client;
import java.io.*;
import java.awt.*;
import rail380.app.Line;

/** Showcase of the same geometry and atlas as the playable client. */
public final class TrackFilm {
    final PreviewFilm f=new PreviewFilm();
    final RailRenderer.Frame frame=new RailRenderer.Frame(Line.demo("A",0,80,0,0,false,false).route(),204,false,"A");
    final String[] labels={"桐城东站  /  无砟轨道","弹条、螺栓与轨下垫板","走行面与轨腰","承轨台与板缝","CRH380A  /  站场"};
    void cam(double x,double y,double z,double X,double Y,double Z,double lens){
        f.camera(7+x,87+y,z-89.25,7+X,87+Y,Z-89.25,lens);
    }
    void render(int k,double t){
        double a=t*t*(3-2*t)-.5;
        switch(k){
            case 0 -> cam(-5.29+a*.35,1.27+a*.45,98-3*a,-4.03,-.12,91-3*a,1195);
            case 1 -> cam(-4.60+a*.28,.19+a*.19,96.815+a*.11,-4.27,-.143,96.333,1240);
            case 2 -> cam(-6.42,.22+a*.16,98.12-1.25*a,-5.57,-.095,96.82-1.25*a,1285);
            case 3 -> cam(-5.04,1.174,97.12-2*a,-4.68,-.19,95.75-2*a,1190);
            default -> cam(-6.76+a*1.23,2.08+a*1.7,106.55+a,-.36,1.49,97.4,1370);
        }
        f.landscape(204);
        f.scene.draw(frame,f.ex,f.ey,f.ez,false,f);
        var g=f.image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0,841,new Color(8,20,32,0),0,1080,new Color(8,20,32,210)));
        g.fillRect(0,841,1920,239);
        g.setColor(new Color(0x65f4d1));g.fillRect(65,958,7,56);
        g.setFont(new Font("Noto Sans CJK SC",Font.BOLD,42));g.setColor(Color.WHITE);
        g.drawString(labels[k],96,1001);
        g.setFont(new Font("Noto Sans CJK SC",Font.PLAIN,31));g.drawString("HARMONY 380    /    0.4    模型渲染",1373,1000);
        g.dispose();
    }
    public static void main(String[] args)throws Exception{
        var film=new TrackFilm();
        try(var stream=new BufferedOutputStream(System.out,1<<20)){
            for(int k=0;k<5;k++)for(int i=0;i<90;i++){
                film.render(k,i/89.);
                int n=0;
                for(int c:film.f.pixel){
                    film.f.raw[n++]=(byte)(c>>16);film.f.raw[n++]=(byte)(c>>8);film.f.raw[n++]=(byte)c;
                }
                stream.write(film.f.raw);
            }
        }
    }
}
