
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Servidor {

    private static final Logger LOG = Logger.getLogger(Servidor.class.getName());

    private static final int PORTA = 50123;
    private static final int TAMANHO_POOL = 5;

    public static void main(String[] args) {
        ConfiguraLog.configurar(Level.INFO);

        List<Participante> participantes = new CopyOnWriteArrayList<>();

        ExecutorService pool = Executors.newFixedThreadPool(TAMANHO_POOL);

        ExecutorService fofoqueiro = Executors.newSingleThreadExecutor();

        try (ServerSocket servidor = new ServerSocket(PORTA)) {
            LOG.info("Servidor iniciado. Aguardando conexões na porta " + PORTA);

            while (true) {
                Socket socket = servidor.accept();
                LOG.fine("Nova conexão aceita de " + socket.getRemoteSocketAddress());

                pool.execute(new Participante(socket, participantes, fofoqueiro));
            }
        } catch (IOException e) {
            LOG.severe("Erro no servidor: " + e);
        } finally {
            pool.shutdown();
            fofoqueiro.shutdown();
        }
    }
}
