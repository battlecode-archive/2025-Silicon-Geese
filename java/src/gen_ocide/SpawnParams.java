package gen_ocide;

import battlecode.common.UnitType;

//creates an interface for a list of units so you can pull from it easy and stuff
public class SpawnParams {
    public UnitType[] units;
    public int size;

    SpawnParams(UnitType[] _units){
        this.units = _units;
        size = _units.length; //this would prob save some bytecode
    }

}
