package io.github.arkosammy12.jemu.core.test.hardware.cdp1802;

import io.github.arkosammy12.jemu.core.hardware.CDP1802;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import io.github.arkosammy12.jemu.core.test.util.FlatTestBus;
import it.unimi.dsi.fastutil.ints.Int2ByteArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ByteMap;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class CDP1802SingleStepTestRunner extends SingleStepTestRunner<CDP1802TestCase, TestCDP1802, FlatTestBus<CDP1802TestCase>> implements CDP1802.SystemBus {

    private final Int2ByteMap ports = new Int2ByteArrayMap();

    private boolean ef1 = false;
    private boolean ef2 = false;
    private boolean ef3 = false;
    private boolean ef4 = false;

    @Override
    protected Class<CDP1802TestCase> getTestCaseClass() {
        return CDP1802TestCase.class;
    }

    @Override
    protected TestCDP1802 createTestProcessor() {
        return new TestCDP1802(this);
    }

    @Override
    protected FlatTestBus<CDP1802TestCase> createTestBus() {
        return new FlatTestBus<>();
    }

    protected void reset() {
        super.reset();
        this.ports.clear();
        this.ef1 = false;
        this.ef2 = false;
        this.ef3 = false;
        this.ef4 = false;
    }

    protected void loadTestCase(CDP1802TestCase testCase) {
        super.loadTestCase(testCase);
        for (CDP1802TestCase.PortElement port : testCase.getPorts()) {
            if (port.getType() == CDP1802TestCase.PortElement.Type.READ) {
                this.ports.put(port.getPort(), (byte) port.getValue());
            }
        }
        OptionalInt optionalEF = testCase.getInitialState().getEF();
        if (optionalEF.isEmpty()) {
            return;
        }
        int ef = optionalEF.getAsInt();
        this.ef1 = (ef & 1) != 0;
        this.ef2 = (ef & (1 << 1)) != 0;
        this.ef3 = (ef & (1 << 2)) != 0;
        this.ef4 = (ef & (1 << 3)) != 0;
    }

    @Override
    protected void runTestCase(CDP1802TestCase testCase) {
        List<List<Object>> cycles = testCase.getCycles();

        for (List<Object> _ : cycles) {
            testProcessor.cycle();
            testProcessor.cycle();
            // TODO: Test bus values
        }
    }

    @Override
    protected void compareProcessorState(CDP1802TestCase testCase) {
        CDP1802TestState finalState = testCase.getFinalState();

        assertEquals(finalState.getP(), testProcessor.getP(), this.getMessageSupplier(testCase, "P"));
        assertEquals(finalState.getX(), testProcessor.getX(), this.getMessageSupplier(testCase, "X"));
        assertEquals(finalState.getN(), testProcessor.getN(), this.getMessageSupplier(testCase, "N"));
        assertEquals(finalState.getI(), testProcessor.getI(), this.getMessageSupplier(testCase, "I"));
        assertEquals(finalState.getT(), testProcessor.getT(), this.getMessageSupplier(testCase, "T"));
        assertEquals(finalState.getD(), testProcessor.getD(), this.getMessageSupplier(testCase, "D"));
        assertEquals(finalState.getDF() != 0, testProcessor.getDF(), this.getMessageSupplier(testCase, "DF"));
        assertEquals(finalState.getIE() != 0, testProcessor.getIE(), this.getMessageSupplier(testCase, "IE"));
        assertEquals(finalState.getQ() != 0, testProcessor.getQ(), this.getMessageSupplier(testCase, "Q"));

        for (int i = 0; i < 16; i++) {
            assertEquals(finalState.getR(i), testProcessor.getR(i), this.getMessageSupplier(testCase, "R(%d)".formatted(i)));
        }
    }

    protected void compareBusState(CDP1802TestCase testCase) {
        super.compareBusState(testCase);
        for (CDP1802TestCase.PortElement portElement : testCase.getPorts()) {
            int port = portElement.getPort();
            int value = portElement.getValue();
            assertEquals(value, this.ports.computeIfAbsent(port, _ -> (byte) 0) & 0xFF, this.getMessageSupplier(testCase, "Port number %d".formatted(port)));
        }
    }

    @Override
    public boolean getCLEAR() {
        return false;
    }

    @Override
    public boolean getWAIT() {
        return false;
    }

    @Override
    public boolean getDMAIN() {
        return false;
    }

    @Override
    public boolean getDMAOUT() {
        return false;
    }

    @Override
    public boolean getINT() {
        return false;
    }

    @Override
    public boolean getEF1() {
        return this.ef1;
    }

    @Override
    public boolean getEF2() {
        return this.ef2;
    }

    @Override
    public boolean getEF3() {
        return this.ef3;
    }

    @Override
    public boolean getEF4() {
        return this.ef4;
    }

    @Override
    public int readDMAIN(int address) {
        return 0;
    }

    @Override
    public void writeDMAOUT(int address, int value) {

    }

    @Override
    public int readIO(int port) {
        return (int) this.ports.computeIfAbsent(port, _ -> (byte) 0) & 0xFF;
    }

    @Override
    public void writeIO(int port, int value) {
        this.ports.put(port, (byte) value);
    }

}