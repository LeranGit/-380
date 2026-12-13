package rail380.app;

import rail380.geometry.Route;

/** Directions never change station numbering. Index 0 is the low-chainage end, labelled car 08. */
public final class Stations {
    private Stations(){}
    public static String name(int station){
        return switch(station){case 0->"舒城东";case 1->"桐城东";case 2->"安庆西";default->throw new IllegalArgumentException("车站编号为 1 至 3");};
    }
    public static int stop(boolean second,boolean rev,int lane){
        return !second?1:rev==(lane==0)?0:2;
    }
    public static int departure(boolean second,boolean rev,int dwell,int lane){
        boolean end=dwell>0?second:!second;
        return end?1:(rev==(lane==0)?0:2);
    }
    /** Next usable departure from a station. A late passenger uses the other track next time. */
    public static int platform(int origin,int destination,boolean rev,boolean second,int dwell){
        boolean inbound=!second;
        if(dwell>0 && dwell<60)inbound=false;
        boolean nextReverse=inbound?rev:!rev;
        if(origin!=1){
            nextReverse=rev;
            if(dwell>0&&second&&dwell<60)nextReverse=!rev;
            // At a terminal the next departure follows the current incoming direction in reverse.
            nextReverse=!nextReverse;
        }
        return (destination<origin)==nextReverse?0:1;
    }
    public static double center(Route r,int station){return station==0?102:station==1?r.length()*.5:r.length()-102;}
    public static Route.Pose site(Route r,int station){return r.at(center(r,station));}
    public static int nearest(Route r,double x,double z){
        if(!r.shuttle)return 0;
        var p=r.at(102);double a=Math.toRadians(p.yaw());
        return Math.clamp((int)Math.round((-(x-p.x())*Math.sin(a)+(z-p.z())*Math.cos(a))/Line.SPACING),0,2);
    }
    public static Route.Pose bay(Route r,int station,int index){
        return r.car(center(r,station)-102+(index+.5)*PITCH,17.5);
    }
    public static final double PITCH=25.5, GAP=11.18;
    public static boolean gate(int index,int side){return side<0?index>0:index<7;}
    public static Route.Pose bay(Route route,boolean atB,int index){
        return route.car((atB?route.length()-204:0)+(index+.5)*PITCH,17.5);
    }
    public static int doors(int remaining,boolean shuttle){
        if(!shuttle||remaining<=0)return remaining;
        return Math.min(remaining,Math.max(100,remaining-Service.LONG_DWELL+Service.DWELL));
    }
    public static double opening(double remaining){
        double t=Math.clamp(Math.min((290-remaining)/30.,(remaining-14)/36.),0,1);
        return t*t*(3-2*t);
    }
    public static boolean boarding(int remaining){return remaining>=60 && remaining<=260;}
    public static String name(boolean b){return b?"安庆西":"桐城东";}
    public static String display(int d,boolean reverse){
        if(d<=0)return "开往"+name(!reverse);
        String state=d>290?"到站":d>260?"开门中":d>=60?"请上车":d>50?"即将关门":d>14?"关门中":"门已锁闭";
        return name(!reverse)+" · "+state;
    }
    public static boolean valid(Route route){
        if(route.length()<410)return false;
        for(boolean b:new boolean[]{false,true}){
            Route.Pose prev=null;
            for(int i=0;i<8;i++){
                var p=bay(route,b,i);
                double yaw=Math.toRadians(p.yaw());
                if(Math.abs(p.pitch())>.001 || Math.abs(Math.sin(2*yaw))>.024)return false;
                if(prev!=null){
                    double a=Math.toRadians(prev.yaw());
                    if(Math.abs(prev.y()-p.y())>.001 ||
                            Math.hypot(p.x()-prev.x()+12.75*(Math.sin(yaw)+Math.sin(a)),
                                       p.z()-prev.z()-12.75*(Math.cos(yaw)+Math.cos(a)))>.016 ||
                            Math.abs(Math.sin(yaw-a))>.003)return false;
                }
                prev=p;
            }
        }
        return true;
    }
}
