package network.vonix.cityestates.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import network.vonix.cityestates.network.SignLeasePacket;

public class LeaseScreen extends Screen {
    private final String propertyId;
    private final String displayName;
    private final String description;
    private final long rentPerPeriodCents;

    public LeaseScreen(String propertyId, String displayName, String description, long rentPerPeriodCents) {
        super(Component.literal("Sign Lease"));
        this.propertyId = propertyId;
        this.displayName = displayName;
        this.description = description;
        this.rentPerPeriodCents = rentPerPeriodCents;
    }

    @Override
    protected void init() {
        super.init();
        
        int buttonWidth = 120;
        int buttonHeight = 20;
        
        this.addRenderableWidget(Button.builder(Component.literal("Sign Lease"), button -> {
            PacketDistributor.sendToServer(new SignLeasePacket(propertyId));
            this.onClose();
        }).bounds(this.width / 2 - buttonWidth / 2, this.height / 2 + 30, buttonWidth, buttonHeight).build());
        
        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> {
            this.onClose();
        }).bounds(this.width / 2 - buttonWidth / 2, this.height / 2 + 55, buttonWidth, buttonHeight).build());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        
        guiGraphics.drawCenteredString(this.font, "=== " + this.displayName + " ===", this.width / 2, this.height / 2 - 50, 0xFFFFFF);
        guiGraphics.drawCenteredString(this.font, this.description, this.width / 2, this.height / 2 - 30, 0xAAAAAA);
        
        String rentText = String.format("Rent: $%.2f/period", this.rentPerPeriodCents / 100.0);
        guiGraphics.drawCenteredString(this.font, rentText, this.width / 2, this.height / 2 - 10, 0x55FF55);
    }
    
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
