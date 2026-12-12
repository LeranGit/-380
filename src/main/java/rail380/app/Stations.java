package rail380.app;

import rail380.geometry.Route;

/** Directions never change station numbering. Index 0 is the low-chainage end, labelled car 08. */
public final class Stations {
    private Stations(){}
    public static final double PITCH=25.5, GAP=11.18;
    public static boolean gate(int index,int side){return side<0?index>0:index<7;}
    public static Route.Pose bay(Route route,boolean atB,int index){
        return route.car((atB?route.length()-204:0)+(index+.5)*PITCH,17.5);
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
