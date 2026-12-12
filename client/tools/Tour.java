package rail380.client;
import java.io.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import rail380.app.*;
import rail380.geometry.Route;
/** Fixed camera paths for the exact geometry used in the Java release. */
public final class Tour {
    final PreviewFilm f=new PreviewFilm();
    final Route route=Line.demo("A",0,80,0,0,false,false).route();
    final String[] headings={"银灰鼻罩与前照灯","桐城东站 · 站前全景","广场与落客层","主入口","进站大厅","楼梯与二层候车区","自动售票与人工窗口","检票口","跨线天桥","二站台","一站台","地下出站通道","站房背面","头灯与风挡","驾驶视角","站场总览"};
    void cam(double x,double y,double z,double X,double Y,double Z,double lens){
        f.camera(7+x,87+y,z-89.25,7+X,87+Y,Z-89.25,lens);
    }
    void shot(int k,double t,String kind,boolean titles){
        double u=t*t*(3-2*t)-.5;
        switch(k){
            case 0->cam(-5.75-u*2,4.05+u*1.31,107.74,-.15,1.91,97.97,1610);
            case 1->cam(240,66,-18+u*52,55,5.55,0,1640);
            case 2->cam(173.4-u*5,-1.47,0,74,8.2,0,1210);
            case 3->cam(134-u*7,7.2,0,70,13.39,0,1100);
            case 4->cam(64.55-u,3.3,14,45,6.45,1,1010);
            case 5->cam(50.7,10.38,-23.2+u*2,44.2,9,13,994);
            case 6->cam(51.88-u*1.2,3.15,67.7,44.2,3.47,65.29,1000);
            case 7->cam(37-4*u,10.55,0,20,11.30,0,1580);
            case 8->cam(-39,10,25+8*u,5.1,9.02,0,1420);
            case 9->cam(-18.24,2.781,-30+u*1.5,-19.514,3.52,-18,1140);
            case 10->cam(4.78,2.86,-43+u*4,3.435,3.05,-30,1140);
            case 11->cam(77+u*15,-2.704,-20,100,-2.31,-20,1090);
            case 12->cam(-77,28,44+u*20,9,9,0,1080);
            case 13->cam(-1.64+u*3,4.1,106.89,0,2.056,99.22,1380);
            case 14->cam(0,2.55,93.65,0,2.38,94.65,1035);
            default->cam(-57,96,122+u*37,51,1,4,1157);
        }
        f.landscape(204);
        f.scene.draw(new RailRenderer.Frame(route,204,false,kind,false,false,0,0),f.ex,f.ey,f.ez,false,f);
        if(titles){
            var g=f.image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0,833,new Color(5,23,40,0),0,1080,new Color(6,22,36,220)));
            g.fillRect(0,833,1920,247);
            g.setColor(new Color(0x54e8d6));g.fillRect(63,963,7,53);
            g.setFont(new Font("Noto Sans CJK SC",Font.BOLD,42));g.setColor(Color.WHITE);
            g.drawString(headings[k],91,1005);
            g.setFont(new Font("Noto Sans CJK SC",Font.PLAIN,30));
            g.drawString("HARMONY 380     /     模组离线渲染",1358,1005);
            g.dispose();
        }
    }
    public static void main(String[] args)throws Exception{
        var v=new Tour();
        if(args.length>0){
            for(int i=0;i<19;i++){
                v.shot(i<16?i:0,.5,i<16?"A":"BCD".substring(i-16,i-15),false);
                var out=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
                var g=out.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(v.f.image,0,0,1280,720,null);g.dispose();
                ImageIO.write(out,"png",new File("build/tour"+i+".png"));
            }
        }else try(var out=new BufferedOutputStream(System.out,262144)){
            for(int k:new int[]{0,13,1,2,3,4,6,5,7,8,9,10,11,12,15}){
                int n=k<3?83:60;
                for(int i=0;i<n;i++){
                    v.shot(k,i/(n-1.),"A",true);
                    int l=0;
                    for(int c:v.f.pixel){v.f.raw[l++]=(byte)(c>>16);v.f.raw[l++]=(byte)(c>>8);v.f.raw[l++]=(byte)c;}
                    out.write(v.f.raw);
                }
            }
        }
    }
}
