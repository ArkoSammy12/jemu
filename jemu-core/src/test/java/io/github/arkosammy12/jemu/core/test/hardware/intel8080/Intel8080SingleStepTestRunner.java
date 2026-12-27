package io.github.arkosammy12.jemu.core.test.hardware.intel8080;

import io.github.arkosammy12.jemu.core.hardware.Intel8080;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import io.github.arkosammy12.jemu.core.test.util.FlatTestBus;
import it.unimi.dsi.fastutil.ints.Int2ByteArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ByteMap;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class Intel8080SingleStepTestRunner extends SingleStepTestRunner<Intel8080TestCase, TestIntel8080, Intel8080SingleStepTestRunner.Intel8080TestBus> implements Intel8080.SystemBus {

    private int pcOffset = 0;

    @Override
    protected Class<Intel8080TestCase> getTestCaseClass() {
        return Intel8080TestCase.class;
    }

    @Override
    protected TestIntel8080 createTestProcessor() {
        return new TestIntel8080(this);
    }

    @Override
    protected Intel8080SingleStepTestRunner.Intel8080TestBus createTestBus() {
        return new Intel8080TestBus();
    }

    @Override
    protected void reset() {
        super.reset();
        this.pcOffset = 0;
    }

    @Override
    protected String getJsonString(Path testFilePath) throws IOException {
        try (InputStream inputStream = new FileInputStream(testFilePath.toString());
             GZIPInputStream gzipInputStream = new GZIPInputStream(inputStream);
             InputStreamReader inputStreamReader = new InputStreamReader(gzipInputStream);
             BufferedReader bufferedReader = new BufferedReader(inputStreamReader)) {

            return bufferedReader.readAllAsString();
        }
    }

    @Override
    protected void runTestCase(Intel8080TestCase testCase, TestIntel8080 testProcessor, Intel8080SingleStepTestRunner.Intel8080TestBus testBus) {
        List<List<Object>> cycles = testCase.getCycles();
        for (List<Object> _ : cycles) {
            testProcessor.cycle();
            // TODO: Test bus values
        }

        List<List<Object>> nextCycles = testCase.getNextCycles();
        for (List<Object> _ : nextCycles) {
            this.pcOffset = 1;
            testProcessor.cycle();
            // TODO: Test bus values
        }
    }

    @Override
    protected void compareProcessorState(Intel8080TestCase testCase, TestIntel8080 testProcessor) {
        Intel8080TestState finalState = testCase.getFinalState();

        assertEquals(finalState.getRegisters().getPC(), (testProcessor.getPC() - this.pcOffset) & 0xFFFF, this.getMessageSupplier(testCase, "PC"));
        assertEquals(finalState.getRegisters().getSP(), testProcessor.getSP(), this.getMessageSupplier(testCase, "SP"));

        assertEquals(finalState.getRegisters().getA(), testProcessor.getA(), this.getMessageSupplier(testCase, "A"));
        assertEquals(finalState.getRegisters().getFlags(), testProcessor.getFlags(), this.getMessageSupplier(testCase, "Flags"));

        assertEquals(finalState.getRegisters().getB(), testProcessor.getB(), this.getMessageSupplier(testCase, "B"));
        assertEquals(finalState.getRegisters().getC(), testProcessor.getC(), this.getMessageSupplier(testCase, "C"));
        assertEquals(finalState.getRegisters().getD(), testProcessor.getD(), this.getMessageSupplier(testCase, "D"));
        assertEquals(finalState.getRegisters().getE(), testProcessor.getE(), this.getMessageSupplier(testCase, "E"));
        assertEquals(finalState.getRegisters().getH(), testProcessor.getH(), this.getMessageSupplier(testCase, "H"));
        assertEquals(finalState.getRegisters().getL(), testProcessor.getL(), this.getMessageSupplier(testCase, "L"));

        assertEquals(finalState.getControl().getHalted(), testProcessor.isHalted(), this.getMessageSupplier(testCase, "Halted"));
        // TODO: Test control fields (ei_pending, inte)
    }

    @Override
    protected String getTestName(Intel8080TestCase testCase) {
        return "Test name: %s. Bytes: [%s]. Index: %d".formatted(testCase.getName(), testCase.getBytes().stream().map("%02X"::formatted).collect(Collectors.joining(", ")), testCase.getIndex());
    }

    @Override
    public boolean getINT() {
        return false;
    }

    @Override
    public boolean getHOLD() {
        return false;
    }

    @Override
    public boolean getREADY() {
        return false;
    }

    @Override
    public boolean getRESET() {
        return false;
    }

    public class Intel8080TestBus extends FlatTestBus<Intel8080TestCase> {

        private final Int2ByteMap ports = new Int2ByteArrayMap();

        @Override
        public void loadTestCase(Intel8080TestCase testCase) {
            super.loadTestCase(testCase);
            List<List<Object>> ports = testCase.getPorts();
            for (List<Object> port : ports) {
                this.ports.put(((Number) port.get(0)).intValue(), ((Number) port.get(1)).byteValue());
            }
        }

        @Override
        public int readByte(int address) {
            if (testProcessor.getMStatus() == Intel8080.MStatus.INPUT_READ) {
                return (int) this.ports.computeIfAbsent(address & 0xFF, _ -> (byte) 0) & 0xFF;
            } else {
                return super.readByte(address);
            }
        }

        @Override
        public void writeByte(int address, int value) {
            if (testProcessor.getMStatus() == Intel8080.MStatus.OUTPUT_WRITE) {
                this.ports.put(address & 0xFF, (byte) value);
            } else {
                super.writeByte(address, value);
            }
        }

    }

}