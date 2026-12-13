package io.github.arkosammy12.jemu.app.system.nes;

import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import io.github.arkosammy12.jemu.frontend.util.PanelSettingsMenu;

public class NESPanelSettings extends PanelSettingsMenu {

    public NESPanelSettings(NESManager nesManager, EventPublisher eventPublisher) {
        super(eventPublisher);
        this.setName("NES");

        this.addHeader("General");
        this.addEnumSetting("Use Database", nesManager.getEmulationSettings().getUseDatabaseSetting(), NESManager.UseDatabaseSettingChangedEvent.class, null, NESManager.UseDatabaseSettingChangedEvent::new);
    }

}
