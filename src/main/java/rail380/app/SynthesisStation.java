package rail380.app;

import java.util.ArrayList;
import java.util.List;
import rail380.app.LocalStation.*;

/** These eight stations replace the operating hall, forecourt, and the
 * pedestrian connection together. They share rail/ticket thresholds, not
 * an architectural shell or a long elevated pedestrian axis. */
final class SynthesisStation {
    private static final double G=1.11;
    private record Identity(String name,String text,double front,double edge,double half,int roof,int timber,int masonry,int accent){}
    private static Identity id(int st){
        return switch(st+1){
            case 2->new Identity("晓岭悬书院","沿山门两侧的错台入站；经过书架，上石阶到观星台，看一大一小两座浑天仪。",40.4,82,22.7,0x465B58,0x817052,0xCDB899,0xA38159);
            case 3->new Identity("桃坞团庭站","穿过半月红墙围起的桃花院入站；院后楼梯直通二层，可从回廊望见树冠。",36.8,76.4,25.9,0x514F61,0xAA5847,0xE0C9B3,0xB88A71);
            case 4->new Identity("白马门城站","从城门穿过内院到候车厅，沿侧面石阶登上城楼看双线。",43.1,91.5,29.3,0x433D49,0x99453B,0xCDB2A4,0xAD7A65);
            case 5->new Identity("石桥白巷站","错檐吊脚屋沿两条低水巷展开；旅客在上层穿巷入站，也可沿实阶下至水岸栈道。",34.55,69.9,24.1,0x344448,0x715552,0xE6DED0,0x8D8583);
            case 8->new Identity("疏林长荫站","三道玻璃拱下种满兰花；穿过树荫入站，花圃旁的楼梯通往采花阁。",37.2,74.5,23.3,0x404F45,0x825741,0xD2C09D,0xA28C56);
            case 9->new Identity("文华八面站","八面穹顶覆盖真实售检票厅；窄门庭进入宽广天幕，外侧四角形成不同高低的院房。",42.4,86.6,28.0,0x40384C,0x8B494E,0xD9C6B7,0xB6946E);
            case 10->new Identity("孔城跨街站","从戏院穿堂入站；台阶通向月景台，另一道楼梯上二层包厢，头顶是朱色折扇。",39.5,83.4,26.3,0x474650,0x9E5D49,0xD8BE9E,0xAD8066);
            case 11->new Identity("青石阔棚站","两座水轮夹着入口，谷穗灯照亮一排摊位；从市场侧面登上粮阁可回望棚下。",33.5,70.2,27.75,0x4E5949,0x875F43,0xCAB993,0x9C8658);
            default->null;
        };
    }
    static boolean has(int i){return id(i)!=null;}
    static double front(int i){return id(i).front();}
    static double half(int i){return id(i).half();}
    static Design design(int i){var d=id(i);return new Design(d.name(),d.text(),d.edge());}
    static void core(Builder b){new SynthesisStation(b).core();}
    static void forecourt(Builder b){new SynthesisStation(b).outside();}
    static List<Point> approach(Builder b){return new SynthesisStation(b).approach();}
    private final Builder b;
    private final Identity d;
    private final double f,e,w;
    private SynthesisStation(Builder b){
        this.b=b; d=id(b.index);f=b.front;e=b.edge;w=b.half;
    }
    private Point g(double x,double z){return new Point(x,G,z);}
    private void put(double x,double y,double z,double X,double Y,double Z,int c,Part part){
        if(X>x+.002&&Y>y+.002&&Z>z+.002)b.box(x,y,z,X,Y,Z,c,true,part);
    }
    private void wall(double x,double z,double X,double Z,double y,double Y,int mat){
        put(x,y,z,X,Y,Z,mat,Part.WALL);
    }
    private void plinth(double x,double z,double X,double Z,double y,int mat){
        put(x,y-.40,z,X,y,Z,mat,Part.WALKABLE);
        b.clear(x-.12,z-.12,X+.13,Z+.13,y-.43,y+2.29);
    }
    private void floor(double x,double z,double X,double Z){plinth(x,z,X,Z,G,d.masonry);}
    private void trim(double x,double z,double X,double Z,double y,int mat){
        put(x,y-.055,z,X,y+.13,Z,mat,Part.EAVE);
    }
    private void stone(double x,double z,double X,double Z,double bottom,double top){
        // Distinct inset mortar bands give the heavy bearing mass a physical
        // sectional thickness, rather than adding posts to white platform edges.
        for(int i=0;i<6;i++){
            double ty=bottom+(top-bottom)*i/6.0;
            double t0=bottom+(top-bottom)*(i+1)/6.0;
            double k=i%2==0?.08:0;
            wall(x-k,z-k,X+k,Z+k,ty,t0,(i%3==0?d.accent:d.masonry));
        }
    }
    private void glass(double x,double z,double X,double Z,double y,double Y){
        put(x,y,z,X,Y,Z,d.accent,Part.GLASS);
        trim(x-.065,z-.065,X+.065,Z+.066,y,d.timber);
        trim(x-.067,z-.067,X+.067,Z+.067,Y,d.timber);
    }
    private void lit(double x,double z,double h,double r){
        put(x-r,h,z-r,x+r,h+.46,z+r,0xFFCF8C,Part.LIGHT);
        trim(x-r-.09,z-r-.10,x+r+.095,z+r+.10,h+.47,d.timber);
    }
    private void seat(double x,double z,double n){
        put(x-n,G,z-.49,x+n,G+.39,z+.49,d.accent,Part.FURNITURE);
        put(x-n-.07,G+.37,z-.55,x+n+.08,G+.55,z+.55,d.timber,Part.FURNITURE);
    }
    private void plant(double x,double z,double v){
        put(x-.11*v,G-.02,z-.12*v,x+.115*v,G+2.18*v,z+.12*v,d.timber,Part.LANDSCAPE);
        for(int k=0;k<4;k++){
            double r=(1.63-k*.27)*v,h=(1.49+.34*k)*v;
            put(x-r,G+h,z-r*.71,x+r,G+h+.62*v,z+r*.70+v*.17,k%2==0?0x567059:0x758B68,Part.LANDSCAPE);
        }
    }
    private void water(double x,double z,double X,double Z){
        put(x,G,z,X,G+.26,Z,d.accent,Part.LANDSCAPE);
        b.box(x+.19,G+.261,z+.2,X-.19,G+.29,Z-.2,0x477D84,false,Part.LANDSCAPE);
        for(double v:new double[]{z+.11,Z-.11})trim(x,v-.04,X,v+.04,G+.285,d.timber);
    }
    private void cap(double x,double z,double X,double Z,double e,double r,double hip,boolean lengthX,double flare){
        // A shallow underside cornice follows each true roof axis. Each
        // visible tile segment is the corresponding actual collision shape.
        double a=lengthX?x:z,c=lengthX?X:Z,l=lengthX?z:x,h=lengthX?Z:X;
        double w0=(h-l)*.5;
        double back=Math.min(hip,(c-a)*.29);
        for(int j=0;j<12;j++){
            double u=j/12.0,v=(j+1)/12.0,low=e+r*(.17*u+.83*u*u),high=e+r*(.17*v+.83*v*v)+.113;
            double x0=a+back*u,x1=c-back*u;
            tile(lengthX,x0,l+w0*u,x1,l+w0*v+.022,low,high,j<2?d.timber:d.roof);
            tile(lengthX,x0,h-w0*v-.022,x1,h-w0*u,low,high,j<2?d.timber:d.roof);
            if(back>.1){
                tile(lengthX,x0,l+w0*v-.022,a+back*v+.02,h-w0*v+.022,low,high,d.roof);
                tile(lengthX,c-back*v-.02,l+w0*v-.022,x1,h-w0*v+.022,low,high,d.roof);
            }
        }
        for(double side:new double[]{l,h}){
            tile(lengthX,a-.18,side-.156,c+.18,side+.16,e-.18,e+.094,d.accent);
            for(int k=0;k<5;k++){
                double t=k/5.0,v=(k+1)/5.0;
                tile(lengthX,a-1.49*v,side-.24,a-1.49*t+.02,side+.26,e+flare*t*t,e+flare*v*v+.18,d.roof);
                tile(lengthX,c+1.49*t-.02,side-.24,c+1.49*v,side+.26,e+flare*t*t,e+flare*v*v+.18,d.roof);
            }
        }
        tile(lengthX,a+back-.23,(l+h)*.5-.14,c-back+.24,(l+h)*.5+.14,e+r-.07,e+r+.26,d.accent);
        b.clear(x-(lengthX?1.60:.32),z-(lengthX?.34:1.60),X+(lengthX?1.60:.32),Z+(lengthX?.34:1.60),e-.21,e+Math.max(r+.28,flare+.22));
    }
    private void tile(boolean axis,double a,double l,double c,double h,double bot,double top,int mat){
        if(axis)put(a,bot,l,c,top,h,mat,Part.ROOF);else put(l,bot,a,h,top,c,mat,Part.ROOF);
    }
    private void base(){
        floor(8.89,-w,f+.81,w);
        // Exit connector north of the service windows; groups may narrow
        // here but never occlude the existing clean exit portal.
        floor(f-.12,-14.88,55.67,14.88);
        for(double z:new double[]{-w+.12,w-.12}){
            wall(9.03,z-.21,f+.26,z+.21,G,2.21,d.masonry);
            glass(9.05,z-.12,f+.26,z+.13,2.21,b.roofY-.22);
            for(double t=10.14;t<f;t+=8.61)
                wall(t-.16,z-.27,t+.17,z+.27,1.11,b.roofY,d.timber);
        }
        for(double[] range:new double[][]{{-w,-14.15},{-10.45,10.45},{14.15,w}}){
            wall(8.97,range[0],9.20,range[1],G,1.77,d.masonry);
            glass(8.99,range[0],9.18,range[1],1.79,4.25);
        }
        // 8.50 m crossover still has a 2.3 m unobstructed opening here.
        wall(8.97,-w,9.19,-3.06,4.30,b.roofY,d.masonry);
        wall(8.97,3.06,9.19,w,4.30,b.roofY,d.masonry);
        wall(8.97,-3.06,9.19,3.06,4.3,7.99,d.masonry);
        for(double[] row:new double[][]{{-w,-12.84},{-9.36,-4.17},{4.17,w}}){
            wall(f-.23,row[0],f+.28,row[1],G,2.19,d.masonry);
            glass(f-.13,row[0],f+.17,row[1],2.19,5.26);
            wall(f-.23,row[0],f+.28,row[1],5.26,b.roofY,d.masonry);
        }
        // Same validated fare/checkscreen footprints, located in the new hall.
        b.counter(f-4.2,-9.7,-6.25);b.counter(f-4.2,6.1,9.6);
        for(double q:new double[]{-2.3,2.3}){
            put(f-8.6,G,q-.36,f-6.6,2.18,q+.36,0x193345,Part.CHECKPOINT);
            trim(f-8.63,q-.38,f-6.59,q+.38,2.18,d.accent);
            put(f-6.89,2.25,q-.17,f-6.61,3.91,q+.17,0x234F56,Part.CHECKPOINT);
        }
        for(double q:new double[]{11.1,13.7})put(10.5,G,q-.13,11.54,2.18,q+.13,d.timber,Part.CHECKPOINT);
        for(double q:new double[]{16.1,19.4}){b.bench(25.5,q,1);b.bench(28.5,q,-1);}
        b.bench(26,-16.2,1);
        wall(16.65,w-6,16.88,w,G,4.18,d.masonry);
        wall(23.65,w-6,23.88,w,G,4.18,d.masonry);
        wall(16.65,w-6,18.76,w-5.8,G,4.18,d.masonry);
        wall(21.32,w-6,23.88,w-5.8,G,4.18,d.masonry);
        wall(19.01,w-1.71,19.26,w,G,4.23,d.masonry);
        put(16.65,4.23,w-6,23.87,4.41,w,d.roof,Part.ROOF);
        b.clear(8.84,-w-.24,f+.25,w+.24,.70,b.roofY+.15);
    }
    private void core(){
        base();
        double H=b.roofY;
        if(SixHouses.has(b.index)){SixHouses.hall(b);return;}
        switch(b.index+1){
            case 2 -> {
                cap(8.22,-w-.53,27.5,w+.55,H,3.61,4.0,false,.62);
                cap(22.4,-8.29,f+.78,w+.59,H+2.11,4.31,3.1,true,1.05);
                cap(32.82,-w-.4,f+6.9,-6.07,H+.44,2.75,2.4,true,.55);
                wall(25.6,9.38,39.6,10.03,H-.16,H+1.86,d.accent);
            }
            case 3 -> {
                cap(8.23,-w-.63,f+.69,-5.64,H+.27,4.69,3.6,true,1.11);
                cap(8.25,5.12,f+.66,w+.55,H+.61,4.38,3.55,true,.93);
                for(double z:new double[]{-4.61,4.61})glass(10.51,z-.10,f-1.2,z+.1,H+.15,H+2.31);
                cap(10.14,-5.40,f-.63,5.48,H+2.23,2.04,2.11,true,.64);
            }
            case 4 -> {
                stone(f-.21,-w-.38,f+.54,-6.45,5.06,H+3.76);
                stone(f-.21,6.81,f+.54,w+.42,5.06,H+3.76);
                cap(8.40,-w-.64,f+.76,w+.61,H+.6,5.21,4.86,false,.79);
                cap(20.55,-11.63,f+1.67,11.49,H+4.75,3.99,4.25,true,1.2);
            }
            case 5 -> {
                cap(8.27,-w-.52,f+.61,-7.2,H,2.58,0,true,.29);
                cap(10.8,-7.68,f+.64,7.01,H+2.59,3.67,0,true,.39);
                cap(8.29,6.45,f+.64,w+.49,H+.78,3.11,0,true,.28);
                for(double q:new double[]{-w-.23,-7.12,7.05,w+.23})
                    stone(f-.45,q-.39,f+.43,q+.38,H-.78,H+3.70);
            }
            case 8 -> {
                cap(8.28,-w-.46,f+.59,-5.58,H,3.98,1.85,true,.74);
                cap(10.5,-6.81,f+.64,6.12,H+1.21,4.28,2.76,true,.83);
                cap(9.84,5.21,f+.75,w+.63,H+.44,4.05,2.21,true,.87);
            }
            case 9 -> {
                octRoof(25.2,0,19.0,25.50,H,7.44);
                cap(8.24,-w-.51,19.3,w+.48,H-.09,2.39,2.3,false,.48);
                cap(34.9,-w-.52,f+.74,w+.59,H-.07,3.08,3.15,false,.66);
                octRoof(25.2,0,7.25,9.3,H+6.49,2.91);
            }
            case 10 -> {
                cap(8.31,-w-.59,25.18,3.86,H,4.27,4.02,false,.94);
                cap(21.05,-w-.54,f+3.1,4.45,H+1.06,4.64,3.20,true,.84);
                cap(8.33,2.66,f+.65,w+.60,H+.40,4.02,3.34,true,.69);
            }
            case 11 -> {
                cap(8.28,-w-.81,f+1.05,w+.82,H-.09,5.27,2.54,false,.72);
                glass(11.69,-4.91,f-.77,-4.68,H+1.82,H+3.67);
                glass(11.69,4.79,f-.77,5.02,H+1.82,H+3.67);
                cap(10.2,-5.62,f+.45,5.69,H+3.52,2.21,1.31,true,.58);
            }
            default->throw new AssertionError();
        }
        for(double p:new double[]{18.12,26.14,f-2.95})if(p>17.2)
            for(double q:new double[]{-w*.68,w*.67})lit(p,q,6.15+.15*(b.index%4),.52);
    }
    private void octRoof(double x,double z,double rx,double rz,double y,double rise){
        for(int i=0;i<9;i++){
            double t=i/9.,v=(i+1)/9.,fx=rx*(1-t*.78),fz=rz*(1-t*.78);
            double y0=y+rise*(.24*t+.76*t*t),y1=y+rise*(.24*v+.76*v*v)+.13;
            double dx=fx*.32,dz=fz*.32, ix=rx*.080,iz=rz*.080;
            put(x-fx,y0,z-fz+dz,x-fx+ix,y1,z+fz-dz,d.roof,Part.ROOF);
            put(x+fx-ix,y0,z-fz+dz,x+fx,y1,z+fz-dz,d.roof,Part.ROOF);
            put(x-fx+dx,y0,z-fz,x+fx-dx,y1,z-fz+iz,d.roof,Part.ROOF);
            put(x-fx+dx,y0,z+fz-iz,x+fx-dx,y1,z+fz,d.roof,Part.ROOF);
            for(int c=-1;c<=1;c+=2)for(int s=-1;s<=1;s+=2)for(int j=0;j<5;j++){
                double a=fx-dx*j/5.0,b=fx-dx*(j+1)/5.0;
                double g=fz-dz+dz*j/5.0,h=fz-dz+dz*(j+1)/5.0;
                put(x+Math.min(s*a,s*b)-ix*.41,y0,z+Math.min(c*g,c*h)-iz*.39,
                    x+Math.max(s*a,s*b)+ix*.41,y1,z+Math.max(c*g,c*h)+iz*.39,
                    i==0?d.accent:d.roof,Part.ROOF);
            }
        }
        b.clear(x-rx-.28,z-rz-.28,x+rx+.28,z+rz+.28,y-.19,y+rise+.22);
    }
    private List<Point> approach(){
        // Real door path, not optional sculpture path: each geometrically
        // verified turn subdivides the public mass before the ticket control.
        double k=e-2.4;
        return switch(b.index+1){
            case 2 -> List.of(g(k,0),g(74.2,0),g(74.2,-6.81),g(55.11,-6.81),g(55.11,0),g(f-1,0));
            case 3 -> List.of(g(k,0),g(69.32,0),g(69.32,8.41),g(48.41,8.41),g(48.41,0),g(f-1,0));
            case 4 -> List.of(g(k,0),g(77.16,0),g(77.16,-7.61),g(61.96,-7.61),g(61.96,0),g(f-1,0));
            case 5 -> List.of(g(k,0),g(63.19,0),g(63.19,-6.40),g(56.1,-6.40),g(56.1,2.28),g(46.18,2.28),g(46.18,0),g(f-1,0));
            case 8 -> List.of(g(k,0),g(66.29,0),g(66.29,6.02),g(56.31,6.02),g(56.31,0),g(f-1,0));
            case 9 -> List.of(g(k,0),g(74.62,0),g(74.62,8.23),g(60.34,8.23),g(60.34,0),g(f-1,0));
            case 10 -> List.of(g(k,0),g(70.07,0),g(70.07,-6.73),g(52.27,-6.73),g(52.27,0),g(f-1,0));
            case 11 -> List.of(g(k,0),g(62.54,0),g(62.54,5.37),g(50.92,5.37),g(50.92,0),g(f-1,0));
            default->throw new AssertionError();
        };
    }
    private void path(List<Point> points,double breadth){
        for(int i=1;i<points.size();i++){
            Point a=points.get(i-1),c=points.get(i);
            floor(Math.min(a.x(),c.x())-breadth,Math.min(a.z(),c.z())-breadth,
                  Math.min(e,Math.max(a.x(),c.x())+breadth),Math.max(a.z(),c.z())+breadth);
        }
    }
    private void outside(){
        path(approach(),3.1);
        floor(e-3.62,-9.68,e,9.72);
        // Terrain remains a construction input, not only a color override:
        // the small arriving terrace changes from a basin to a rock seat or
        // planted sill. None of these occupy the station-front passage.
        floor(e-5.05,9.61,e,14.57);
        switch(b.terrain){
            case WATER -> water(e-4.61,10.44,e-.54,13.88);
            case HILLS -> {
                for(int i=0;i<3;i++)wall(e-4.63+i*.73,10.34+i*.48,e-.59,13.91-i*.47,G,G+.47+i*.31,d.accent);
            }
            case FOREST -> {
                put(e-4.52,G,10.54,e-.56,G+.28,13.96,d.accent,Part.LANDSCAPE);
                plant(e-3.41,12.21,.93);plant(e-1.47,12.52,1.16);
            }
            case PLAIN -> seat(e-2.45,12.26,1.57);
        }
        floor(f+1.09,-14.7,55.93,14.7);
        List<Point> gallery=new ArrayList<>(approach());
        // A separate destinations sequence comes from the real forecourt or
        // the actual rails-side auditorium, depending on each plan.
        switch(b.index+1){
            case 2->cliff(gallery);
            case 3->peach(gallery);
            case 4->citadel(gallery);
            case 5->stoneStreet(gallery);
            case 8->woodland(gallery);
            case 9->eight(gallery);
            case 10->town(gallery);
            case 11->polder(gallery);
            default->throw new AssertionError();
        }
        b.walks.put(Walk.PUBLIC_GALLERY,List.copyOf(gallery));
    }
    private void sign(double x,double h){
        b.sign(Spot.NAME_SIGN,x,h,0,1,0,8.65,1.12,"");
    }
    private void porch(double x,double z,double X,double Z,double h,int shape){
        floor(x,z,X,Z);
        for(double j:new double[]{z+.72,Z-.70}){
            wall(x+.37,j-.42,x+1.11,j+.42,G,h,d.masonry);
            wall(X-1.11,j-.41,X-.37,j+.41,G,h,d.masonry);
            trim(x+.18,j-.54,X-.16,j+.54,h-.32,d.timber);
        }
        cap(x-.39,z-.73,X+.40,Z+.72,h,shape==0?2.83:3.6,shape==1?2.3:3.14,shape!=2,.92);
        lit(X-1.20,(z+Z)*.5,h-2.02,.50);
    }
    private void bay(double x,double z,double X,double Z,double y,double h,int style){
        plinth(x,z,X,Z,y,d.masonry);
        wall(x,z,x+.62,Z,y,h,d.masonry);
        wall(X-.59,z,X,Z,y,h,d.masonry);
        boolean n=(style&1)!=0;
        double back=n?z:Z;
        wall(x,back-.31,X,back+.31,y,h,d.masonry);
        for(double j:new double[]{z+.83,Z-.80})trim(x-.21,j-.16,X+.21,j+.16,h-.26,d.timber);
        cap(x-.77,z-.76,X+.78,Z+.81,h,2.6+style*.31,style==3?0:2.2,style!=2,.78);
        lit(X-2.12,n?Z-2.06:z+2.07,h-1.6,.55);
    }
    private void stair(List<Point> route,double x,double z,double y,int dx,int dz,int steps,double width,int grade){
        for(int i=0;i<steps;i++){
            double a=x+dx*.87*i,c=z+dz*.87*i,h=y+(i+1)*.40*grade;
            double x0=dx==0?a-width*.5:Math.min(a,a+dx*.87),x1=dx==0?a+width*.5:Math.max(a,a+dx*.87);
            double z0=dz==0?c-width*.5:Math.min(c,c+dz*.87),z1=dz==0?c+width*.5:Math.max(c,c+dz*.87);
            put(x0,h-.45,z0,x1+.0006,h,z1+.0006,i%4==1?d.accent:d.masonry,Part.STAIR);
            b.clear(x0-.09,z0-.09,x1+.09,z1+.09,h-.49,h+2.26);
            for(int s:new int[]{-1,1}){
                if(dx==0){double q=a+s*(width*.5+.067);put(q-.054,h-.44,z0,q+.056,h+.84,z1+.001,d.timber,Part.RAILING);}
                else{double q=c+s*(width*.5+.067);put(x0,h-.44,q-.054,x1+.001,h+.84,q+.056,d.timber,Part.RAILING);}
            }
            route.add(new Point(a+dx*.435,h,c+dz*.435));
        }
    }
    private void stonePortal(double x,double z,double width,double h,double bottom){
        final int steps=11;
        double half=width*.5;
        for(int i=0;i<steps;i++){
            double t=i/(double)steps,v=(i+1)/(double)steps;
            double y=bottom+h*t,Y=bottom+h*v+.013,cut=half*Math.sqrt(Math.max(.38,1-v*v*.61));
            wall(x-.76,z-half-2.64,x+.78,z-cut,y,Y,i%4==2?d.accent:d.masonry);
            wall(x-.76,z+cut,x+.78,z+half+2.62,y,Y,i%4==2?d.accent:d.masonry);
        }
        wall(x-.80,z-half-2.65,x+.81,z+half+2.64,bottom+h,bottom+h+.80,d.masonry);
        trim(x-1.12,z-half-2.82,x+1.14,z+half+2.82,bottom+h+.81,d.timber);
    }
    private void cliff(List<Point> v){
        SixHouses.forecourt(b);
        floor(53.4,-2.26,63.12,7.13);
        v.clear();
        floor(53.4,-2.26,63.12,7.13);
        v.addAll(List.of(g(e-2.4,0),g(74.2,0),g(74.2,-6.81),g(55.11,-6.81),g(55.11,0),g(59.1,0),g(59.1,6.65)));
        stair(v,59.1,7.04,G,0,1,15,4.11,1);
        plinth(56.51,20.07,67.05,28.33,7.11,d.masonry);
        v.add(new Point(59.1,7.11,22.61));v.add(new Point(62.6,7.11,24.31));
        sign(81.56,6.02);
    }
    private void peach(List<Point> v){
        SixHouses.forecourt(b);
        v.clear();v.addAll(List.of(g(e-2.4,0),g(69.32,0),g(69.32,8.41),g(61.01,8.41),g(61.01,15.01),g(60.87,19.41)));
        sign(76.43,5.62);
    }
    private void citadel(List<Point> v){
        floor(47.25,-35.26,86.72,34.51);
        for(double q:new double[]{-33.6,33.12})stone(49.91,q-.66,85.07,q+.72,-4.67,9.75);
        stonePortal(82.23,0,15.89,6.61,G);
        NorthMonuments.gate(b);
        bay(60.6,-33.47,83.12,-17.21,G,10.11,2);
        bay(59.06,17.21,85.35,33.33,G,10.74,1);
        for(double q:new double[]{-27.0,26.18}){
            plinth(78.9,q-3.5,88.13,q+3.55,8.83,d.accent);
            cap(77.99,q-4.12,88.45,q+4.11,9.03,2.55,2.69,true,.74);
        }
        water(64.21,6.06,75.78,13.79);
        seat(63.4,-14.4,2.77);
        v.clear();v.addAll(List.of(g(e-2.4,0),g(77.16,0),g(77.16,-7.61),g(72.86,-7.61),g(72.86,-14.32)));
        NorthMonuments.gateWalk(b,v);
        sign(86.38,6.83);
    }
    private void stoneStreet(List<Point> v){
        SixHouses.forecourt(b);
        v.clear();v.addAll(List.of(g(e-2.4,0),g(63.19,0),g(63.19,-6.40),g(56.1,-6.4),g(56.1,2.28),g(59.6,2.28),g(59.6,11.98)));
        SixHouses.canalWalk(b,v);
        sign(69.46,4.72);
    }
    private void woodland(List<Point> v){
        SixHouses.forecourt(b);
        v.clear();v.addAll(List.of(g(e-2.4,0),g(66.29,0),g(66.29,6.02),g(61.75,6.02),g(61.75,19.26)));
        sign(74.33,5.37);
    }
    private void roofedWoodWalk(double x,double z,double X,double Z,double h){
        wall(x,z,x+.72,Z,G,h,d.timber);
        wall(X-.75,z,X,Z,G,h,d.timber);
        cap(x-.61,z-.60,X+.61,Z+.63,h,1.53,1.38,true,.54);
        lit((x+X)*.5,(z+Z)*.5,h-1.41,.37);
    }
    private void eight(List<Point> v){
        floor(46.57,-32.1,82.1,31.4);
        // Half octagonal entrance gallery aligns with the actual skylight
        // above the core's octagonal waiting space, not a separate prop.
        NorthMonuments.hall(b);
        wall(52.13,-20.76,53.01,-12.33,G,7.29,d.masonry);
        wall(75.47,-21.13,76.56,-12.42,G,7.29,d.masonry);
        wall(52.27,3.41,53.05,7.78,G,6.97,d.masonry);
        wall(73.31,3.34,74.03,5.39,G,7.32,d.masonry);
        for(double a:new double[]{54.22,61.83,67.9,78.14}){
            lit(a,-9.53,5.11,.45);
            lit(a,11.25,5.11,.45);
        }
        water(58.8,-21.49,72.31,-13.62);
        bay(52.75,15.21,77.47,28.81,G,7.19,2);
        v.clear();v.addAll(List.of(g(e-2.4,0),g(74.62,0),g(74.62,8.23),g(69.3,8.23),g(69.3,19.65)));
        sign(82.12,5.8);
    }
    private void town(List<Point> v){
        SixHouses.forecourt(b);
        v.clear();v.addAll(List.of(g(e-2.4,0),g(70.07,0),g(70.07,-6.73),g(68.01,-6.73),g(68.01,-15.90)));
        sign(83.5,5.62);
    }
    private void polder(List<Point> v){
        SixHouses.forecourt(b);
        v.clear();v.addAll(List.of(g(e-2.4,0),g(62.54,0),g(62.54,5.37),g(58.26,5.37),g(58.26,16.48)));
        sign(70.77,5.49);
    }
}
