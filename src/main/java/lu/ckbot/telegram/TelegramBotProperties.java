package lu.ckbot.telegram;

import jakarta.validation.constraints.AssertTrue;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("telegram.bot")
public record TelegramBotProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("") String token,
        @DefaultValue("") String username
) {
    @AssertTrue(message = "Set TELEGRAM_BOT_TOKEN and TELEGRAM_BOT_USERNAME, or use the offline profile for local checks.")
    public boolean isConfigured() {
        return !enabled || (token != null && !token.isBlank() && username != null && !username.isBlank());
    }

    @Override
    public String toString() {
        return "TelegramBotProperties[enabled=" + enabled + ", token=<redacted>, username=" + username + "]";
    }
}
