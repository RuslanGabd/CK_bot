package lu.ckbot;

import lu.ckbot.telegram.TelegramBotProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramConfigurationTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(PropertiesConfig.class);

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(TelegramBotProperties.class)
    static class PropertiesConfig {}

    @Test
    void liveStartupRequiresBothTokenAndUsername() {
        runner.withPropertyValues("telegram.bot.enabled=true", "telegram.bot.token=", "telegram.bot.username=")
                .run(context -> assertThat(context.getStartupFailure()).hasStackTraceContaining("Set TELEGRAM_BOT_TOKEN and TELEGRAM_BOT_USERNAME"));
    }

    @Test
    void disabledRegistrationNeedsNoCredentials() {
        runner.withPropertyValues("telegram.bot.enabled=false")
                .run(context -> assertThat(context).hasNotFailed());
    }
}
