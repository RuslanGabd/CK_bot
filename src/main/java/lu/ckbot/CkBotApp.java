package lu.ckbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import lu.ckbot.telegram.TelegramBotProperties;

@SpringBootApplication
@EnableConfigurationProperties(TelegramBotProperties.class)
public class CkBotApp {
    public static void main(String[] args) {
        SpringApplication.run(CkBotApp.class, args);

    }

}
