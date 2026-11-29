package com.hunter.mapmobile;
/** Deterministic state machine. A missing HP bar immediately stops sword input. */
public final class Brain {
 public enum Action { WAIT, SEARCH, TARGET, ATTACK, CLOAK, RECOVER, HP_POTION, MP_POTION, SKILL, LOOT, STOP }
 public record Frame(boolean valid, boolean alive, boolean targetHp, boolean mobVisible, int nearby, boolean moved, boolean targetDead, long now, double hp, double mp, boolean hpPotion, boolean mpPotion, boolean skill, boolean loot) {
  public Frame(boolean valid,boolean alive,boolean targetHp,boolean mobVisible,int nearby,boolean moved,boolean targetDead,long now){this(valid,alive,targetHp,mobVisible,nearby,moved,targetDead,now,1,1,false,false,false,false);}
 }
 private long lastCloak,lastHp,lastMp,lastSkill,attackSince,targetAt,lastMove,retryUntil,lootUntil; private boolean fighting; private int lost,failedTargets; public int cloakMax=6; public long cloakInterval=12000, attackLimit=10000, stuckLimit=3500, skillInterval=60000; public double hpThreshold=.50,mpThreshold=.30; public boolean cloakEnabled=true;
 public Brain(){reset();}
 public void reset(){lastCloak=lastHp=lastMp=lastSkill=-10000000;attackSince=targetAt=lastMove=-1;retryUntil=lootUntil=0;fighting=false;lost=failedTargets=0;}
 public Action step(Frame f){long t=f.now;
  if(!f.valid||!f.alive){reset();return Action.STOP;}
  if(f.targetDead||(!f.targetHp&&fighting)) { // release on first missing frame, confirm loss before searching
   if(f.targetDead||++lost>=2){fighting=false;lost=0;attackSince=targetAt=-1;retryUntil=t+500;lootUntil=f.loot?t+1600:0;}
   return Action.WAIT;
  }
  if(f.hpPotion&&f.hp<hpThreshold&&t-lastHp>=3000){lastHp=t;return Action.HP_POTION;}
  if(f.mpPotion&&f.mp<mpThreshold&&t-lastMp>=3000){lastMp=t;return Action.MP_POTION;}
  if(t<retryUntil)return Action.WAIT;
  if(f.targetHp){targetAt=-1;failedTargets=0;lost=0;lastMove=-1;lootUntil=0;if(!fighting){fighting=true;attackSince=t;}
   if(t-attackSince>=attackLimit){fighting=false;attackSince=-1;retryUntil=t+1500;return Action.RECOVER;}
   if(cloakEnabled&&f.nearby>=2&&f.nearby<=cloakMax&&t-lastCloak>=cloakInterval){lastCloak=t;return Action.CLOAK;}
   return Action.ATTACK;
  }
  if(f.loot&&t<lootUntil)return Action.LOOT;
  if(f.skill&&t-lastSkill>=skillInterval){lastSkill=t;return Action.SKILL;}
  if(targetAt>=0){if(t-targetAt<1400)return Action.WAIT;targetAt=-1;if(++failedTargets>=3){failedTargets=0;return Action.RECOVER;}}
  if(f.mobVisible){targetAt=t;lastMove=-1;return Action.TARGET;}
  if(lastMove<0||f.moved)lastMove=t;
  if(t-lastMove>=stuckLimit){lastMove=t;return Action.RECOVER;}
  return Action.SEARCH;
 }
}
