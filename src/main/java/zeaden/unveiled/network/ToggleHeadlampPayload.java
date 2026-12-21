package zeaden.unveiled.network;

import zeaden.unveiled.UnveiledMod;
import zeaden.unveiled.item.HeadlampItem;
import zeaden.unveiled.item.PoweredLightItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Client to server: the headlamp keybind was pressed. The server owns the on/off state and the battery. */
public record ToggleHeadlampPayload() implements CustomPacketPayload {
    public static final ToggleHeadlampPayload INSTANCE = new ToggleHeadlampPayload();
    public static final Type<ToggleHeadlampPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(UnveiledMod.MOD_ID, "toggle_headlamp"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleHeadlampPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, ToggleHeadlampPayload::handle);
    }

    private static void handle(ToggleHeadlampPayload payload, IPayloadContext ctx) {
        Player player = ctx.player();
        ItemStack worn = player.getItemBySlot(EquipmentSlot.HEAD);
        if (worn.getItem() instanceof HeadlampItem) {
            PoweredLightItem.toggle(player.level(), player, worn);
        }
    }
}
