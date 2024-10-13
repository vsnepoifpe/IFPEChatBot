package br.edu.ifpe.ifpechatbot;


import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "br.edu.ifpe.ifpechatbot.database")
public class ApplicationConfig
{


}
