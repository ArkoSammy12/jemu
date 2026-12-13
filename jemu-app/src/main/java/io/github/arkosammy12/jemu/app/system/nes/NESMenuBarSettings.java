package io.github.arkosammy12.jemu.app.system.nes;

import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import io.github.arkosammy12.jemu.frontend.util.MenuBarSettingsMenu;

public class NESMenuBarSettings extends MenuBarSettingsMenu {

    public NESMenuBarSettings(NESManager nesManager, EventPublisher eventPublisher) {
        super(eventPublisher, "NES");

        this.addEnumSetting("Use Database", nesManager.getEmulationSettings().getUseDatabaseSetting(), NESManager.UseDatabaseSettingChangedEvent.class, null, NESManager.UseDatabaseSettingChangedEvent::new);
    }

}
