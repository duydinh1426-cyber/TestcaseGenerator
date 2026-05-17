package com.testcasegen.model;

public class TestCase {
    public String input;
    public String expectedOutput;
    public String description;
    public String type;

    public String actualOutput;
    public String verdict;
    public long runtimeMs;

    public TestCase() {}

    public TestCase(String input, String expectedOutput,
                    String description, String type) {
        this.input = input;
        this.expectedOutput = expectedOutput;
        this.description = description;
        this.type = type;
    }
}