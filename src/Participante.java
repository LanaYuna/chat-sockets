
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.logging.Logger;

public class Participante implements Runnable {

    private static final Logger LOG = Logger.getLogger(Participante.class.getName());

    private final Socket socket;                      
    private final List<Participante> participantes;  
    private final ExecutorService fofoqueiro;         

    private ObjectOutputStream saida;                
    private ObjectInputStream entrada;          
    private volatile String apelido = "desconhecido"; 

    public Participante(Socket socket, List<Participante> participantes, ExecutorService fofoqueiro) {
        this.socket = socket;
        this.participantes = participantes;
        this.fofoqueiro = fofoqueiro;
    }

    public String getApelido() {
        return apelido;
    }

    @Override
    public void run() {
        boolean entrou = false;

        try {
            saida = new ObjectOutputStream(socket.getOutputStream());
            saida.flush();
            entrada = new ObjectInputStream(socket.getInputStream());

            participantes.add(this);
            LOG.info("Participante conectado: " + socket.getRemoteSocketAddress());

            while (true) {
                Mensagem msg = (Mensagem) entrada.readObject();
                LOG.fine("Recebido: " + msg);

                if (msg.getComando() == Mensagem.Comando.SAIR || "##sair##".equals(msg.getTexto())) {
                    break;
                }

                if (msg.getComando() == Mensagem.Comando.ENTRAR) {
                    apelido = msg.getApelido();
                    entrou = true;
                }

                fofoqueiro.execute(new ServicoMensagem(msg, participantes));
            }

        } catch (EOFException | SocketException e) {

            LOG.info("Conexão encerrada por " + apelido + ": " + e.getMessage());
        } catch (IOException | ClassNotFoundException e) {
            LOG.severe("Erro na comunicação com " + apelido + ": " + e);
        } finally {
            participantes.remove(this);
            fechar();
            if (entrou) {
                try {
                    fofoqueiro.execute(new ServicoMensagem(
                            new Mensagem(Mensagem.Comando.SAIR, apelido, "saiu do chat"), participantes));
                } catch (RejectedExecutionException e) {

                }
            }
            LOG.info("Participante finalizado: " + apelido);
        }
    }


    public synchronized void enviar(Mensagem mensagem) throws IOException {
        saida.writeObject(mensagem); 
        saida.flush();      
        saida.reset();
    }

    private void fechar() {
        try {
            socket.close();
        } catch (IOException e) {
            LOG.warning("Erro ao fechar socket de " + apelido + ": " + e.getMessage());
        }
    }
}
