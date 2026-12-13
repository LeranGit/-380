package rail380.app;

import java.util.Locale;

/** Positions are the cushion centres in art/build.py. End coaches use 2+2,
 * intermediate coaches 2+3. Cars 05–08 face opposite the route's local axis. */
public final class Seating {
    private Seating(){}
    private static final String ALL="ABCDF";
    private static boolean head(int coach){return coach==1||coach==8;}
    static int face(int coach){return coach<=4?1:-1;}
    public static int rows(int coach){return head(coach)?9:16;}
    public static String letters(int coach){return head(coach)?"ACDF":ALL;}
    static double pitch(int coach){return (head(coach)?10.99:16.50)/rows(coach);}
    // Positive, stable wire numbers including the gap for B in a first-class row.
    // Zero is the original boarding seat, also used by legacy network snapshots.
    private static int number(int coach,int code){return code==0?(head(coach)?34:44):code;}
    public static boolean valid(int coach,int code){
        if(coach<0||coach>8)return false;
        if(code==0)return true;
        return coach!=0&&code>0&&code<=rows(coach)*5&&(!head(coach)||code%5!=2);
    }
    public static int code(int coach,String name){
        if(coach<=0||coach>8)throw new IllegalArgumentException("请先进入客室");
        String input=name==null?"":name.toUpperCase(Locale.ROOT);
        if(input.matches("[0-9]{1,2}[ABCDF]")){
            int row=Integer.parseInt(input.substring(0,input.length()-1));
            int c=5*(row-1)+ALL.indexOf(input.charAt(input.length()-1))+1;
            if(c>0&&valid(coach,c))return c;
        }
        throw new IllegalArgumentException("本车有 1–"+rows(coach)+" 排，可选 "+letters(coach)+"，例如 05A");
    }
    public static String label(int coach,int code){
        int n=number(coach,code)-1;
        int row=n/5+1;
        return (row<10?"0":"")+row+ALL.charAt(n%5);
    }
    public static double x(int coach,int code){
        int column=(number(coach,code)-1)%5;
        if(head(coach))return switch(column){
            case 0 -> 1.2175;
            case 2 -> .7125;
            case 3 -> -.7125;
            case 4 -> -1.2175;
            default -> throw new IllegalArgumentException("本车没有 B 座");
        };
        return column<3?1.48-(column+.5)*1.297/3:-.576-(column-2.5)*.452;
    }
    public static double z(int coach,int code){
        return -8.26+((number(coach,code)-1)/5)*pitch(coach)+.424;
    }
    public static double side(int coach,int code){
        if(coach==0)return 0;
        if(code==0)return (head(coach)?-.71:-.815)*face(coach);
        return x(coach,code)*face(coach);
    }
    public static double along(int coach,int code){
        if(code==0)return Gangway.seated(coach);
        return Service.coachOffset(coach)+(z(coach,code)+.05)*face(coach);
    }
    /** A standing player in the footwell sits on the cushion behind that gap.
     * From the aisle, choose the closer of the two aisle seats. */
    public static int nearest(int coach,double along,double side){
        if(coach<1||coach>8)throw new IllegalArgumentException("请先进入客室");
        double z=(along-Service.coachOffset(coach))*face(coach);
        int row=Math.clamp((int)Math.floor((z+8.26)/pitch(coach)),0,rows(coach)-1);
        int best=0;
        double distance=Double.POSITIVE_INFINITY;
        for(int n=row*5+1;n<=row*5+5;n++)if(valid(coach,n)){
            double d=Math.abs(side(coach,n)-side);
            if(d<distance){distance=d;best=n;}
        }
        return best;
    }
}
