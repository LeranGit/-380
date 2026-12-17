import java.nio.file.Files;
import java.nio.file.Path;
import rail380.app.Circuit;
import rail380.app.Line;
import rail380.app.Terminal;
import rail380.server.Platform;

/** Real VoxelShapes movement in the 23-stop circuit's two local layers. */
public final class VoxelShucheng extends VoxelWalk {
    public static void main(String[] args)throws Exception{
        var scenarios=Files.readAllLines(Path.of(args[0]));
        if(Terminal.at(0,true)==Terminal.EAST||Terminal.at(1,true)!=Terminal.EAST||
                Terminal.at(0,false)!=Terminal.EAST)throw new AssertionError("station selector");
        int passed=0;
        for(int angle=0;angle<360;angle+=90){
            var route=new Circuit(Line.shuttle("A",0,80,0,angle),743851,new byte[Circuit.STOPS]);
            var p=route.site(0);
            double theta=Math.toRadians(p.yaw()),c=Math.rint(Math.cos(theta)),s=Math.rint(Math.sin(theta));
            for(boolean client:new boolean[]{false,true}){
                local=client;Platform.syncFleet(local,route,(station,lane)->0);
                for(String row:scenarios){
                    String[] cols=row.split("\t");boolean block=cols[0].equals("block"),blocked=false;
                    route:for(int i=2;i<cols.length;i++){
                        String[] v=cols[i].split(",");
                        double a=Double.parseDouble(v[0]),b=Double.parseDouble(v[1]),d=Double.parseDouble(v[2]);
                        double X=p.x()+c*a-s*d,Z=p.z()+s*a+c*d,Y=p.y()+b;
                        if(i==2){
                            x=X;y=Y+.001;z=Z;
                            if(!move(0,0))throw new AssertionError("invalid origin "+cols[1]);
                        }else{
                            int n=(int)Math.ceil(Math.hypot(X-x,Z-z)/.13);
                            for(int j=n;j>0;j--)if(!move((X-x)/j,(Z-z)/j)){
                                if(block&&i==cols.length-1){
                                    double dx=x-p.x(),dz=z-p.z();
                                    double u=c*dx+s*dz;
                                    if(u>70.8&&u<71.25){blocked=true;break route;}
                                }
                                throw new AssertionError("blocked "+cols[1]+", a="+angle+", client="+client+", x y z="+x+" "+y+" "+z);
                            }
                        }
                        if(Math.abs(Y-y)>EPS)throw new AssertionError("bad Y for "+cols[1]+": "+y+" vs "+Y);
                    }
                    if(block!=blocked)throw new AssertionError("bypassed security");
                    passed++;
                }
            }
        }
        System.out.printf("PASS 1.21.1 VoxelShapes and Platform.shapes: %d traversals, %d movement steps, max step %.6fm%n",passed,count,maxRise);
    }
}
