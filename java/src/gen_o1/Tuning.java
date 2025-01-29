package gen_o1;

import battlecode.common.*;
import java.util.Random;

public class Tuning {

    /* write based on:
        MapSize Global.mapSizeCategory, int Global.numTowers, int Global.roundNumber, int Global.chipCount

        u can write presets for spawning and stuff in global then use it here
    */
    public static SpawnParams getRobotSpawnDistribution(){
        if(8 < Global.roundNumber && Global.roundNumber < 60) return Global.startGameSpawning;
        if(Global.roundNumber > 300) return Global.endGameSpawning;
        return Global.defaultSpawning;
    }

    public static TowerParams getTowerSpawnDistribution(){
        return Global.towerSpawning;
    }

    public static void setBehavior(RobotController rc){
        double rand = Math.random();
        UnitType type = rc.getType();

        if(type == UnitType.SOLDIER){
            if(rand > 0.7 && Global.roundNumber < 100){
                Global.behavior = RobotBehavior.KAMIKAZE;
            } else if(rand > 0.4 && Global.roundNumber < 200){
                Global.behavior = RobotBehavior.KAMIKAZE;
            } else {
                Global.behavior = RobotBehavior.NORMAL;
            }
            Global.behaviorExpires = Global.roundNumber + 100;
        }
    }
}
