package io.github.arkosammy12.jemu.core.test.hardware.mos6502;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestCase;

import java.util.List;

public class MOS6502TestCase implements SingleStepTestCase {

    @SerializedName("name")
    private String name;

    @SerializedName("initial")
    private MOS6502TestState initialState;

    @SerializedName("final")
    private MOS6502TestState finalState;

    @SerializedName("cycles")
    private List<List<Object>> cycles;

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public MOS6502TestState getInitialState() {
        return this.initialState;
    }

    @Override
    public MOS6502TestState getFinalState() {
        return this.finalState;
    }

    public List<List<Object>> getCycles() {
        return this.cycles;
    }

}