package io.github.arkosammy12.jemu.app.system.nes;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.frontend.util.DisplayNamerProvider;

public class NESSettings {

    @SerializedName("use_database")
    private volatile UseDatabaseSetting useDatabaseSetting = UseDatabaseSetting.OVER_INES_HEADER;

    void setUseDatabaseSetting(UseDatabaseSetting useDatabaseSetting) {
        this.useDatabaseSetting = useDatabaseSetting;
    }

    public UseDatabaseSetting getUseDatabaseSetting() {
        return this.useDatabaseSetting;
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
