package io.github.arkosammy12.jemu.core.test.hardware.intel8080;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestCase;

import java.util.List;

public class Intel8080TestCase implements SingleStepTestCase {

    @SerializedName("name")
    private String name;

    @SerializedName("bytes")
    private List<Integer> bytes;

    @SerializedName("initial")
    private Intel8080TestState initialState;

    @SerializedName("final")
    private Intel8080TestState finalState;

    @SerializedName("ports")
    private List<List<Object>> ports;

    @SerializedName("cycles")
    private List<List<Object>> cycles;

    @SerializedName("next_cycles")
    private List<List<Object>> nextCycles;

    @SerializedName("idx")
    private int index;

    public String getName() {
        return this.name;
    }

    public List<Integer> getBytes() {
        return this.bytes;
    }

    public Intel8080TestState getInitialState() {
        return this.initialState;
    }

    public Intel8080TestState getFinalState() {
        return this.finalState;
    }

    public List<List<Object>> getPorts() {
        return this.ports;
    }

    public List<List<Object>> getCycles() {
        return this.cycles;
    }

    public List<List<Object>> getNextCycles() {
        return this.nextCycles;
    }

    public int getIndex() {
        return this.index;
    }

}
