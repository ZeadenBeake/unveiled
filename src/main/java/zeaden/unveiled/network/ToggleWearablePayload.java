package zeaden.unveiled.network;

import zeaden.unveiled.UnveiledMod;
import zeaden.unveiled.item.HeadlampItem;
import zeaden.unveiled.item.NightVisionGogglesItem;
import zeaden.unveiled.item.PoweredItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: a wearable's toggle key was pressed. The server owns the on/off state and the battery, so the key
 * only asks.
 */
public record ToggleWearablePayload(Wearable wearable) implements CustomPacketPayload {
    public enum Wearable {
        HEADLAMP,
        NIGHT_VISION
    }

    public static final Type<ToggleWearablePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(UnveiledMod.MOD_ID, "toggle_wearable"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleWearablePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> Wearable.values()[i], Wearable::ordinal), ToggleWearablePayload::wearable,
            ToggleWearablePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, ToggleWearablePayload::handle);
    }

    private static void handle(ToggleWearablePayload payload, IPayloadContext ctx) {
        Player player = ctx.player();
        ItemStack worn = switch (payload.wearable) {
            case HEADLAMP -> HeadlampItem.findWorn(player);
            case NIGHT_VISION -> NightVisionGogglesItem.findWorn(player);
        };
        if (!worn.isEmpty()) {
            PoweredItem.toggle(player.level(), player, worn);
        }
    }
}
