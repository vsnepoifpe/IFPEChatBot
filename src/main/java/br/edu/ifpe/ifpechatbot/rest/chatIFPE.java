package br.edu.ifpe.ifpechatbot.rest;

import dev.langchain4j.model.ollama.OllamaChatModel;
import jakarta.ws.rs.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/chat")
@CrossOrigin(origins = "http://localhost:4200")
public class chatIFPE {

    private static OllamaChatModel chat = null;

    public static OllamaChatModel getChat() {
        if (chat == null) {
            chat = OllamaChatModel.builder()
                    .baseUrl("http://localhost:11434/")
                    .modelName("llama3.2")
                    .temperature(0.2)
                    .build();
        }
        return chat;
    }

    @PostMapping()
    @ResponseBody
    public Message chat(@RequestBody Message msg) {

        Message message = new Message();
        message.setUsername("IFPE Chat");

        String retMessage = chatIFPE.getChat().generate(msg.getMessage());

        message.setMessage(retMessage);

        return message;
    }
}