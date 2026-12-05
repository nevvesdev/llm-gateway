package br.com.nevvesdev.llmgateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.ai.google.genai.api-key=chave-de-teste")
class LlmGatewayApplicationTests {

	@Test
	void contextLoads() {
	}
}