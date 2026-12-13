// Distances run from car 08 toward 01 on either line, including after reversal.
// Return the actual machine's car, even if the passenger has stepped just
// across the joint into the adjacent mesh. A missing car must not serve water.
export function waterCar(rider){
    if(!rider?.standing||rider.cab||rider.sit)return -1;
    const n=Math.round((rider.offset+3.32)/25.5);
    return n>=1&&n<=7&&Math.abs(rider.offset-(n*25.5-3.32))<=.86+1e-9?n-1:-1;
}

export const BOTTLE='minecraft:glass_bottle';
// Bedrock drinkable potion data values, regular strength and duration.
// https://learn.microsoft.com/minecraft/creator/documents/create-custom-potions
const potions=[
    [14,'迅捷'],[5,'夜视'],[19,'水下呼吸'],[21,'治疗'],[9,'跳跃'],[12,'抗火']
];

/** @param {import('@minecraft/server').Player} player */
export function fillBottle(player){
    const inv=player.getComponent('minecraft:inventory')?.container;
    const hand=player.selectedSlotIndex;
    const bottle=inv?.getItem(hand);
    if(bottle?.typeId!==BOTTLE)throw Error('请手持空玻璃瓶');

    // Single bottles swap in place, even with a full bag. Otherwise reserve a
    // free slot first. Never use /give (it can drop the potion off the train).
    let dest=hand;
    if(bottle.amount>1){
        dest=0;
        while(dest<inv.size&&inv.getItem(dest))dest++;
        if(dest===inv.size)throw Error('背包已满，请先空出一格');
    }
    const slot=dest<9?'slot.hotbar '+dest:'slot.inventory '+(dest-9);
    const mode=dest===hand?'destroy':'keep';
    const [data,name]=potions[Math.floor(Math.random()*potions.length)];
    // Script API 2.0 does not expose potion variants through ItemStack. Send
    // the command synchronously as this rider and verify the actual output
    // before debiting a stack. Both writes finish inside the same script tick.
    try{
        const result=player.runCommand('replaceitem entity @s '+slot+' '+mode+' minecraft:potion 1 '+data);
        if(!result.successCount||inv.getItem(dest)?.typeId!=='minecraft:potion')throw Error();
        if(dest!==hand){
            const rest=bottle.clone();
            rest.amount--;
            inv.setItem(hand,rest);
        }
    }catch{
        const current=inv.getItem(dest);
        if(current?.typeId==='minecraft:potion'||(!current&&dest===hand))
            inv.setItem(dest,dest===hand?bottle:undefined);
        throw Error('接水失败，请检查世界是否允许命令');
    }
    return '§b饮水机 · 接到一瓶'+name+'药水';
}
