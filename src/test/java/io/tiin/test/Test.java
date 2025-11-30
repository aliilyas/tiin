package io.tiin.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Tiny test framework annotation and runner.
 * Mark test methods with @Test and run them via Test.Runner.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Test {

    /**
     * Simple test runner that discovers and executes @Test methods.
     */
    static class Runner {
        private int passed = 0;
        private int failed = 0;
        private final List<String> failures = new ArrayList<>();

        /**
         * Run all @Test methods in the given test class.
         */
        public void run(Class<?> testClass) {
            System.out.println("\n▶ Running: " + testClass.getSimpleName());
            
            try {
                Object instance = testClass.getDeclaredConstructor().newInstance();
                
                for (Method method : testClass.getDeclaredMethods()) {
                    if (method.isAnnotationPresent(Test.class)) {
                        runTest(instance, method);
                    }
                }
            } catch (Exception e) {
                System.err.println("✗ Failed to instantiate test class: " + e.getMessage());
                failed++;
            }
        }

        /**
         * Execute a single test method and track results.
         */
        private void runTest(Object instance, Method method) {
            String testName = method.getName();
            try {
                method.setAccessible(true);
                method.invoke(instance);
                passed++;
                System.out.println("  ✓ " + testName);
            } catch (Exception e) {
                failed++;
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                String error = testName + ": " + cause.getMessage();
                failures.add(error);
                System.out.println("  ✗ " + testName);
                System.out.println("    " + cause.getMessage());
            }
        }

        /**
         * Print test summary and exit with status code.
         */
        public void printSummary() {
            System.out.println("\n" + "═".repeat(60));
            
            if (failed == 0) {
                System.out.println("✓ All tests passed: " + passed + " tests");
            } else {
                System.out.println("✗ Tests failed: " + failed + " failed, " + passed + " passed");
                System.out.println("\nFailures:");
                failures.forEach(f -> System.out.println("  • " + f));
            }
            
            System.out.println("═".repeat(60) + "\n");
            
            if (failed > 0) {
                System.exit(1);
            }
        }

        // Assertions
        
        /**
         * Assert that two objects are equal.
         */
        public static void assertEquals(Object expected, Object actual) {
            if (expected == null && actual == null) {
                return;
            }
            if (expected != null && expected.equals(actual)) {
                return;
            }
            throw new AssertionError("Expected: " + expected + ", but got: " + actual);
        }

        /**
         * Assert that a condition is true.
         */
        public static void assertTrue(boolean condition) {
            if (!condition) {
                throw new AssertionError("Expected true, but got false");
            }
        }

        /**
         * Assert that a condition is false.
         */
        public static void assertFalse(boolean condition) {
            if (condition) {
                throw new AssertionError("Expected false, but got true");
            }
        }

        /**
         * Assert that an object is null.
         */
        public static void assertNull(Object obj) {
            if (obj != null) {
                throw new AssertionError("Expected null, but got: " + obj);
            }
        }

        /**
         * Assert that an object is not null.
         */
        public static void assertNotNull(Object obj) {
            if (obj == null) {
                throw new AssertionError("Expected non-null value");
            }
        }

        /**
         * Assert that running an action throws the expected exception type.
         */
        public static void assertThrows(Class<? extends Throwable> expectedType, Runnable action) {
            try {
                action.run();
                throw new AssertionError(
                    "Expected " + expectedType.getSimpleName() + " but nothing was thrown"
                );
            } catch (Throwable t) {
                if (!expectedType.isInstance(t)) {
                    throw new AssertionError(
                        "Expected " + expectedType.getSimpleName() + 
                        " but got " + t.getClass().getSimpleName() + ": " + t.getMessage()
                    );
                }
            }
        }
    }
}
