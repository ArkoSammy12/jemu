package io.github.arkosammy12.jemu.core.test.ssts.intel8080;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.GZIPInputStream;

public class Intel8080TestBench {

    private final Intel8080TestFile testFile;

    public Intel8080TestBench(Path filePath) throws IOException {
        Gson gson = new Gson();
        Type type = new TypeToken<List<Intel8080TestCase>>() {}.getType();

        try (InputStream inputStream = new FileInputStream(filePath.toString());
             GZIPInputStream gzipInputStream = new GZIPInputStream(inputStream);
             InputStreamReader inputStreamReader = new InputStreamReader(gzipInputStream);
             BufferedReader bufferedReader = new BufferedReader(inputStreamReader)) {

            this.testFile = new Intel8080TestFile(gson.fromJson(bufferedReader.readAllAsString(), type));

        }
    }

    public void runTest() {
        List<Intel8080TestCase> testCases = this.testFile.testCases();
        for (Intel8080TestCase testCase : testCases) {
            Intel8080TestCaseBench testCaseBench = new Intel8080TestCaseBench(testCase);
            testCaseBench.runTest();
        }
    }

}
