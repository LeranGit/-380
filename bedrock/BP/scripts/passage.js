// Physical coordinates never reverse at a terminus. Car 08 is at 0 m,
// car 01 at 204 m. Each joint has a saloon door on either side of it.
const STROKE=13;
const centres=Array.from({length:14},(_,j)=>(1+(j>>1))*25.5+(j%2?4.38:-4.38));
const clamp=(x,lo,hi)=>Math.min(hi,Math.max(lo,x));
const face=j=>j>=4?1:-1;
const head=j=>j===0||j===7;
const middle=j=>(j+.5)*25.5;
export function sitting(j){
    return middle(j)+face(j)*(head(j)?-.45:.47);
}
export function lateral(j,s,standing){
    if(!standing)return face(j)*(head(j)?-.71:-.815);
    // Clear the last armrest before crossing to the centre of the vestibule.
    const d=Math.abs(s-middle(j));
    return head(j)?0:-face(j)*(.149+.0475*clamp((7.96-d)/.56,0,1))*clamp((9.45-d)/.89,0,1);
}

export class Gangway {
    constructor(){
        this.progress=centres.map(()=>0);
        this.hold=centres.map(()=>0);
    }
    opening(n){
        const t=Math.round((this.progress[n]||0)*36/STROKE)/36;
        return t*t*(3-2*t);
    }
    tick(s,listener,visitors=[]){
        for(let n=0;n<centres.length;n++){
            const d=Math.abs(centres[n]-s);
            const old=this.progress[n];
            const near=d<=2.2+1e-9||visitors.some(p=>Math.abs(centres[n]-p)<=2.2);
            if(!near&&!old)continue;
            const open=near||this.hold[n]>0;
            this.hold[n]=near?24:Math.max(0,this.hold[n]-1);
            this.progress[n]=clamp(old+(open?1:-1),0,STROKE);
            if(d<5&&listener&&(open?old===0:old===STROKE)){
                try{listener.playSound(open?'h380.door_open':'h380.door_close',
                    {volume:.105,pitch:1});}catch{}
            }
        }
    }
    step(s,input){
        let next=clamp(s+.1*clamp(input,-1,1),10.75,193.25);
        for(let n=0;n<centres.length;n++){
            const z=centres[n];
            if(Math.abs(next-z)>=.38||this.opening(n)>=.99)continue;
            // Do not push someone already in the threshold back into the door.
            if(next>s&&s<z)next=Math.max(s,z-.38);
            if(next<s&&s>z)next=Math.min(s,z+.38);
        }
        return next;
    }
    sync(entity,j,cache){
        if(!entity?.isValid)return;
        const low=this.opening(2*j-1),high=this.opening(2*j);
        const front=j<4?low:high,back=j<4?high:low;
        const last=cache.get(entity);
        if(!last)entity.setProperty('h380:car',8-j);
        if((last?.front??0)!==front)entity.setProperty('h380:gang_front',front);
        if((last?.back??0)!==back)entity.setProperty('h380:gang_back',back);
        if(last?.front!==front||last?.back!==back)cache.set(entity,{front,back});
    }
}
