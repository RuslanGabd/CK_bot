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
//        CkHttpClient httpClient = new CkHttpClient("https://ck-sportcenter.lu/");
//
//        String html = httpClient.loadPage("reservations.php/");
//
//        System.out.println(html.substring(0, Math.min(html.length(), 2000)));
//
//        if (html.contains("apply_cookie_form") || html.contains("apply_cookies_saver_form")) {
//            System.out.println("Cookie popup is still present");
//        } else {
//            System.out.println("Cookie popup is gone");
//        }
        SpringApplication.run(CkBotApp.class, args);

    }

}
