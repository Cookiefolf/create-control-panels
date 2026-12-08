package dev.mccastle91.createcontrolling.panel;

/**
 * The two cabinets: a console that is always flat, sits at the bottom of a
 * recess and is shut behind doors. All in px of a 16 px block, measured out
 * from the surface the cabinet hangs on (model y, see {@link ConsoleOrientation}).
 *
 * The recess is the same in both, and no deeper than it has to be: under the
 * shut doors there is room for the tallest part (a nixie tube, 3.5 px) and
 * nothing more. A guarded switch's lid stands taller than that when open, so
 * shutting the doors shuts the lids (see {@code PanelBlock.setDoors}).
 */
public enum CabinetKind {

    /** Half a block deep: it stands on the wall. */
    SURFACE(8f),
    /** A whole block deep: it takes the place of a block of the wall. */
    EMBEDDED(16f);

    /** Width of the wall around the recess, px: the frame of an ordinary console's face, raised. */
    public static final float RIM = 1f;
    public static final float DOOR_THICKNESS = 1f;
    /** How far the doors' outer face sits below the front of the cabinet, px. */
    public static final float DOOR_INSET = 0.5f;
    /** Room between the plate and the underside of the shut doors, px: the tallest part's height. */
    public static final float CLEARANCE = 3.5f;

    private final float plateHeight;
    private final float frontHeight;

    CabinetKind(float frontHeight) {
        this.plateHeight = frontHeight - CLEARANCE - DOOR_THICKNESS - DOOR_INSET;
        this.frontHeight = frontHeight;
    }

    /** Height of the face plate, px. */
    public float plateHeight() {
        return plateHeight;
    }

    /** Height of the cabinet's front, where the rim ends and the doors close, px. */
    public float frontHeight() {
        return frontHeight;
    }

    /** The console inside: flat, at the plate's height. Everything on the face is placed through this. */
    public ConsoleShape shape() {
        return new ConsoleShape(0f, plateHeight, false);
    }

    /** The cabinet as a box, doors shut. */
    public ConsoleShape bodyShape() {
        return new ConsoleShape(0f, frontHeight, false);
    }

    /** Top of the rim above the plate, px. */
    public float rimLift() {
        return frontHeight - plateHeight;
    }

    /** Outer face of the closed doors above the plate, px. */
    public float doorLift() {
        return rimLift() - DOOR_INSET;
    }
}
