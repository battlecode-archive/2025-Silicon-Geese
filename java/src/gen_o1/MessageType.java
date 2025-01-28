package gen_o1;

public enum MessageType {
    FRONTIER_INFO(0b00),
    PAINT_TOWER_GOSSIP(0b01),
    INACTIVE_NODES(0b10);

    public static final int NULL_MESSAGE = -1;

    /** The top 2 most significant bytes of the 32bit int that messages are sent as */
    final int msgHeader;

    MessageType(int msgHeader) {
        this.msgHeader = msgHeader;
    }

    /** OR's the first two bits of <code>msg</code> with the specified msgType's header */
    public static int encodeMessageType(int msg, MessageType msgType) {
        return msg | (msgType.msgHeader << 30);
    }

    /** returns a blank message (<code>0</code>) with only the first 2 bits
     *  set to the value that specifies <code>msgType</code> */
    public static int generateBlankMessage(MessageType msgType) {
        return msgType.msgHeader << 30;
    }

    public static MessageType decodeMessageType(int msg) {
        // check first 2 bits
        int msgHeader = (msg & (0b11 << 30)) >>> 30;

        if (msgHeader == FRONTIER_INFO.msgHeader) return FRONTIER_INFO;
        else if (msgHeader == PAINT_TOWER_GOSSIP.msgHeader) return PAINT_TOWER_GOSSIP;
        else if (msgHeader == INACTIVE_NODES.msgHeader) return INACTIVE_NODES;

        // uhhhh
        System.out.println("yo message type no existe: " + msg);
        return INACTIVE_NODES;
    }
}