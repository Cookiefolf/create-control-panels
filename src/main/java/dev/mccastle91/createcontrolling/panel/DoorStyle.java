package dev.mccastle91.createcontrolling.panel;

/** How a cabinet is shut: two leaves that part in the middle, or one, hinged on either side. */
public enum DoorStyle {

    DOUBLE("double"),
    /** One door hinged on the face's left (design x = 0). */
    SINGLE_LEFT("single_left"),
    SINGLE_RIGHT("single_right");

    public static final DoorStyle DEFAULT = DOUBLE;

    private final String id;

    DoorStyle(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static DoorStyle byId(String id) {
        for (DoorStyle style : values())
            if (style.id.equals(id))
                return style;
        return DEFAULT;
    }

    /** The style after this one, round and round: what the wrench and the designer's button step through. */
    public DoorStyle next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
