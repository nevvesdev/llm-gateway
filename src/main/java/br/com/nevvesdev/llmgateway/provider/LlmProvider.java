package br.com.nevvesdev.llmgateway.provider;

public interface LlmProvider {

    String generate(String prompt);

    default String name() {
        return getClass().getSimpleName();
    }
}