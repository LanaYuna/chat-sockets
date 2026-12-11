
import java.io.IOException;
import java.util.List;
import java.util.logging.Logger;

public class ServicoMensagem implements Runnable {

    private static final Logger LOG = Logger.getLogger(ServicoMensagem.class.getName());

    private final Mensagem mensagem;
 
    private final List<Participante> participantes;

    public ServicoMensagem(Mensagem mensagem, List<Participante> participantes) {
        this.mensagem = mensagem;
        this.participantes = participantes;
    }

    @Override
    public void run() {
        LOG.fine("(" + mensagem.getApelido() + ") - " + mensagem.getTexto());

        for (Participante p : participantes) {
            try {
                p.enviar(mensagem);
            } catch (IOException e) {
                LOG.warning("Falha ao enviar para " + p.getApelido() + ": " + e.getMessage());
            }
        }
    }
}
