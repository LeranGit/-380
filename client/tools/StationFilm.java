package rail380.client;
import java.io.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import rail380.app.*;
import rail380.geometry.Route;

public class StationFilm {
    final PreviewFilm film=new PreviewFilm();
    final Route route=Line.demo("A",0,80,0,0,false,false).route();
    final double base=87;
    final String[] titles={"八辆编组","一站台","车门联动","二等座","头车客室","驾驶台","屏蔽门关闭","车厢定位"};
    private void view(double x,double y,double z,double X,double Y,double Z,double scale){
        film.camera(7+x,base+y,z-191.25,7+X,base+Y,Z-191.25,scale);
    }
    void shot(int k,double t,double d,boolean caption){
        double u=t*t*(3-2*t);
        switch(k){
            case 0->view(-6.0-2*u,4.5+1.4*u,210+u*1.6,-.1,2.11,196-u*2,1510);
            case 1->view(4.33,2.64,158.0+u*2,4.19,3.385,174,1320);
            case 2->view(5.86,2.63,177.53-1.5*u,1.84,2.35,177.13,1390);
            case 3->view(-.196,2.354,118.1-u*3,-.10,2.158,106,1030);
            case 4->view(.04,2.30,192.95-u*3,.04,2.14,178,1025);
            case 5->view(.0,2.55,195.65,0,2.288+u*.14,196.65,1140);
            case 6->view(4.33,2.65,183.4,2.01,2.34,178.1,1260);
            case 7->view(4.22,2.68,11.7+2*u,4.2,3.38,0,1310);
        }
        film.landscape(204);
        film.scene.draw(new RailRenderer.Frame(route,0,true,"A",false,false,d,0),
           film.ex,film.ey,film.ez,false,film);
        if(caption){
            var g=film.image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0,875,new Color(5,17,27,0),0,1080,new Color(5,17,27,207)));
            g.fillRect(0,875,1920,205);
            g.setColor(new Color(0x54e8d6));g.fillRect(68,968,7,49);
            g.setFont(new Font("Noto Sans CJK SC",Font.BOLD,43));g.setColor(Color.WHITE);
            g.drawString(titles[k],95,1009);
            g.setFont(new Font("Noto Sans CJK SC",Font.PLAIN,30));
            g.drawString("CRH380A    /    原模型离线渲染",1426,1009);
            g.dispose();
        }
    }
    public static void main(String[] args)throws Exception{
        var f=new StationFilm();
        if(args.length>0){
            for(int k=0;k<8;k++){
                f.shot(k,.5,k==6?0:220,false);
                var out=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
                var g=out.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(f.film.image,0,0,1280,720,null);g.dispose();
                ImageIO.write(out,"png",new File("build/view"+k+".png"));
            }
            return;
        }
        try(var out=new BufferedOutputStream(System.out,262144)){
            for(int k:new int[]{0,1,2,3,4,5,6}){
                int n=k==2||k==6?108:86;
                for(int j=0;j<n;j++){
                    double t=j/(n-1.);
                    f.shot(k,t,k==2?300-70*t:k==6?71-71*t:180,true);
                    int l=0;
                    for(int c:f.film.pixel){
                        f.film.raw[l++]=(byte)(c>>16);
                        f.film.raw[l++]=(byte)(c>>8);
                        f.film.raw[l++]=(byte)c;
                    }
                    out.write(f.film.raw);
                }
            }
        }
    }
}
