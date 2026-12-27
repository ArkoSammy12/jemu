package io.github.arkosammy12.jemu.core.test.util;

import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestCase;
import io.github.arkosammy12.jemu.core.test.hardware.TestBus;
import it.unimi.dsi.fastutil.ints.Int2ByteArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ByteMap;

public class FlatTestBus<T extends SingleStepTestCase> implements TestBus<T> {

    private int lastAddress;
    private int lastValue;

    private final Int2ByteMap ram = new Int2ByteArrayMap();

    @Override
    public void writeByte(int address, int value) {
        this.ram.put(address, (byte) value);
        this.lastAddress = address;
        this.lastValue = value;
    }

    @Override
    public int readByte(int address) {
        int ret = this.getByte(address);
        this.lastAddress = address;
        this.lastValue = ret;
        return ret;
    }

    public int getLastAddress() {
        return this.lastAddress;
    }

    public int getLastValue() {
        return this.lastValue;
    }

    @Override
    public void reset() {
        this.lastAddress = 0;
        this.lastValue = 0;
        this.ram.clear();
    }

    @Override
    public void loadTestCase(T testCase) {
        for (SingleStepTestCase.State.RAM.Element element : testCase.getInitialState().getRAM().getElements()) {
            this.ram.put(element.address(), (byte) element.value());
        }
    }

    @Override
    public int getByte(int address) {
        return (int) this.ram.computeIfAbsent(address, _ -> (byte) 0) & 0xFF;
    }

}
