package io.github.arkosammy12.jemu.app.system.nes;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.app.system.SystemSettings;
import io.github.arkosammy12.jemu.frontend.events.CoreSettingChangedEvent;
import io.github.arkosammy12.jemu.frontend.util.DisplayNamerProvider;

public class NESSettings implements SystemSettings {

    @SerializedName("use_database")
    private volatile UseDatabaseSetting useDatabaseSetting = UseDatabaseSetting.OVER_INES_HEADER;

    public UseDatabaseSetting getUseDatabaseSetting() {
        return this.useDatabaseSetting;
    }

    @Override
    public void onCoreSettingChangedEvent(CoreSettingChangedEvent coreSettingChangedEvent) {
        switch (coreSettingChangedEvent) {
            case NESManager.UseDatabaseSettingChangedEvent(NESSettings.UseDatabaseSetting useDatabaseSetting) -> this.useDatabaseSetting = useDatabaseSetting;
            default -> {}
        }
    }

    public enum UseDatabaseSetting implements DisplayNamerProvider {
        @SerializedName("always")
        ALWAYS("Always"),

        @SerializedName("over_ines_header")
        OVER_INES_HEADER("Over iNES header"),

        @SerializedName("never")
        NEVER("Never");

        private final String displayName;

        UseDatabaseSetting(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String getDisplayName() {
            return this.displayName;
        }

    }

}