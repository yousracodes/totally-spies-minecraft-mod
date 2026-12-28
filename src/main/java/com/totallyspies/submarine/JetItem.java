package com.totallyspies.submarine;

import com.totallyspies.submarine.math.SubFrame;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** Parks the jet broadside in front of the player, with the boarding steps ending at the clicked spot. */
public class JetItem extends SubmarineItem {
    /** Foot of the boarding steps in the jet's local frame. */
    private static final double STEPS_X = 5.6, STEPS_Z = -1.5;
    /** On uneven ground the jet is dropped from up to this high and settles by itself. */
    private static final double MAX_LIFT = 3.0;

    public JetItem(Properties props) { super(props); }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(com.totallyspies.submarine.client.JetItemRenderer.clientExtension());
    }

    @Override
    protected SubmarineEntity createHull(Level level) { return SubmarineRegistry.JET.get().create(level); }

    @Override
    protected void positionHull(SubmarineEntity hull, Vec3 at, float yaw, double yawRad, double waterY) {
        float heading = yaw - 90.0F;   // nose to the player's left, so the door side faces them
        double y = Double.isNaN(waterY) ? at.y : waterY + 0.1;
        SubFrame origin = new SubFrame(0, 0, 0, heading);
        double x = at.x - origin.worldX(STEPS_X, STEPS_Z), z = at.z - origin.worldZ(STEPS_X, STEPS_Z);
        for (double lift = 0; lift <= MAX_LIFT; lift += 0.5) {
            hull.moveTo(x, y + lift, z, heading, 0);
            hull.setYRot(heading);
            if (!hull.blocked(hull.frame())) return;
        }
    }

    /** The exact hull test is enough; the jet's bounding box includes the wings. */
    @Override
    protected AABB placementBox(SubmarineEntity hull) {
        return new AABB(hull.position(), hull.position()).move(0, 3, 0).inflate(1.0);
    }
}
