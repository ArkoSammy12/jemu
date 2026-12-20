package io.github.arkosammy12.jemu.core.test.ssts.mos6502;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class MOS6502TestCase {

    @SerializedName("name")
    private String name;

    @SerializedName("initial")
    private MOS6502TestState initialState;

    @SerializedName("final")
    private MOS6502TestState finalState;

    @SerializedName("cycles")
    private List<List<Object>> cycles;

    public String getName() {
        return this.name;
    }

    public MOS6502TestState getInitialState() {
        return this.initialState;
    }

    public MOS6502TestState getFinalState() {
        return this.finalState;
    }

    public List<List<Object>> getCycles() {
        return this.cycles;
    }

}
