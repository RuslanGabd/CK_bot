package lu.ckbot;


import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Log4j2
@Component
public class CkHttpClient {

    private final RestClient client;
    private final String baseUrl;

    String cookieValue = "[{\"name\":\"other\",\"value\":\"Y\"},{\"name\":\"need\",\"value\":\"Y\"}]";


    public CkHttpClient(@Value("${ck.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
        this.client = RestClient.builder()
                .defaultHeader(HttpHeaders.USER_AGENT,
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122 Safari/537.36")
                .defaultHeader(HttpHeaders.ACCEPT_LANGUAGE, "en-US,en;q=0.9,fr;q=0.8,de;q=0.7")
                .defaultHeader(HttpHeaders.REFERER, baseUrl + "/")
                .defaultHeader(HttpHeaders.COOKIE,
                        "user_apply_saver_cookie=" + URLEncoder.encode(cookieValue, StandardCharsets.UTF_8))
                .build();
    }


    public String fetchScheduleHtml(String sport, String dateIso, int page) {
        int typeId = SportTypeMapper.typeId(sport);
        log.debug("Fetching schedule: sport={}, date={}, page={}", sport, dateIso, page);
        String url = baseUrl + "/reservations.php"
                + "?action=showRevervations"
                + "&type_id=" + typeId
                + "&date=" + dateIso
                + "&page=" + page;
        return client.get().uri(url).retrieve().body(String.class);
    }
}
