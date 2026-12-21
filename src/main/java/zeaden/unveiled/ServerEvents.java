package zeaden.unveiled;

import zeaden.unveiled.energy.FlashlightEnergy;
import zeaden.unveiled.item.FlashlightItem;
import zeaden.unveiled.item.HeadlampItem;
import zeaden.unveiled.item.NightVisionGogglesItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server-side power drain. Runs on both dedicated and integrated servers. */
@EventBusSubscriber(modid = UnveiledMod.MOD_ID)
public final class ServerEvents {
    /**
     * Energy is billed in chunks rather than every tick: every change to the stack's components has to be synced to
     * the owner and to everyone watching them, and a lit flashlight, headlamp or pair of goggles would otherwise resend its stack 20 times a second.
     */
    private static final int DRAIN_INTERVAL_TICKS = 10;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % DRAIN_INTERVAL_TICKS != 0
                || player.getAbilities().instabuild) {
            return;
        }
        InteractionHand hand = FlashlightItem.getEmittingHand(player);
        if (hand != null) {
            drain(player, player.getItemInHand(hand), UnveiledConfig.energyPerTick());
        }
        ItemStack headlamp = HeadlampItem.getEmitting(player);
        if (!headlamp.isEmpty()) {
            drain(player, headlamp, UnveiledConfig.headlampEnergyPerTick());
        }
        ItemStack goggles = NightVisionGogglesItem.getActive(player);
        if (!goggles.isEmpty()) {
            drain(player, goggles, UnveiledConfig.nightVisionEnergyPerTick());
        }
    }

    private static void drain(ServerPlayer player, ItemStack stack, int perTick) {
        int wanted = perTick * DRAIN_INTERVAL_TICKS;
        int got = FlashlightEnergy.drain(stack, wanted);
        if (got < wanted || FlashlightEnergy.stored(stack) <= 0) {
            stack.set(ModComponents.ACTIVE.get(), false);
            player.level().playSound(null, player.blockPosition(), SoundEvents.COMPARATOR_CLICK,
                    SoundSource.PLAYERS, 0.6f, 0.4f);
        }
    }

    private ServerEvents() {
    }
}
