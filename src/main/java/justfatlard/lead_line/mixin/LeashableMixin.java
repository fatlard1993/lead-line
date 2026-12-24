package justfatlard.lead_line.mixin;

import justfatlard.lead_line.LongLeads;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Predicate;

/** Where the game's own leash rules assume a lead is short, a long one is let through: see {@link LongLeads}. */
@Mixin(Leashable.class)
public interface LeashableMixin {
	@Inject(method = "leashableInArea(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;Ljava/util/function/Predicate;)Ljava/util/List;",
		at = @At("RETURN"), cancellable = true)
	private static void leadLine$findLongLeads(Level level, Vec3 center, Predicate<Leashable> test, CallbackInfoReturnable<List<Leashable>> cir) {
		if (level instanceof ServerLevel server) cir.setReturnValue(LongLeads.withFar(server, center, test, cir.getReturnValue()));
	}

	@Inject(method = "tickLeash", at = @At("HEAD"), cancellable = true)
	private static void leadLine$waitForFarPost(ServerLevel level, Entity entity, CallbackInfo ci) {
		if (entity instanceof CopperGolem golem && LongLeads.awaitsPost(level, golem)) ci.cancel();
	}
}
