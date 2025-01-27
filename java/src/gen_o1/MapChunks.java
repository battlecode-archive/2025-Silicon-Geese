package gen_o1;

import battlecode.common.Clock;
import battlecode.common.RobotController;

/** The 5x5 chunk memory thingy */
public class MapChunks {

    public static StringBuilder testing = new StringBuilder(4);

    public static void init(RobotController rc) {

    }

    public static void test() {
        if (testing.length() < 8) {
            System.out.println("B4 BYTECODE USE: " + Clock.getBytecodeNum());
            // int byteCodeNum = Clock.getBytecodeNum();
            testing.append((char) 4);
            System.out.println("usage (+cast): " + (Clock.getBytecodeNum()));
            // byteCodeNum = Clock.getBytecodeNum();
            testing.append('g');
            System.out.println("usage (#2): " + (Clock.getBytecodeNum()));
            int a = testing.indexOf("q");
            System.out.println("usage (#3): " + (Clock.getBytecodeNum()));
        }
    }
}
