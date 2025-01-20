package gen_17;

import battlecode.common.MapLocation;

public class FastSet {
    public StringBuilder set;

    public FastSet() {
        this.set = new StringBuilder();
    }
    public FastSet(int initialCapacity) {
        this.set = new StringBuilder(initialCapacity);
    }

    public boolean addLocation(MapLocation tile) {
        return _add(encodeTile(tile));
    }
    public boolean containsLocation(MapLocation tile) {
        return _contains(encodeTile(tile));
    }
    public boolean removeLocation(MapLocation tile) {
        return _remove(encodeTile(tile));
    }
    public MapLocation indexLocation(int index){
        return new MapLocation(set.charAt(index)>>6, set.charAt(index)&0b111111);
    }


    public boolean addLocationAndAge(MapLocation tile, int birthRound) {
        return _add(encodeTileAndAge(tile, birthRound));
    }
    public boolean containsLocationAndAge(MapLocation tile, int birthRound) {
        return _contains(encodeTileAndAge(tile, birthRound));
    }
    public boolean removeLocationAndAge(MapLocation tile, int birthRound) {
        return _remove(encodeTileAndAge(tile, birthRound));
    }

    public boolean addInt(int num) {
        return _add((char) num);
    }
    public boolean containsInt(int num) {
        return _contains((char) num);
    }
    public boolean removeInt(int num) {
        return _remove((char) num);
    }

    public void clear() {
        this.set = new StringBuilder();
    }
    public boolean _add(char encoded) {
        String asStr = String.valueOf(encoded);
        if (set.indexOf(asStr) == -1) {
            set.append(asStr);
            return true;
        }
        return false;
    }
    public boolean _contains(char encoded) {
        return set.indexOf(String.valueOf(encoded)) != -1;
    }
    public boolean _remove(char encoded) {
        int index = set.indexOf(String.valueOf(encoded));
        if (index < 0) return false;
        set.deleteCharAt(index);
        return true;
    }

    public char encodeTile(MapLocation tile) {
        return (char) ((tile.x << 6) | (tile.y));
    }

    public char encodeTileAndAge(MapLocation tile, int birthRound) {
        return (char) ((tile.x << 17) | (tile.y << 11) | birthRound);
    }
}