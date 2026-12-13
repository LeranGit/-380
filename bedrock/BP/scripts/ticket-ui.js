// Native Bedrock action forms. Only the confirmation page can debit a fare.
// A token belongs to one player, one station visit and the current line.
const icon=name=>'textures/ui/h380/'+name;
const today=()=>{
    const d=new Date(Date.now()+8*3600000);
    return (d.getUTCMonth()+1)+'月'+d.getUTCDate()+'日  今天';
};
const balance=p=>{
    const inv=p.getComponent('minecraft:inventory')?.container;
    let count=0;
    if(inv)for(let i=0;i<inv.size;i++){
        const v=inv.getItem(i);
        if(v?.typeId==='minecraft:emerald')count+=v.amount;
    }
    return count;
};
const route=end=>end?'安庆西   →   桐城东':'桐城东   →   安庆西';
export class Tickets {
    constructor(api){
        this.api=api;
        this.sessions=new Map();
    }
    busy(id){return this.sessions.has(id);}
    cancel(id){this.sessions.delete(id);}
    clear(){this.sessions.clear();}
    open(player){
        const id=player.id;
        if(this.busy(id))return;
        const journey=this.api.journey,visit=journey.trips.get(id),line=this.api.line();
        if(!visit||!line||visit.pending||visit.lift)return;
        const dual=line.mode==='shuttle';
        const token={id,player,visit,line,dual,dest:dual?journey.destination(player):null};
        this.sessions.set(id,token);
        this.schedule(token,journey.hasTicket(player)?'pass':'home');
    }
    current(t){
        return this.sessions.get(t.id)===t&&t.player.isValid&&this.api.active(t.player)
            &&this.api.line()===t.line&&this.api.journey.trips.get(t.id)===t.visit;
    }
    close(token,check=false){
        if(this.sessions.get(token.id)!==token)return;
        const ok=this.current(token);
        this.cancel(token.id);
        if(!ok)return;
        const p=token.player,j=this.api.journey;
        // Ignore button presses produced while dismissing an on-screen form.
        token.visit.stamp=j.clock+6;
        if(check&&j.hasTicket(p))j.use(p,'check');
        else{
            j.toEntry(p);
            p.sendMessage(j.hasTicket(p)?'§a电子票已保存，轻按跳跃前往安检。':'§b12306 · 潜行重开购票页，跳跃快捷购买 1 张票。');
        }
    }
    schedule(t,page,retry=0){
        this.api.defer(()=>{
            if(!this.current(t)){this.close(t);return;}
            try{
                this.view(t,page).show(t.player).then(result=>{
                    if(!this.current(t)){this.close(t);return;}
                    if(result.canceled||result.selection===undefined){
                        // Chat can temporarily cover a form after /scriptevent.
                        // A deliberate close is never retried.
                        if(result.cancelationReason===this.api.busyReason&&retry<5)this.schedule(t,page,retry+1);
                        else this.close(t);
                        return;
                    }
                    const i=result.selection;
                    switch(page){
                        case 'home':
                            if(t.dual&&i===2){t.dest=3-t.visit.end-t.dest;this.schedule(t,'home');}
                            else if(i===0)this.schedule(t,'trains');
                            else if(i===1)this.schedule(t,'board');
                            else this.close(t);
                            return;
                        case 'trains':
                            if(i===0)this.schedule(t,'confirm');
                            else if(i===1)this.schedule(t,'home');
                            else this.close(t);
                            return;
                        case 'board':
                            if(i===0)this.schedule(t,'trains');
                            else if(i===1)this.schedule(t,'home');
                            else this.close(t);
                            return;
                        case 'confirm':
                            if(i===0){
                                if(!this.api.journey.hasTicket(t.player)){
                                    if(balance(t.player)<1){this.schedule(t,'missing');return;}
                                    t.player.sendMessage(this.api.journey.purchase(t.player,t.dest));
                                }
                                this.schedule(t,'pass');
                            }else if(i===1)this.schedule(t,'trains');
                            else this.close(t);
                            return;
                        case 'missing':this.close(t);return;
                        case 'pass':this.close(t,i===0);return;
                    }
                }).catch(e=>this.fail(t,e));
            }catch(e){this.fail(t,e);}
        },retry?6:2);
    }
    fail(t,e){
        if(this.current(t))t.player.sendMessage('§e12306 · '+e.message);
        this.close(t);
    }
    view(t,page){
        const p=t.player,line=t.line,end=t.visit.end;
        const names=['舒城东','桐城东','安庆西'];
        const trip=t.dual?names[end]+'   →   '+names[t.dest]:route(end);
        const train='CRH380'+line.train.toUpperCase();
        const day=today(),price='1 颗绿宝石';
        const stops=t.dual?Math.abs(end-t.dest):1;
        const travel=Math.ceil(this.api.time(line.mode,end)*stops+60*(stops-1));
        const duration=(travel>=60?Math.floor(travel/60)+'分':'')+(travel%60)+'秒';
        const from=t.dual?names[end]:end?'安庆西':'桐城东';
        const lane=t.dual?this.api.lane(end,t.dest):0;
        const station=t.dual?(lane?'经天桥':'大厅直行'):end?'站台验票':'1 号检票口';
        const seat=(lane+1)+' 站台   ·   04 车';
        /** @type {import('@minecraft/server-ui').ActionFormData} */
        const form=this.api.form();
        if(page==='home'&&t.dual)return form.title('§3§l12306   §r火车票')
            .body('§b§l'+trip+'§r\n'+day+'  ·  '+(70*stops)+' km\n'+seat+' · 站台随班次变化')
            .button('查询车票',icon('search')).button('车站大屏   '+from,icon('board'))
            .button('改到 '+names[3-end-t.dest],icon('back'));
        if(page==='home')return form.title('§3§l12306   §r火车票')
            .body('§b§l'+trip+'§r\n\n'+day+'\n§7直达  ·  1 位乘车人  ·  单程§r')
            .button('查询车票',icon('search'))
            .button('车站大屏   '+from,icon('board'));
        if(page==='board')return form.title('§3§l12306   §r车站大屏')
            .body('§b'+train+'   '+trip+'§r\n\n'+station+'   ·   '+seat+'\n'+this.api.status()+'\n\n§7打开页面时的列车状态§r')
            .button('查询车票',icon('search'))
            .button('返回首页',icon('back'));
        if(page==='trains')return form.title('§3§l12306   §r选择车次')
            .body(day+'   ·   直达 1 趟\n\n§b§l'+trip+'§r\n'+train+'   ·   约 '+duration+'\n§7按游戏时间估算，不含区块等待§r\n\n'+this.api.availability(end,lane))
            .button(train+'   '+price,icon('train'))
            .button('返回查询',icon('back'));
        if(page==='confirm')return form.title('§3§l12306   §r确认订单')
            .body('§b§l'+trip+'§r\n'+day+'   ·   '+train+'\n'+station+'   ·   '+seat+
                '\n\n乘车人   '+p.name+'\n背包   '+balance(p)+' 颗绿宝石\n§6应付   '+price+'§r\n§7单次乘车，回程需另购票。§r')
            .button('确认支付   '+price,icon('pay'))
            .button('重新选择',icon('back'));
        if(page==='missing')return form.title('§3§l12306   §r余额不足')
            .body('背包中缺少绿宝石，订单未扣款。\n请备好 1 颗绿宝石，再按潜行购票。')
            .button('返回游戏',icon('back'));
        return form.title('§3§l12306   §r电子客票')
            .body('§a已出票   ·   待安检§r\n\n§b§l'+trip+'§r\n'+train+'   ·   '+seat+'\n'+station+'   ·   '+p.name+
                '\n\n实付   '+price+'\n§7本人单次使用，入座时核销。§r')
            .button('前往安检',icon('gate'))
            .button('稍后进站',icon('ticket'));
    }
}
