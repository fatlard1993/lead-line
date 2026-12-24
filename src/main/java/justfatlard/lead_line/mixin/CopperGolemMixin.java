package justfatlard.lead_line.mixin;

import justfatlard.lead_line.Tethers;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The golem holding one end of a lead from a post or a lead arrow lets it run to {@link Tethers#LONGEST}
 * rather than vanilla's twelve, whatever holds the other end: a hand, so it can measure a build, or a
 * second post, so whatever was measured can be tied off there. Every other golem snaps where vanilla does.
 */
@Mixin(CopperGolem.class)
public abstract class CopperGolemMixin implements Leashable {
	private static final double VANILLA_SNAP = 12.0;

	@Override
	public double leashSnapDistance() {
		CopperGolem self = (CopperGolem) (Object) this;
		return Tethers.isHolder(self) ? Tethers.LONGEST : VANILLA_SNAP;
	}
}
