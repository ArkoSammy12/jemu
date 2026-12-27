package io.github.arkosammy12.jemu.core.test.hardware.cdp1802;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestCase;

import java.util.List;

public class CDP1802TestCase implements SingleStepTestCase {

    @SerializedName("name")
    private String name;

    @SerializedName("initial")
    private CDP1802TestState initialState;

    @SerializedName("final")
    private CDP1802TestState finalState;

    @SerializedName("cycles")
    private List<List<Object>> cycles;

    public String getName() {
        return this.name;
    }

    @Override
    public CDP1802TestState getInitialState() {
        return this.initialState;
    }

    @Override
    public CDP1802TestState getFinalState() {
        return this.finalState;
    }

    public List<List<Object>> getCycles() {
        return this.cycles;
    }

}
