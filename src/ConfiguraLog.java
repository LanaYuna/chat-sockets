import java.util.logging.ConsoleHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ConfiguraLog {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static void configurar(Level nivel) {
        Logger raiz = Logger.getLogger("");

        for (Handler h : raiz.getHandlers()) {
            raiz.removeHandler(h);
        }

        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(nivel);
        console.setFormatter(new Formatter() {
            @Override
            public String format(LogRecord registro) {
                String data = LocalDateTime.now().format(FORMATO_DATA);
                return data + " " + registro.getLevel() + " " + formatMessage(registro)
                        + System.lineSeparator();
            }
        });

        raiz.addHandler(console);
        raiz.setLevel(nivel);
    }
}
