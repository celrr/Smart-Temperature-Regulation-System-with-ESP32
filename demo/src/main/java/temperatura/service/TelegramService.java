package temperatura.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.List;

@Service
public class TelegramService extends TelegramLongPollingBot {

    @Value("${telegram.bot.token}")
    private String botToken;

    @Value("${telegram.bot.username}")
    private String botUsername;

    @Value("${telegram.chat.id}")
    private String chatId;

    private final AireService aireService;
    private final presenciaService presenciaService;
    private final ConsumoAireService consumoService;

    public TelegramService(AireService aireService, presenciaService presenciaService,
            ConsumoAireService consumoService) {
        this.aireService = aireService;
        this.presenciaService = presenciaService;
        this.consumoService = consumoService;
    }

    @Override
    public String getBotUsername() { return botUsername; }

    @Override
    public String getBotToken() { return botToken; }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String text = update.getMessage().getText();
            String incomingId = String.valueOf(update.getMessage().getChatId());

            if (incomingId.equals(chatId)) {
                procesarMensaje(text);
            }
        }
    }

    private void procesarMensaje(String texto) {
        // Quitamos el toLowerCase() para que coincida exactamente con los emojis
        switch (texto) {
            case "/start":
                mostrarMenuPrincipal();
                break;
            case "/on":
            case "Encender ❄️":
                aireService.encenderManual();
                break;
            case "/off":
            case "Apagar 🛑":
                aireService.apagarManual();
                break;
            case "/auto":
            case "Modo Auto 🤖":
                aireService.activarAuto();
                break;
            case "/estado":
                enviarResumenEstado();
                break;
            case "/presencia":
                enviarInformePresencia();
                break;
            case "/consumo":
                mostrarMenuConsumo();
                break;
            case "Diario":
            case "diario":
                enviarMensaje(String.format("💰 Gasto de hoy: **%.2f€**", consumoService.getConsumoHoy()));
                break;
            case "Mensual":
            case "mensual":
                enviarMensaje(String.format("📅 Gasto últimos 30 días: **%.2f€**", consumoService.getConsumoUltimos30Dias()));
                break;
            case "Histórico":
            case "histórico":
                enviarMensaje("📊 Histórico:\n" + consumoService.getConsumoDiario().toString());
                break;
            default:
                enviarMensaje("Usa los botones del menú, chati.");
        }
    }

    private void mostrarMenuPrincipal() {
        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText("🕹 *Panel de Control* \n¿Qué quieres hacer hoy?");

        ReplyKeyboardMarkup keyboardMarkup = new ReplyKeyboardMarkup();
        List<KeyboardRow> keyboard = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add("Encender ❄️");
        row1.add("Apagar 🛑");
        row1.add("Modo Auto 🤖");

        KeyboardRow row2 = new KeyboardRow();
        row2.add("/estado");
        row2.add("/presencia");
        row2.add("/consumo");

        keyboard.add(row1);
        keyboard.add(row2);

        keyboardMarkup.setKeyboard(keyboard);
        keyboardMarkup.setResizeKeyboard(true);
        message.setReplyMarkup(keyboardMarkup);
        message.setParseMode("Markdown");

        try {
            execute(message);
        } catch (TelegramApiException e) { e.printStackTrace(); }
    }

    private void enviarInformePresencia() {
        var presencia = presenciaService.comprobarPresencia();
        StringBuilder sb = new StringBuilder();
        sb.append("🔍 *Estado de Red*\n");

        if (!presencia.getDispositivosActivos().isEmpty()) {
            sb.append("\n📡 *IPs activas:*");
            for (String ip : presencia.getDispositivosActivos()) {
                sb.append("\n• ").append(ip);
            }
        } else {
            sb.append("\n⚠️ No hay dispositivos conocidos.");
        }
        enviarMensaje(sb.toString());
    }

    private void enviarResumenEstado() {
        var estado = aireService.obtenerEstadoSistema(presenciaService.comprobarPresencia().obtenerInfo());
        String msg = String.format(
                "🌡 *ESTADO DEL SISTEMA*\n\n" +
                        "Temp: %.1fºC\n" +
                        "Aire: %s \n" +
                        "Modo: %s \n"+
                        "Presencia: %s\n" +
                        "Gasto Mes: %.2f€",
                estado.getTemperatura(), estado.getEstadoAire(), estado.getModo(),
                estado.getInfoPresencia(), estado.getConsumoMensual());
        enviarMensaje(msg);
    }

    private void mostrarMenuConsumo() {
        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText("📊 ¿Qué consumo quieres consultar?");

        ReplyKeyboardMarkup keyboardMarkup = new ReplyKeyboardMarkup();
        List<KeyboardRow> keyboard = new ArrayList<>();
        KeyboardRow row = new KeyboardRow();
        row.add("Diario");
        row.add("Mensual");
        row.add("Histórico");
        keyboard.add(row);

        keyboardMarkup.setKeyboard(keyboard);
        keyboardMarkup.setResizeKeyboard(true);
        keyboardMarkup.setOneTimeKeyboard(true);
        message.setReplyMarkup(keyboardMarkup);

        try {
            execute(message);
        } catch (TelegramApiException e) { e.printStackTrace(); }
    }

    public void enviarMensaje(String texto) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText(texto);
        message.setParseMode("Markdown");
        try {
            execute(message);
        } catch (TelegramApiException e) { e.printStackTrace(); }
    }
}