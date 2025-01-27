package gen_23C;

import battlecode.common.MapLocation;

public class PaintTowerGossip {

    /* This stuff is commented out cuz this msg type is simple enough
    such that we never need to wrap them in objects, we just deal with the ints directly
    public int rawContent;

    /** This field is only set if this PaintTowerLocationMsg wraps an actual message,
     * so only once this msg has actually been sent out.
    public Message rawMessage = null;

    public PaintTowerGossip(int rawContent) {
        this.rawContent = rawContent;
    }
    public PaintTowerGossip(Message rawMessage) {
        this.rawMessage = rawMessage;
        this.rawContent = rawMessage.getBytes();
    }
    */

    public static int generate(MapLocation paintTowerLocation) {

        if (paintTowerLocation.equals(new MapLocation(23, 12))) {
            System.out.println("BUSH");
        }

        int msg = MessageType.generateBlankMessage(MessageType.PAINT_TOWER_GOSSIP) | (paintTowerLocation.x << 6) | (paintTowerLocation.y);

        return msg;
    }

    public static MapLocation decodePaintTowerLocation(int msg) {

        return new MapLocation(
                (msg & 0b00_000000_000000_000000_111111_000000) >>> 6,
                (msg & 0b00_000000_000000_000000_000000_111111)
        );
    }
}