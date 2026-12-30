package io.github.arkosammy12.jemu.app.system.gameboy;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.app.system.SystemSettings;
import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.ui.ResetSettingsEvent;
import io.github.arkosammy12.jemu.frontend.util.DisplayNamerProvider;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

public class GameBoySettings implements SystemSettings {

    @SerializedName("prefer_gameboy_color")
    private volatile boolean preferGameBoyColor = false;

    @SerializedName("palette")
    private volatile DMGPalette dmgPalette = DMGPalette.DMG_GREEN;

    @SerializedName("use_builtin_bootrom")
    private volatile boolean useBuiltInBootROM = true;

    @Nullable
    @SerializedName("gameboy_bootrom_path")
    private volatile String gameBoyBootRomPath;

    @Nullable
    @SerializedName("gameboy_color_bootrom_path")
    private volatile String gameBoyColorBootRomPath;

    public boolean preferGameBoyColor() {
        return this.preferGameBoyColor;
    }

    public DMGPalette getDMGPalette() {
        return this.dmgPalette;
    }

    public boolean useBuiltInBootROM() {
        return this.useBuiltInBootROM;
    }

    public Optional<Path> getGameBoyBootROMPath() {
        return Optional.ofNullable(this.gameBoyBootRomPath).map(Paths::get);
    }

    public Optional<Path> getGameBoyColorBootRomPath() {
        return Optional.ofNullable(this.gameBoyColorBootRomPath).map(Paths::get);
    }

    @Override
    public void resetSettings(ResetSettingsEvent resetSettingsEvent) {
        EventPublisher publisher = resetSettingsEvent.getEventPublisher();
        publisher.publishEvent(new GameBoyManager.PreferGameBoyColorSettingChangedEvent(false));
        publisher.publishEvent(new GameBoyManager.DMGPaletteSettingChangedEvent(DMGPalette.DMG_GREEN));
        publisher.publishEvent(new GameBoyManager.UseBuiltInBootRomSettingChangedEvent(true));
        publisher.publishEvent(new GameBoyManager.GameBoyBootRomPathChangedEvent(null));
        publisher.publishEvent(new GameBoyManager.GameBoyColorBootRomPathChangedEvent(null));
    }

    @Override
    public void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent) {
        switch (coreSettingChangedEvent) {
            case GameBoyManager.PreferGameBoyColorSettingChangedEvent(boolean preferGameBoyColor) -> this.preferGameBoyColor = preferGameBoyColor;
            case GameBoyManager.DMGPaletteSettingChangedEvent(GameBoySettings.DMGPalette dmgPalette) -> this.dmgPalette = dmgPalette;
            case GameBoyManager.UseBuiltInBootRomSettingChangedEvent(boolean useBuiltInBootRom) -> this.useBuiltInBootROM = useBuiltInBootRom;
            case GameBoyManager.GameBoyBootRomPathChangedEvent(Path path) -> this.gameBoyBootRomPath = SystemSettings.stringifyPath(path);
            case GameBoyManager.GameBoyColorBootRomPathChangedEvent(Path path) -> this.gameBoyColorBootRomPath = SystemSettings.stringifyPath(path);
            default -> {}
        }
    }

    public enum DMGPalette implements DisplayNamerProvider {
        @SerializedName("gameboy_green")
        DMG_GREEN("Game Boy Green", new int[] {
                0x9BBC0F,
                0x8BAC0F,
                0x306230,
                0x0F380F,
                0x9BBC0F // LCD off color
        }),

        @SerializedName("greyscale")
        GREYSCALE("Greyscale", new int[] {
                0xFFFFFF,
                0xC0C0C0,
                0x404040,
                0x000000,
                0xFFFFFF // LCD off color
        }),

        @SerializedName("sameboy")
        SAMEBOY("SameBoy", new int[] {
                0xC6DE8C,
                0x84A563,
                0x396139,
                0x081810,
                0xD2E6A6 // LCD off color
        })
        ;

        private final String displayName;
        private final int[] rgb;

        DMGPalette(String displayName, int[] rgb8) {
            this.displayName = displayName;
            this.rgb = rgb8;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

        public int getRGB8ForDMGPaletteIndex(int paletteIndex) {
            return this.rgb[paletteIndex];
        }

    }

}
