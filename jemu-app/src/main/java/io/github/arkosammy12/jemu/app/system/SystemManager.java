package io.github.arkosammy12.jemu.app.system;

import io.github.arkosammy12.jemu.app.Jemu;
import io.github.arkosammy12.jemu.app.util.KeyActionMap;
import io.github.arkosammy12.jemu.core.common.SystemController;
import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.gui.system.SystemDescriptor;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import io.github.arkosammy12.jemu.frontend.util.KeyAction;
import io.github.arkosammy12.jemu.frontend.util.MenuBarSettingsMenu;
import io.github.arkosammy12.jemu.frontend.util.PanelSettingsMenu;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public abstract class SystemManager implements SystemDescriptor {

    protected final Jemu jemu;
    protected final SystemRegistry systemRegistry;
    protected final KeyActionMap<SystemController.Action> keyActionMap = new KeyActionMap<>();

    @Nullable
    private volatile MenuBarSettingsMenu menuBarSettings;

    @Nullable
    private volatile PanelSettingsMenu panelSettingsMenu;

    public SystemManager(Jemu jemu, SystemRegistry systemRegistry) {
        this.jemu = jemu;
        this.systemRegistry = systemRegistry;
    }

    public SystemRegistry getSystemRegistry() {
        return this.systemRegistry;
    }

    public final Optional<? extends MenuBarSettingsMenu> getMenuBarSettings() {
        return Optional.ofNullable(this.menuBarSettings);
    }

    public final Optional<? extends PanelSettingsMenu> getPanelSettings() {
        return Optional.ofNullable(this.panelSettingsMenu);
    }

    public Optional<List<SystemController.Action>> getActionsForKey(KeyAction keyAction) {
        return this.keyActionMap.get(keyAction);
    }

    public Optional<Map.Entry<KeyAction, List<SystemController.Action>>> getMappingsForKey(KeyAction keyAction) {
        return this.keyActionMap.getMapping(keyAction);
    }

    @Override
    public final Optional<? extends JMenu> createMenuSettings(EventPublisher eventPublisher) {
        return this.createMenuBarSettingsMenu(eventPublisher).map(menuBarSettings -> this.menuBarSettings = menuBarSettings);
    }

    @Override
    public final Optional<? extends JPanel> createPanelSettings(EventPublisher eventPublisher) {
        return this.createPanelSettingsMenu(eventPublisher).map(panelSettingsMenu -> this.panelSettingsMenu = panelSettingsMenu);
    }

    public abstract SystemAdapter createSystem(boolean detectedAutomatically) throws Exception;

    protected Optional<? extends MenuBarSettingsMenu> createMenuBarSettingsMenu(EventPublisher eventPublisher) {
        return Optional.empty();
    }

    protected Optional<? extends PanelSettingsMenu> createPanelSettingsMenu(EventPublisher eventPublisher) {
        return Optional.empty();
    }

    public Optional<? extends SystemSettings> getSystemSettings() {
        return Optional.empty();
    }

    public abstract boolean manages(SystemAdapter systemAdapter);

    public void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent) {
        this.getMenuBarSettings().ifPresent(menuBarSettings -> menuBarSettings.onEvent(coreSettingChangedEvent));
        this.getPanelSettings().ifPresent(panelSettings -> panelSettings.onEvent(coreSettingChangedEvent));
        this.getSystemSettings().ifPresent(systemSettings -> systemSettings.onCoreSettingChangedEvent(coreSettingChangedEvent));
    }

    public static byte @Nullable [] loadFromResources(Class<?> clazz, String path) throws Exception {
        try (InputStream in = clazz.getResourceAsStream(path)) {
            if (in == null) {
                return null;
            } else {
                return in.readAllBytes();
            }
        }
    }

    public static String getSha1Hash(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
    }

}