package gen_o1;

import battlecode.common.*;
import java.util.Random;

public class Tuning {

    /* write based on:
        MapSize Global.mapSizeCategory, int Global.numTowers, int Global.roundNumber, int Global.chipCount

        u can write presets for spawning and stuff in global then use it here
    */
    public static SpawnParams getRobotSpawnDistribution(){
        if(8 < Global.startingRoundNumber && Global.startingRoundNumber < 60) return Global.startGameSpawning;
        if(Global.startingRoundNumber > 300) return Global.endGameSpawning;
        return Global.defaultSpawning;
    }

    public static TowerParams getTowerSpawnDistribution(){
        return Global.towerSpawning;
    }

    public static void setBehavior(RobotController rc){
        double rand = Math.random();
        UnitType type = rc.getType();

        if(type == UnitType.SOLDIER){
            if(rand > 0.8 && Global.roundNumber > 100){
                Global.behavior = RobotBehavior.KAMIKAZE;
            }
            if(rand > 0.1 && Global.roundNumber > 300){
                Global.behavior = RobotBehavior.KAMIKAZE;
            }
            Global.behaviorExpires = Global.roundNumber + 500;
        }
    }
}
