package io.github.arkosammy12.jemu.core.test.ssts.mos6502;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class MOS6502TestBench {

    private final MOS6502TestFile testFile;

    public MOS6502TestBench(Path filePath) throws IOException {
        Gson gson = new Gson();
        Type type = new TypeToken<List<MOS6502TestCase>>() {}.getType();
        this.testFile = new MOS6502TestFile(gson.fromJson(Files.readString(filePath), type));
    }

    public void runTest() {
        List<MOS6502TestCase> testCases = this.testFile.testCases();
        for (MOS6502TestCase testCase : testCases) {
            MOS6502TestCaseBench testCaseBench = new MOS6502TestCaseBench(testCase);
            testCaseBench.runTest();
        }
    }

}
