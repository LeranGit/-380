import rail380.app.Line;
import java.io.*;
class Reference {
    public static void main(String[] args)throws Exception{
        var out=new DataOutputStream(new BufferedOutputStream(System.out));
        for(String mode:new String[]{"demo","curve","real","shuttle"}){
            var line=mode.equals("shuttle")?Line.shuttle("A",0,0,0,0):Line.demo("A",0,0,0,0,mode.equals("real"),mode.equals("curve"));
            var r=line.route();
            for(boolean rev:new boolean[]{false,true}){
                var p=line.plan(r,rev);
                out.writeInt((int)p.durationTicks());
                do{
                    double s=rev?(line.shuttle()?Line.SPACING:r.length()-204)-p.s():204+p.s();
                    out.writeDouble(s);out.writeDouble(p.v()*3.6);
                    var point=r.at(s);
                    out.writeDouble(point.x());out.writeDouble(point.z());out.writeDouble(point.yaw());
                    if(p.arrived())break;
                    p.step();
                }while(true);
            }
        }
        out.flush();
    }
}
