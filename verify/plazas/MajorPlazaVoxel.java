import java.nio.file.*;
import java.util.Locale;
import rail380.app.Circuit;
import rail380.app.ExitGate;
import rail380.app.Line;
import rail380.app.Passenger.Place;
import rail380.app.Terminal;
import rail380.server.Platform;

/** Actual client/server collision layers for all three main station assets. */
public final class MajorPlazaVoxel extends VoxelWalk {
    private static void verify(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static boolean solid(Terminal terminal,double X,double Y,double Z){
        for(var a:terminal.pieces)if(a.solid()&&a.x()<X&&X<a.X()&&a.y()<Y&&Y<a.Y()&&a.z()<Z&&Z<a.Z())return true;
        return false;
    }
    public static void main(String[] args)throws Exception{

        var p=Terminal.at(0,true); var q=Terminal.at(1,true); var r=Terminal.at(2,true);
        verify(p!=q&&q!=r&&p!=r&&Terminal.at(0,false)==q&&Terminal.at(2,false)==q,"station asset selection");
        // Three discriminating geometric witnesses, not just distinct arrays.
        for(var x:new Terminal[]{p,q,r}){
            verify(solid(x,170,-4.5,5),"missing original plaza command landing");
            boolean basin=!solid(x,141,-4.48,-47);
            boolean plateau=solid(x,125,-3.24,-55);
            boolean originalWall=solid(x,161,-2.7,.01);
            verify((x==p)==basin&&(x==r)==plateau&&(x==q)==originalWall,"not the expected physical asset: "+basin+" "+plateau+" "+originalWall);
        }
        var rows=Files.readAllLines(Path.of(args[0]));
        int passed=0;
        for(int angle=0;angle<360;angle+=90){
            var route=new Circuit(Line.shuttle("A",0,80,0,angle),743851,new byte[Circuit.STOPS]);
            for(boolean client:new boolean[]{false,true}){
                local=client;Platform.syncFleet(local,route,(s,l)->0);
                for(String row:rows){
                    String[] c=row.split("\t");int station=Integer.parseInt(c[0]);
                    var base=route.site(station);double yaw=Math.toRadians(base.yaw());
                    double u=Math.rint(Math.cos(yaw)),v=Math.rint(Math.sin(yaw));
                    for(int i=2;i<c.length;i++){
                        String[] a=c[i].split(",");
                        double A=Double.parseDouble(a[0]),B=Double.parseDouble(a[1]),C=Double.parseDouble(a[2]);
                        double X=base.x()+u*A-v*C,Z=base.z()+v*A+u*C,Y=base.y()+B;
                        if(i==2){
                            x=X;y=Y+.001;z=Z;
                            verify(move(0,0,.501),"bad origin "+row);
                        }else{
                            int n=(int)Math.ceil(Math.hypot(X-x,Z-z)/.145);
                            for(int j=n;j>0;j--)verify(move((X-x)/j,(Z-z)/j,.501),
                                "Blocked "+c[0]+" "+c[1]+" a="+angle+" client="+client+" q="+x+","+y+","+z);
                        }
                        verify(Math.abs(Y-y)<.004,"floor "+c[0]+" "+c[1]+" "+x+","+y+","+z+" expected "+Y);
                    }
                    passed++;
                }
            }
        }
        verify(passed==rows.size()*8,"coverage");
        var sill=ExitGate.MAIN;
        verify(sill.exit(new Place(75.6,-4.39,20),new Place(76.3,-4.39,20)),"outward gate moved");
        verify(!sill.exit(new Place(76.3,-4.39,20),new Place(75.6,-4.39,20)),"reverse gate accepted");
        verify(!sill.exit(new Place(75.6,1.11,20),new Place(76.3,1.11,20)),"different level accepted");
        System.out.printf(Locale.ROOT,"MAIN PLAZAS PASS: 3 distinct assets, %d traversals, %d exact Minecraft VoxelShape moves, highest step %.6f m, and exit sill negative controls%n",passed,count,maxRise);
    }
}
