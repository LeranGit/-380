// Use real model-derived shapes, not a rectangular replacement car.
import assert from 'node:assert/strict';
import {constrain,TrainCollision} from '../BP/scripts/train-collision.js';
import {Gangway} from '../BP/scripts/passage.js';

const base={kind:'a_coach',j:4,opening:0,front:0,back:0,tray:0};
for(const letter of 'abcd')for(let j=0;j<8;j++){
    const head=j===0||j===7,sign=j<4?-1:1;
    const kind=letter+'_'+(head?'head':j===2||j===5?'pantograph':'coach');
    const car={...base,kind,j};
    const window=constrain(car,[3,1.97,0],[0,1.97,0],.8);
    assert(window.point[0]>1.9,`${kind} glass`);
    const roof=constrain(car,[0,6,0],[0,2,0]);
    assert(roof.ground&&roof.point[1]>3.4);
    assert(constrain(car,[0,-2,0],[0,1,0]).point[1]<0,'underside');
    assert(constrain(car,[0,1.38,0],[0,.1,0]).ground,'saloon floor');
    const seat=constrain(car,[head?0:-.19,1.12,0],[1.25,1.12,0]);
    assert(seat&&seat.point[0]<.5,`${kind} seat`);
    if(head){
        const lo=constrain(car,[0,1.13,14],[0,1.13,2]);
        const hi=constrain(car,[0,2.55,14],[0,2.55,2]);
        assert(lo.point[2]>hi.point[2]+1,'tapered cab nose');
    }
    for(const end of head?[-1]:[-1,1]){
        const z=end*11.18,outer=[3*sign,1.12,z],inner=[.25*sign,1.12,z];
        assert(constrain(car,outer,inner));
        const atDoor=[1.63*sign,1.12,z];
        const release=constrain(car,atDoor,atDoor);
        assert(release&&Math.abs(release.point[0]-atDoor[0])>.3,'closing on a stationary visitor');
        assert(!constrain(car,release.point,release.point),'oscillation in doorway');
        assert(constrain({...car,opening:sign*.2},outer,inner));
        assert(!constrain({...car,opening:sign},outer,inner));
        assert(!constrain({...car,opening:sign},inner,outer));
        assert(constrain({...car,opening:-sign},outer,inner),'opposite side door');
        const x=head?0:-.14,a=[x,1.12,9*end],b=[x,1.12,8.38*end];
        assert(constrain(car,a,b),'closed internal door');
        assert(!constrain({...car,front:1,back:1},a,b),'open internal door');
    }
}
console.log('Bedrock 32 cars, tapered cabs, windows, seats, roof, underfloor and 56 door pairs PASS');

const passenger=(x,y,z)=>({
    location:{x,y,z},getGameMode:()=>'Creative',
    tryTeleport(p){this.location={...p};return true;}
});
for(const yaw of [0,90,180,-90]){
    const c=Math.round(Math.cos(yaw*Math.PI/180)),s=Math.round(Math.sin(yaw*Math.PI/180));
    const xyz=(x,y,z)=>[c*x-s*z,y,s*x+c*z];
    const at=(...v)=>passenger(...xyz(...v)).location;
    const car={isValid:true,location:at(0,0,0),typeId:'h380:a_coach',getRotation:()=>({y:yaw})};
    const cars=new Map([[4,car]]),doors=new Map([[car,0]]),gang=[new Gangway(),new Gangway()];
    const guided=passenger(...xyz(2.5,1.12,11.18)),visitor=passenger(...xyz(2.5,1.12,11.18));
    const solver=new TrainCollision();
    const tick=()=>solver.tick([visitor,guided],cars,p=>p===guided,doors,gang,[{index:4},null]);
    tick();
    guided.location=at(.3,1.12,11.18);
    visitor.location=at(.3,1.12,11.18);tick();
    assert.deepEqual(guided.location,at(.3,1.12,11.18),'boarding interrupted');
    const edge=visitor.location;
    assert(Math.abs(c*edge.x+s*edge.z)>1.95,'visitor passed closed door');
    for(let n=0;n<20;n++)tick();
    assert.deepEqual(visitor.location,edge,'wall contact drift');
    doors.set(car,1);
    visitor.location=at(.3,1.12,11.18);tick();
    assert.deepEqual(visitor.location,at(.3,1.12,11.18));
    visitor.location=at(0,1.12,9);tick();
    for(let n=0;n<13;n++)gang[0].tick(Infinity,null,solver.sensors[0]);
    assert.equal(gang[0].opening(8),1,'visitor proximity');
    visitor.location=at(0,1.12,8.38);tick();
    assert.deepEqual(visitor.location,at(0,1.12,8.38));
    car.location=at(0,0,4.86);tick();
    const p=visitor.location;
    assert(Math.abs(p.x*c+p.z*s)>2.1,'free player carried by moving train');
    assert.equal(Math.abs(-p.x*s+p.z*c-8.38)<.01,true);
    assert.deepEqual(guided.location,at(.3,1.12,11.18));
}
console.log('Bedrock guided boarding with bystander, door sensor, stable contact and moving vehicle on four headings PASS');
