package myau.module.modules;

import io.netty.buffer.Unpooled;
import myau.event.EventTarget;
import myau.events.PacketEvent;
import myau.mixin.IAccessorC17PacketCustomPayload;
import myau.module.Module;
import myau.property.properties.ModeProperty;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;

public class ClientSpoofer extends Module {
    private static final String BRAND_CHANNEL = "MC|Brand";
    private static final String[] MODES = new String[]{
            "Vanilla", "Lunar", "Badlion"
    };
    private static final String[] BRAND_VALUES = new String[]{
            "vanilla", "lunarclient", "badlion"
    };

    public final ModeProperty mode = new ModeProperty("Mode", 0, MODES);

    public ClientSpoofer() {
        super("ClientSpoofer", false);
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (!isEnabled() || !(event.getPacket() instanceof C17PacketCustomPayload)) return;

        C17PacketCustomPayload packet = (C17PacketCustomPayload) event.getPacket();
        if (BRAND_CHANNEL.equals(packet.getChannelName())) {
            ((IAccessorC17PacketCustomPayload) packet).setData(createBrandBuffer(getBrand()));
        }
    }

    private PacketBuffer createBrandBuffer(String brand) {
        return new PacketBuffer(Unpooled.buffer()).writeString(brand);
    }

    private String getBrand() {
        int index = mode.getValue();
        return index >= 0 && index < BRAND_VALUES.length ? BRAND_VALUES[index] : BRAND_VALUES[0];
    }

    @Override
    public String[] getSuffix() {
        return new String[]{mode.getModeString()};
    }
}