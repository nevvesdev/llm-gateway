package br.com.nevvesdev.llmgateway.service;

import br.com.nevvesdev.llmgateway.provider.LlmProvider;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final LlmProvider llmProvider;

    public ChatService(LlmProvider llmProvider) {
        this.llmProvider = llmProvider;
    }

    public String ask(String message) {
        return llmProvider.generate(message);
    }
}