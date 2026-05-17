package com.example.aitest.config;

import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * HTTP客户端配置 - 增加DeepSeek API请求超时时间
 * 解决大模型响应慢导致的SocketTimeoutException
 */
@Configuration
public class HttpClientConfig {

    @Value("${deepseek.api-key}")
    private String apiKey;

    @Value("${spring.ai.openai.base-url:https://api.deepseek.com}")
    private String baseUrl;

    private static final Duration API_TIMEOUT = Duration.ofMinutes(5); // 5分钟超时

    /**
     * 配置自定义RestClient，使用JDK HTTP Client并设置5分钟超时
     */
    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(API_TIMEOUT)
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(API_TIMEOUT);

        return RestClient.builder()
                .requestFactory(requestFactory);
    }

    /**
     * 配置OpenAiChatModel使用自定义的RestClient
     */
    @Bean
    @Primary
    public OpenAiChatModel openAiChatModel(RestClient.Builder restClientBuilder) {
        OpenAiApi openAiApi = OpenAiApi.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .restClientBuilder(restClientBuilder)
                .build();

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model("deepseek-chat")
                .temperature(0.7)
                .build();

        return OpenAiChatModel.builder()
                .openAiApi(openAiApi)
                .defaultOptions(options)
                .build();
    }
}
