package temperatura;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;
import temperatura.service.TelegramService;

@SpringBootApplication
@EnableScheduling // <-- Vital para que funcione el @Scheduled del ConsumoAireService
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }

    /**
     * Este Bean se encarga de registrar automáticamente tu bot en los servidores 
     * de Telegram en cuanto arranca la aplicación Spring Boot.
     */
    @Bean
    public TelegramBotsApi telegramBotsApi(TelegramService telegramService) throws Exception {
        TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
        botsApi.registerBot(telegramService);
        return botsApi;
    }
}