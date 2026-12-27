package io.github.arkosammy12.jemu.core.test.hardware.sm83;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestCase;

import java.util.List;

public class SM83TestCase implements SingleStepTestCase {

    @SerializedName("name")
    private String name;

    @SerializedName("initial")
    private SM83TestState initialState;

    @SerializedName("final")
    private SM83TestState finalState;

    @SerializedName("cycles")
    private List<List<Object>> cycles;

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public SM83TestState getInitialState() {
        return this.initialState;
    }

    @Override
    public SM83TestState getFinalState() {
        return this.finalState;
    }

    public List<List<Object>> getCycles() {
        return this.cycles;
    }

}