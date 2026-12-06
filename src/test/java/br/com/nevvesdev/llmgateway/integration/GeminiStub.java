package br.com.nevvesdev.llmgateway.integration;

import com.google.genai.errors.ClientException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

final class GeminiStub {

    private final Map<String, RuntimeException> failures = new ConcurrentHashMap<>();
    private final List<String> calls = new CopyOnWriteArrayList<>();
    private final ThreadLocal<String> currentModel = new ThreadLocal<>();

    GeminiStub(ChatClient chatClient) {
        ChatClient.ChatClientRequestSpec request = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec call = mock(ChatClient.CallResponseSpec.class);

        when(chatClient.prompt()).thenReturn(request);
        when(request.user(anyString())).thenReturn(request);
        when(request.options(any(GoogleGenAiChatOptions.Builder.class))).thenAnswer(invocation -> {
            GoogleGenAiChatOptions.Builder builder = invocation.getArgument(0);
            currentModel.set(builder.build().getModel());
            return request;
        });
        when(request.call()).thenReturn(call);
        when(call.content()).thenAnswer(invocation -> answer(currentModel.get()));
    }

    void failWith(String model, int code, String status) {
        failures.put(model, new RuntimeException("Failed to generate content",
                new ClientException(code, status, "falha simulada")));
    }

    List<String> calls() {
        return List.copyOf(calls);
    }

    private String answer(String model) {
        calls.add(model);
        RuntimeException failure = failures.get(model);
        if (failure != null) {
            throw failure;
        }
        return "resposta de " + model;
    }
}