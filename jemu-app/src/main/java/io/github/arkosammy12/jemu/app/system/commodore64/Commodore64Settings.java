package io.github.arkosammy12.jemu.app.system.commodore64;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.app.system.SystemSettings;
import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.ui.ResetSettingsEvent;
import io.github.arkosammy12.jemu.frontend.util.DisplayNamerProvider;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

public class Commodore64Settings implements SystemSettings {

    @SerializedName("vicii-palette")
    private volatile VICIIPalette viciiPalette = VICIIPalette.PC64;

    @SerializedName("swap_joysticks")
    private volatile boolean swapJoysticks;

    @Nullable
    @SerializedName("kernal_rom_path")
    private volatile String kernalRomPath;

    @Nullable
    @SerializedName("basic_rom_path")
    private volatile String basicRomPath;

    @Nullable
    @SerializedName("character_rom_path")
    private volatile String characterRomPath;

    @Nullable
    @SerializedName("tape_image_path")
    private volatile String tapeImagePath;

    @SerializedName("connect_datasette")
    private volatile boolean connectDatasette = true;

    @SerializedName("load_t64_to_basic_start")
    private volatile boolean loadT64ToBASICStart;

    public VICIIPalette getVICIIPalette() {
        return this.viciiPalette;
    }

    public boolean getSwapJoysticks() {
        return this.swapJoysticks;
    }

    public Optional<Path> getKernalRomPath() {
        return Optional.ofNullable(this.kernalRomPath).map(Paths::get);
    }

    public Optional<Path> getBasicRomPath() {
        return Optional.ofNullable(this.basicRomPath).map(Paths::get);
    }

    public Optional<Path> getCharacterRomPath() {
        return Optional.ofNullable(this.characterRomPath).map(Paths::get);
    }

    public Optional<Path> getTapeImagePath() {
        return Optional.ofNullable(this.tapeImagePath).map(Paths::get);
    }

    public boolean getConnectDatasette() {
        return this.connectDatasette;
    }

    public boolean getLoadT64toBASICStart() {
        return this.loadT64ToBASICStart;
    }

    @Override
    public void resetSettings(ResetSettingsEvent resetSettingsEvent) {
        EventPublisher publisher = resetSettingsEvent.getEventPublisher();
        publisher.publishEvent(new Commodore64Manager.VICIIPaletteSettingChangedEvent(VICIIPalette.PC64));
        publisher.publishEvent(new Commodore64Manager.SwapJoysticksSettingChangedEvent(false));
        publisher.publishEvent(new Commodore64Manager.KernalRomPathSettingChangedEvent(null));
        publisher.publishEvent(new Commodore64Manager.BasicRomPathSettingChangedEvent(null));
        publisher.publishEvent(new Commodore64Manager.CharacterRomPathSettingChangedEvent(null));
        publisher.publishEvent(new Commodore64Manager.TapeImagePathChangedEvent(null));
        publisher.publishEvent(new Commodore64Manager.ConnectDatasetteSettingChangedEvent(true));
        publisher.publishEvent(new Commodore64Manager.LoadT64ToBASICStartSettingChanged(false));
    }

    @Override
    public void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent) {
        switch (coreSettingChangedEvent) {
            case Commodore64Manager.VICIIPaletteSettingChangedEvent(Commodore64Settings.VICIIPalette viciiPalette) -> this.viciiPalette = viciiPalette;
            case Commodore64Manager.SwapJoysticksSettingChangedEvent(boolean swapJoysticks) -> this.swapJoysticks = swapJoysticks;
            case Commodore64Manager.KernalRomPathSettingChangedEvent(Path path) -> this.kernalRomPath = SystemSettings.stringifyPath(path);
            case Commodore64Manager.BasicRomPathSettingChangedEvent(Path path) -> this.basicRomPath = SystemSettings.stringifyPath(path);
            case Commodore64Manager.CharacterRomPathSettingChangedEvent(Path path) -> this.characterRomPath = SystemSettings.stringifyPath(path);
            case Commodore64Manager.TapeImagePathChangedEvent(Path path) -> this.tapeImagePath = SystemSettings.stringifyPath(path);
            case Commodore64Manager.ConnectDatasetteSettingChangedEvent(boolean connectDatasette) -> this.connectDatasette = connectDatasette;
            case Commodore64Manager.LoadT64ToBASICStartSettingChanged(boolean loadT64ToBASICStart) -> this.loadT64ToBASICStart = loadT64ToBASICStart;
            default -> {}
        }
    }

    public enum VICIIPalette implements DisplayNamerProvider {

        // https://www.godot64.de/german/hpalet.htm
        @SerializedName("godots")
        GODOTS("Godots", new int[] {
                0x000000, 0xFFFFFF, 0x880000, 0xAAFFEE,
                0xCCFFCC, 0x00CC55, 0x0000AA, 0xEEEE77,
                0xDD8855, 0x664400, 0xFF7777, 0x333333,
                0x777777, 0xAAFF66, 0x0088FF, 0xBBBBBB
        }),

        @SerializedName("gulrak")
        GULRAK("Gulrak", new int[] {
                0x000000, 0xFFFFFF, 0x753B2F, 0x73AEBE,
                0x784193, 0x619A47, 0x392C85, 0xC2D073,
                0x7B5629, 0x4D4000, 0xA76B5D, 0x4A4A4A,
                0x707070, 0xA1D988, 0x7062C0, 0x989898
        }),

        // http://www.pepto.de/projects/colorvic/
        @SerializedName("colodore")
        COLODORE("Colodore", new int[] {
                0x000000, 0xFFFFFF, 0x68372B, 0x70A4B2,
                0x6F3D86, 0x588D43, 0x352879, 0xB8C76F,
                0x6F4F25, 0x433900, 0x9A6759, 0x444444,
                0x6C6C6C, 0x9AD284, 0x6C5EB5, 0x959595
        }),

        @SerializedName("pc64")
        PC64("PC64", new int[] {
                0x202020, 0xFFFFFF, 0xB62020, 0x71FFFF,
                0xB620B6, 0x20B620, 0x2020B6, 0xFFFF20,
                0xB67120, 0x914420, 0xFF7171, 0x717171,
                0x919191, 0x71FF71, 0x7171FF, 0xB6B6B6
        }),


        @SerializedName("pc64_true_black")
        PC64_TRUE_BLACK("PC64 (True black)", new int[] {
                0x000000, 0xFFFFFF, 0xB62020, 0x71FFFF,
                0xB620B6, 0x20B620, 0x2020B6, 0xFFFF20,
                0xB67120, 0x914420, 0xFF7171, 0x717171,
                0x919191, 0x71FF71, 0x7171FF, 0xB6B6B6
        })
        ;

        private final String displayName;
        private final int[] rgb8;

        VICIIPalette(String displayName, int[] rgb8) {
            this.displayName = displayName;
            this.rgb8 = rgb8;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

        public int getRGB8ForPaletteIndex(int paletteIndex) {
            return this.rgb8[paletteIndex];
        }

    }

}
