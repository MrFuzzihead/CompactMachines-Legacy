package org.dave.CompactMachines.reference;

public final class Names {

    public static final class Items {

        public static final String PSD = "psd";
        public static final String SHRINKER = "shrinker";
        public static final String ENLARGER = "enlarger";
        public static final String QUANTUMENTANGLER = "quantumentangler";
        public static final String TUNNELTOOL = "tunneltool";
        public static final String REDSTONETUNNELTOOL = "redstonetunneltool";
    }

    public static final class Blocks {

        public static final String MACHINE = "machine";
        public static final String TUNNEL = "tunnel";
        public static final String REDSTONE_TUNNEL = "redstonetunnel";

        public static final String INNERWALL = "innerwall";
        public static final String INNERWALL_DECORATIVE = "innerwalldecor";
        public static final String INNERWALL_CREATIVE = "innerwallcreative";

        public static final String RESIZINGCUBE = "resizingcube";
    }

    public static final class NBT {

        public static final String DIRECTION = "teDirection";
        public static final String STATE = "teState";
        public static final String CUSTOM_NAME = "CustomName";
        public static final String OWNER = "owner";

        public static final String OWNER_UUID_MOST_SIG = "OwnerUUIDmost";
        public static final String OWNER_UUID_LEAST_SIG = "OwnerUUIDleast";

        public static final String UUID_MOST_SIG = "UUIDmost";
        public static final String UUID_LEAST_SIG = "UUIDleast";

    }

    public static final class Containers {

        public static final String VANILLA_INVENTORY = "container.inventory";
        public static final String MACHINE = "container.cm:" + Blocks.MACHINE;
        public static final String TUNNEL = "container.cm:" + Blocks.TUNNEL;
    }
}
