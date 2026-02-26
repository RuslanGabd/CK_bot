package lu.ckbot;

import lombok.extern.log4j.Log4j2;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
@Log4j2
public class CkBotApp {
    public static void main(String[] args) {
        log.info("Log4j2 is working");
        log.debug("Debugging info");
        log.error("This is an error");
        SpringApplication.run(CkBotApp.class, args);
    }

}
