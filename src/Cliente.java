import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

public class Cliente extends JFrame {

    private static final Logger LOG = Logger.getLogger(Cliente.class.getName());
    private static final int PORTA = 50123;
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String apelido;
    private final Socket socket;
    private final ObjectOutputStream saida; 
    private final ObjectInputStream entrada;

    private final JTextArea areaMensagens = new JTextArea();   
    private final JTextArea areaDigitacao = new JTextArea(3, 30);
    private final JButton botaoEnviar = new JButton("Send");

    private volatile boolean encerrando = false;

    public Cliente(String ip, String apelido) throws IOException {
        super("Chat - " + apelido);
        this.apelido = apelido;

        LOG.fine("Conectando em " + ip + ":" + PORTA);
        socket = new Socket(ip, PORTA);

        saida = new ObjectOutputStream(socket.getOutputStream());
        saida.flush();
        entrada = new ObjectInputStream(socket.getInputStream());
        LOG.info("Conectado ao servidor como '" + apelido + "'");

        montarJanela();

        enviar(new Mensagem(Mensagem.Comando.ENTRAR, apelido, "entrou no chat"));

        Thread receptora = new Thread(this::receberMensagens, "receptora");
        receptora.setDaemon(true);
        receptora.start();
    }

    private void montarJanela() {
        areaMensagens.setEditable(false);  
        areaMensagens.setLineWrap(true);
        areaMensagens.setWrapStyleWord(true);

        areaDigitacao.setLineWrap(true);
        areaDigitacao.setWrapStyleWord(true);

        JPanel painelInferior = new JPanel(new BorderLayout(5, 5));
        painelInferior.add(new JScrollPane(areaDigitacao), BorderLayout.CENTER);
        painelInferior.add(botaoEnviar, BorderLayout.EAST);

        setLayout(new BorderLayout(5, 5));
        add(new JScrollPane(areaMensagens), BorderLayout.CENTER);
        add(painelInferior, BorderLayout.SOUTH);

        botaoEnviar.addActionListener(e -> enviarTexto());

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                sair();
            }
        });

        setSize(420, 340);
        setLocationRelativeTo(null); 
    }

    private void enviarTexto() {
        String texto = areaDigitacao.getText().trim();
        if (texto.isEmpty()) {
            return; 
        }
        try {
            enviar(new Mensagem(Mensagem.Comando.TEXTO, apelido, texto));
            areaDigitacao.setText(""); 
        } catch (IOException e) {
            LOG.severe("Falha ao enviar mensagem: " + e);
            JOptionPane.showMessageDialog(this, "Não foi possível enviar a mensagem.");
        }
    }

    private synchronized void enviar(Mensagem mensagem) throws IOException {
        LOG.fine("Enviando: " + mensagem);
        saida.writeObject(mensagem); 
        saida.flush();
        saida.reset();
    }

    private void receberMensagens() {
        try {
            while (true) {
                Mensagem msg = (Mensagem) entrada.readObject();
                LOG.fine("Recebido: " + msg);

                String linha = LocalDateTime.now().format(FORMATO_DATA)
                        + " (" + msg.getApelido() + ") - " + msg.getTexto() + "\n";

                SwingUtilities.invokeLater(() -> {
                    areaMensagens.append(linha);
                    areaMensagens.setCaretPosition(areaMensagens.getDocument().getLength());
                });
            }
        } catch (IOException | ClassNotFoundException e) {
            if (!encerrando) {
                LOG.severe("Conexão com o servidor perdida: " + e);
                SwingUtilities.invokeLater(() ->
                        areaMensagens.append("*** Conexão com o servidor perdida ***\n"));
            }
        }
    }

    private void sair() {
        encerrando = true;
        try {
            enviar(new Mensagem(Mensagem.Comando.SAIR, apelido, "##sair##"));
        } catch (IOException e) {
            LOG.warning("Não foi possível avisar o servidor da saída: " + e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException e) {
                LOG.warning("Erro ao fechar socket: " + e.getMessage());
            }
            LOG.info("Cliente encerrado.");
            dispose();
            System.exit(0);
        }
    }

    public static void main(String[] args) {
        ConfiguraLog.configurar(Level.INFO);

        if (args.length < 2) {
            LOG.severe("Uso: java -jar Cliente.jar <ip-do-servidor> <apelido>");
            System.exit(1);
        }
        String ip = args[0];
        String apelido = args[1];

        SwingUtilities.invokeLater(() -> {
            try {
                new Cliente(ip, apelido).setVisible(true);
            } catch (IOException e) {
                LOG.severe("Não foi possível conectar ao servidor: " + e);
                JOptionPane.showMessageDialog(null, "Não foi possível conectar em " + ip);
                System.exit(1);
            }
        });
    }
}
	