package io.github.arkosammy12.jemu.app.system.spaceinvaders;

import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import io.github.arkosammy12.jemu.frontend.util.MenuBarSettingsMenu;

public class SpaceInvadersMenuBarSettings extends MenuBarSettingsMenu {

    public SpaceInvadersMenuBarSettings(SpaceInvadersManager spaceInvadersManager, EventPublisher eventPublisher) {
        super(eventPublisher, "Space Invaders");

        MenuBarSettingsMenu dipSwitchesMenu = this.addMenu("DIP switches");
        dipSwitchesMenu.addEnumSetting("Extra ships", spaceInvadersManager.getEmulationSettings().getExtraShips(), SpaceInvadersManager.ExtraShipsSettingChangedEvent.class, null, SpaceInvadersManager.ExtraShipsSettingChangedEvent::new);
        dipSwitchesMenu.addEnumSetting("Difficulty", spaceInvadersManager.getEmulationSettings().getDifficulty(), SpaceInvadersManager.DifficultySettingChangedEvent.class, null, SpaceInvadersManager.DifficultySettingChangedEvent::new);
        dipSwitchesMenu.addBooleanSetting("Hide coin info", spaceInvadersManager.getEmulationSettings().hideCoinInfo(), SpaceInvadersManager.HideCoinInfoSettingChangedEvent.class, null, SpaceInvadersManager.HideCoinInfoSettingChangedEvent::new);
    }

}
