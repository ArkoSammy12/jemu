package io.github.arkosammy12.jemu.app.system.chip8;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.app.system.SystemSettings;
import io.github.arkosammy12.jemu.app.system.chip8.database.Chip8Database;
import io.github.arkosammy12.jemu.core.chip8.Chip8Host;
import io.github.arkosammy12.jemu.core.common.VideoGenerator;
import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.events.ui.ResetSettingsEvent;
import io.github.arkosammy12.jemu.frontend.util.DisplayNamerProvider;
import io.github.arkosammy12.jemu.frontend.util.EventPublisher;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class Chip8Settings implements SystemSettings {

    private volatile transient Chip8Database chip8Database;

    private final transient byte[] persistentFlags = new byte[16];

    @SerializedName("show_used_variant")
    private volatile boolean showUsedVariant = false;

    @SerializedName("show_ipf_metrics")
    private volatile boolean showIpfMetrics = false;

    @SerializedName("setting_source_preference")
    private volatile SettingSourcePreference settingSourcePreference = SettingSourcePreference.PREFER_DATABASE;

    @SerializedName("variant_source")
    private volatile VariantSource variantSource = VariantSource.USE_FROM_DATABASE;

    @SerializedName("color_palette")
    private volatile ColorPaletteSetting colorPaletteSetting = ColorPaletteSetting.UNSPECIFIED;

    @SerializedName("display_orientation")
    private volatile DisplayOrientationSetting displayOrientationSetting = DisplayOrientationSetting.UNSPECIFIED;

    @SerializedName("override_ipf")
    private volatile boolean overrideIpf;

    @SerializedName("ipf")
    private int ipf = 1;

    @SerializedName("do_vf_reset")
    private volatile BooleanQuirkSetting doVFReset = BooleanQuirkSetting.UNSPECIFIED;

    @SerializedName("memory_increment_quirk")
    private volatile MemoryIncrementQuirkSetting memoryIncrementQuirkSetting = MemoryIncrementQuirkSetting.UNSPECIFIED;

    @SerializedName("do_display_wait")
    private volatile BooleanQuirkSetting doDisplayWait = BooleanQuirkSetting.UNSPECIFIED;

    @SerializedName("do_clipping")
    private volatile BooleanQuirkSetting doClipping = BooleanQuirkSetting.UNSPECIFIED;

    @SerializedName("do_shift_vx_in_place")
    private volatile BooleanQuirkSetting doShiftVXInPlace = BooleanQuirkSetting.UNSPECIFIED;

    @SerializedName("do_jump_with_vx")
    private volatile BooleanQuirkSetting doJumpWithVX = BooleanQuirkSetting.UNSPECIFIED;

    Optional<Chip8Database.Entry> getEntryForRom(byte[] rom) {
        if (this.chip8Database == null) {
            this.chip8Database = new Chip8Database();
        }
        if (this.chip8Database == null) {
            return Optional.empty();
        } else {
            return this.chip8Database.getEntryForRom(rom);
        }
    }

    void setPersistentFlag(int index, int value) {
        this.persistentFlags[index] = (byte) value;
    }

    int getPersistentFlag(int index) {
        return (int) this.persistentFlags[index] & 0xFF;
    }

    boolean showUsedVariant() {
        return this.showUsedVariant;
    }

    boolean showIpfMetrics() {
        return this.showIpfMetrics;
    }

    public SettingSourcePreference getSettingSourcePreference() {
        return this.settingSourcePreference;
    }

    public VariantSource getVariantSource() {
        return this.variantSource;
    }

    public Optional<Chip8Host.ColorPalette> getColorPalette() {
        return this.colorPaletteSetting.mapToValue();
    }

    public ColorPaletteSetting getColorPaletteSetting() {
        return this.colorPaletteSetting;
    }

    public Optional<VideoGenerator.DisplayOrientation> getDisplayOrientation() {
        return this.displayOrientationSetting.mapToValue();
    }

    public DisplayOrientationSetting getDisplayOrientationSetting() {
        return this.displayOrientationSetting;
    }

    public boolean getOverrideIpfSetting() {
        return this.overrideIpf;
    }

    public Optional<Integer> getIpf() {
        return this.overrideIpf && this.ipf >= 1 ? Optional.of(this.ipf) : Optional.empty();
    }

    public int getIpfSetting() {
        return this.ipf;
    }

    public Optional<Boolean> getDoVFReset() {
        return this.doVFReset.mapToValue();
    }

    public BooleanQuirkSetting getDoVFResetSetting() {
        return this.doVFReset;
    }

    public Optional<Chip8Host.MemoryIncrementQuirk> getMemoryIncrementQuirk() {
        return this.memoryIncrementQuirkSetting.mapToHost();
    }

    public MemoryIncrementQuirkSetting getMemoryIncrementQuirkSetting() {
        return this.memoryIncrementQuirkSetting;
    }

    public Optional<Boolean> getDoDisplayWait() {
        return this.doDisplayWait.mapToValue();
    }

    public BooleanQuirkSetting getDoDisplayWaitSetting() {
        return this.doDisplayWait;
    }

    public Optional<Boolean> getDoClipping() {
        return this.doClipping.mapToValue();
    }

    public BooleanQuirkSetting getDoClippingSetting() {
        return this.doClipping;
    }

    public Optional<Boolean> getDoShiftVXInPlace() {
        return this.doShiftVXInPlace.mapToValue();
    }

    public BooleanQuirkSetting getDoShiftVXInPlaceSetting() {
        return this.doShiftVXInPlace;
    }

    public Optional<Boolean> getDoJumpWithVX() {
        return this.doJumpWithVX.mapToValue();
    }

    public BooleanQuirkSetting getDoJumpWithVXSetting() {
        return this.doJumpWithVX;
    }

    @Override
    public void resetSettings(ResetSettingsEvent resetSettingsEvent) {
        EventPublisher publisher = resetSettingsEvent.getEventPublisher();
        publisher.publishEvent(new Chip8Manager.ShowUsedVariantSettingChangedEvent(false));
        publisher.publishEvent(new Chip8Manager.ShowIpfMetricsSettingChangedEvent(false));
        publisher.publishEvent(new Chip8Manager.SettingSourcePreferenceSettingsChangedEvent(SettingSourcePreference.PREFER_DATABASE));
        publisher.publishEvent(new Chip8Manager.VariantSourceSettingChangedEvent(VariantSource.USE_FROM_DATABASE));
        publisher.publishEvent(new Chip8Manager.ColorPaletteSettingChangedEvent(ColorPaletteSetting.UNSPECIFIED));
        publisher.publishEvent(new Chip8Manager.DisplayOrientationSettingChangedEvent(DisplayOrientationSetting.UNSPECIFIED));
        publisher.publishEvent(new Chip8Manager.OverrideIpfSettingChangedEvent(false));
        publisher.publishEvent(new Chip8Manager.IpfSettingChangedEvent(1));
        publisher.publishEvent(new Chip8Manager.MemoryIncrementQuirkSettingChangedEvent(MemoryIncrementQuirkSetting.UNSPECIFIED));
        for (Chip8Settings.BooleanQuirks booleanQuirk : Chip8Settings.BooleanQuirks.values()) {
            publisher.publishEvent(new Chip8Manager.BooleanQuirkSettingChangedEvent(booleanQuirk, BooleanQuirkSetting.UNSPECIFIED));
        }

    }

    @Override
    public void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent) {
        switch (coreSettingChangedEvent) {
            case Chip8Manager.ShowUsedVariantSettingChangedEvent(boolean value) -> this.showUsedVariant = value;
            case Chip8Manager.ShowIpfMetricsSettingChangedEvent(boolean value) -> this.showIpfMetrics = value;
            case Chip8Manager.SettingSourcePreferenceSettingsChangedEvent(Chip8Settings.SettingSourcePreference settingSourcePreference) -> this.settingSourcePreference = settingSourcePreference;
            case Chip8Manager.VariantSourceSettingChangedEvent(Chip8Settings.VariantSource variantSource) -> this.variantSource = variantSource;
            case Chip8Manager.ColorPaletteSettingChangedEvent(Chip8Settings.ColorPaletteSetting colorPaletteSetting) -> this.colorPaletteSetting = colorPaletteSetting;
            case Chip8Manager.DisplayOrientationSettingChangedEvent(Chip8Settings.DisplayOrientationSetting displayOrientationSetting) -> this.displayOrientationSetting = displayOrientationSetting;
            case Chip8Manager.OverrideIpfSettingChangedEvent(boolean value) -> this.overrideIpf = value;
            case Chip8Manager.IpfSettingChangedEvent(int value) -> this.ipf = value;
            case Chip8Manager.MemoryIncrementQuirkSettingChangedEvent(Chip8Settings.MemoryIncrementQuirkSetting memoryIncrementQuirkSetting) -> this.memoryIncrementQuirkSetting = memoryIncrementQuirkSetting;
            case Chip8Manager.BooleanQuirkSettingChangedEvent(Chip8Settings.BooleanQuirks booleanQuirk, Chip8Settings.BooleanQuirkSetting booleanQuirkSetting) -> {
                switch (booleanQuirk) {
                    case VF_RESET -> this.doVFReset = booleanQuirkSetting;
                    case DISPLAY_WAIT -> this.doDisplayWait = booleanQuirkSetting;
                    case CLIPPING -> this.doClipping = booleanQuirkSetting;
                    case SHIFT_VX_IN_PLACE -> this.doShiftVXInPlace = booleanQuirkSetting;
                    case JUMP_WITH_VX -> this.doJumpWithVX = booleanQuirkSetting;
                }
            }
            default -> {}
        }
    }

    public enum SettingSourcePreference implements DisplayNamerProvider {
        @SerializedName("prefer_overrides")
        PREFER_OVERRIDES("Prefer overrides"),

        @SerializedName("prefer_database")
        PREFER_DATABASE("Prefer database"),

        @SerializedName("prefer_variant")
        PREFER_VARIANT("Prefer variant")
        ;

        private final String displayName;

        SettingSourcePreference(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

    }

    public enum VariantSource implements DisplayNamerProvider {
        @SerializedName("use_selected")
        USE_SELECTED("Use selected"),

        @SerializedName("use_from_database")
        USE_FROM_DATABASE("Use from database")
        ;

        private final String displayName;

        VariantSource(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

    }

    public enum ColorPaletteSetting implements DisplayNamerProvider {
        @SerializedName("unspecified")
        UNSPECIFIED(null),

        @SerializedName("cadmium")
        CADMIUM(BuiltInChip8Palette.CADMIUM),

        @SerializedName("silicon8")
        SILICON_8(BuiltInChip8Palette.SILICON8),

        @SerializedName("pico8")
        PICO_8(BuiltInChip8Palette.PICO8),

        @SerializedName("octoclassic")
        OCTO_CLASSIC(BuiltInChip8Palette.OCTO_CLASSIC),

        @SerializedName("lcd")
        LCD(BuiltInChip8Palette.LCD),

        @SerializedName("c64")
        C64(BuiltInChip8Palette.C64),

        @SerializedName("intellivision")
        INTELLIVISION(BuiltInChip8Palette.INTELLIVISION),

        @SerializedName("cga")
        CGA(BuiltInChip8Palette.CGA)
        ;

        @Nullable
        private final BuiltInChip8Palette builtInChip8Palette;

        ColorPaletteSetting(@Nullable BuiltInChip8Palette builtInChip8Palette) {
            this.builtInChip8Palette = builtInChip8Palette;
        }

        @Override
        public String getDisplayName() {
            return this.builtInChip8Palette == null ? "Unspecified" : this.builtInChip8Palette.getDisplayName();
        }

        public Optional<Chip8Host.ColorPalette> mapToValue() {
            return Optional.ofNullable(this.builtInChip8Palette);
        }

    }

    public enum DisplayOrientationSetting implements DisplayNamerProvider {
        @SerializedName("unspecified")
        UNSPECIFIED("Unspecified", null),

        @SerializedName("deg_0")
        DEG_0("0 degrees", VideoGenerator.DisplayOrientation.DEG_0),

        @SerializedName("deg_90")
        DEG_90("90 degrees", VideoGenerator.DisplayOrientation.DEG_90),

        @SerializedName("deg_180")
        DEG_180("180 degrees", VideoGenerator.DisplayOrientation.DEG_180),

        @SerializedName("deg_270")
        DEG_270("270 degrees", VideoGenerator.DisplayOrientation.DEG_270)
        ;

        private final String displayName;

        @Nullable
        private final VideoGenerator.DisplayOrientation displayOrientation;

        DisplayOrientationSetting(String displayName, @Nullable VideoGenerator.DisplayOrientation displayOrientation) {
            this.displayName = displayName;
            this.displayOrientation = displayOrientation;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

        public Optional<VideoGenerator.DisplayOrientation> mapToValue() {
            return Optional.ofNullable(this.displayOrientation);
        }

    }

    public enum BooleanQuirkSetting implements DisplayNamerProvider {
        @SerializedName("unspecified")
        UNSPECIFIED("Unspecified"),

        @SerializedName("enabled")
        ENABLED("Enabled"),

        @SerializedName("disabled")
        DISABLED("Disabled")
        ;

        private final String displayName;

        BooleanQuirkSetting(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

        public Optional<Boolean> mapToValue() {
            return switch (this) {
                case UNSPECIFIED -> Optional.empty();
                case ENABLED -> Optional.of(true);
                case DISABLED -> Optional.of(false);
            };
        }

    }

    public enum MemoryIncrementQuirkSetting implements DisplayNamerProvider {
        @SerializedName("unspecified")
        UNSPECIFIED("Unspecified", null),

        @SerializedName("none")
        NO_INCREMENT("No increment", Chip8Host.MemoryIncrementQuirk.NO_INCREMENT),

        @SerializedName("increment_by_x")
        INCREMENT_BY_X("Increment by X", Chip8Host.MemoryIncrementQuirk.INCREMENT_BY_X),

        @SerializedName("increment_by_x_plus_one")
        INCREMENT_BY_X_1("Increment by X + 1", Chip8Host.MemoryIncrementQuirk.INCREMENT_BY_X_PLUS_1)
        ;

        private final String displayName;

        @Nullable
        private final Chip8Host.MemoryIncrementQuirk memoryIncrementQuirk;

        MemoryIncrementQuirkSetting(String displayName, @Nullable Chip8Host.MemoryIncrementQuirk memoryIncrementQuirk) {
            this.displayName = displayName;
            this.memoryIncrementQuirk = memoryIncrementQuirk;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

        public Optional<Chip8Host.MemoryIncrementQuirk> mapToHost() {
            return Optional.ofNullable(this.memoryIncrementQuirk);
        }

    }

    enum BooleanQuirks {
        VF_RESET,
        DISPLAY_WAIT,
        CLIPPING,
        SHIFT_VX_IN_PLACE,
        JUMP_WITH_VX
    }

}