package io.github.arkosammy12.jemu.app.system.spaceinvaders;

import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import io.github.arkosammy12.jemu.frontend.util.PanelSettingsMenu;
import io.github.arkosammy12.jemu.frontend.util.settings.PathUISetting;

public class SpaceInvadersPanelSettings extends PanelSettingsMenu {

    public SpaceInvadersPanelSettings(SpaceInvadersManager spaceInvadersManager, EventPublisher eventPublisher) {
        super(eventPublisher);

        this.addHeader("DIP switches");
        this.addEnumSetting("Extra ships", spaceInvadersManager.getEmulationSettings().getExtraShips(), SpaceInvadersManager.ExtraShipsSettingChangedEvent.class, null, SpaceInvadersManager.ExtraShipsSettingChangedEvent::new);
        this.addEnumSetting("Difficulty", spaceInvadersManager.getEmulationSettings().getDifficulty(), SpaceInvadersManager.DifficultySettingChangedEvent.class, null, SpaceInvadersManager.DifficultySettingChangedEvent::new);
        this.addBooleanSetting("Hide coin info", spaceInvadersManager.getEmulationSettings().hideCoinInfo(), SpaceInvadersManager.HideCoinInfoSettingChangedEvent.class, null, SpaceInvadersManager.HideCoinInfoSettingChangedEvent::new);
        this.addEmptyLine();

        this.addHeader("Firmware");
        this.addPathSetting(PathUISetting.PathSelectionMode.FILES_ONLY, "ROM H ($0000 - $07FF) (2 KB): ", spaceInvadersManager.getEmulationSettings().getROMHPath().orElse(null), SpaceInvadersManager.ROMHPathSettingChangedEvent.class, null, SpaceInvadersManager.ROMHPathSettingChangedEvent::new);
        this.addPathSetting(PathUISetting.PathSelectionMode.FILES_ONLY, "ROM G ($0800 - $0FFF) (2 KB): ", spaceInvadersManager.getEmulationSettings().getROMGPath().orElse(null), SpaceInvadersManager.ROMGPathSettingChangedEvent.class, null, SpaceInvadersManager.ROMGPathSettingChangedEvent::new);
        this.addPathSetting(PathUISetting.PathSelectionMode.FILES_ONLY, "ROM F ($1000 - $17FF) (2 KB): ", spaceInvadersManager.getEmulationSettings().getROMFPath().orElse(null), SpaceInvadersManager.ROMFPathSettingChangedEvent.class, null, SpaceInvadersManager.ROMFPathSettingChangedEvent::new);
        this.addPathSetting(PathUISetting.PathSelectionMode.FILES_ONLY, "ROM E ($1800 - $1FFF) (2 KB): ", spaceInvadersManager.getEmulationSettings().getROMEPath().orElse(null), SpaceInvadersManager.ROMEPathSettingChangedEvent.class, null, SpaceInvadersManager.ROMEPathSettingChangedEvent::new);
    }

}
