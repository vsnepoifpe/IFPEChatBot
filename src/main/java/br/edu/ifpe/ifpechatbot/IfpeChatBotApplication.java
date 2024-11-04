package br.edu.ifpe.ifpechatbot;

import br.edu.ifpe.ifpechatbot.assistant.LLMTestMain;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class IfpeChatBotApplication {

    @Autowired
    LLMTestMain llmTestMain;

    public static void main(String[] args) {
        SpringApplication.run(IfpeChatBotApplication.class, args);
    }

    @Bean
    public boolean startLLMTestApp(){
        return true;//this.llmTestMain.runLLMTest();
    }

}
