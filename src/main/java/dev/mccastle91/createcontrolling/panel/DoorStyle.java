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

    /**
     * Whether a cabinet shut this way joins the one a step along the face
     * ({@code across} is the step along design x: 1 to the right, -1 to the
     * left, 0 for straight above or below, and the same for diagonals).
     *
     * Above and below, only like joins like: the doors then line up as one
     * tall door. Side by side, only two single doors hinged on their outer
     * sides join: together they are one wide pair that parts in the middle.
     * So a door always has its own side of the rim to hang on.
     */
    public boolean joins(DoorStyle other, int across) {
        if (across == 0)
            return this == other;
        return across > 0 ? this == SINGLE_LEFT && other == SINGLE_RIGHT : this == SINGLE_RIGHT && other == SINGLE_LEFT;
    }

    /** The style after this one, round and round: what the wrench and the designer's button step through. */
    public DoorStyle next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
