package gen_o1;

import battlecode.common.*;

//creates an interface for a list of towers so you can pull from it easy and stuff
public class TowerParams {
    public GenericTowerType[] towers;
    public int size;

    TowerParams(GenericTowerType[] _towers){
        this.towers = _towers;
        size = _towers.length; //this would prob save some bytecode
    }

}
