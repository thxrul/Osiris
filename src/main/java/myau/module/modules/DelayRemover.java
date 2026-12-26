package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.LeftClickMouseEvent;
import myau.events.RightClickMouseEvent;
import myau.events.TickEvent;
import myau.mixin.IAccessorMinecraft;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import net.minecraft.client.Minecraft;

public class DelayRemover extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public final BooleanProperty leftClick = new BooleanProperty("Left Click", true);
    public final BooleanProperty rightClick = new BooleanProperty("Right Click", true);

    public DelayRemover() {
        super("DelayRemover", false, false, "Removes both left-click hit delay and right-click use delay.");
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null) {
            return;
        }
        if (event.getType() != EventType.PRE && event.getType() != EventType.POST) {
            return;
        }
        if (this.leftClick.getValue()) {
            ((IAccessorMinecraft) mc).setLeftClickCounter(0);
        }
        if (this.rightClick.getValue()) {
            ((IAccessorMinecraft) mc).setRightClickDelayTimer(0);
        }
    }

    @EventTarget
    public void onLeftClick(LeftClickMouseEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || !this.leftClick.getValue()) {
            return;
        }
        ((IAccessorMinecraft) mc).setLeftClickCounter(0);
    }

    @EventTarget
    public void onRightClick(RightClickMouseEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || !this.rightClick.getValue()) {
            return;
        }
        ((IAccessorMinecraft) mc).setRightClickDelayTimer(0);
    }
}
