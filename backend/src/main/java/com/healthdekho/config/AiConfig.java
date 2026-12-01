package com.healthdekho.config;

import org.springframework.ai.bedrock.converse.BedrockProxyChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    @Bean
    public ChatClient bedrockChatClient(ObjectProvider<BedrockProxyChatModel> chatModelProvider) {
        BedrockProxyChatModel chatModel = chatModelProvider.getIfAvailable();
        return chatModel != null ? ChatClient.builder(chatModel).build() : null;
    }
}
