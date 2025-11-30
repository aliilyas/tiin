package io.tiin.test;

import io.tiin.core.JsonTest;
import io.tiin.core.TiinTest;

public class TestRunner {

    public static void main(String[] args) {
        Test.Runner runner = new Test.Runner();
        
        // Run all test classes
        runner.run(JsonTest.class);
        runner.run(TiinTest.class);
        
        // Print summary
        runner.printSummary();
    }
}
