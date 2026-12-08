package cliente;

import java.awt.*;
import java.rmi.RemoteException;
import javax.swing.*;

import comum.*;
import comunicacao.*;

// Tela de login e cadastro: onde está o servidor, nome e senha.
public class TelaLogin extends JFrame {

    private final JTextField campoServidor = new JTextField("localhost", 16);
    private final JTextField campoPorta = new JTextField(String.valueOf(ConexaoRmi.PORTA_PADRAO), 16);
    private final JTextField campoNome = new JTextField(16);
    private final JPasswordField campoSenha = new JPasswordField(16);

    // Monta-se a tela de login.
    public TelaLogin() {
        super("WhatsUT · Entrar");
        JButton botaoEntrar = Visual.botaoPrincipal("Entrar");
        JButton botaoCadastrar = new JButton("Cadastrar");
        botaoEntrar.addActionListener(evento -> entrar(false));
        botaoCadastrar.addActionListener(evento -> entrar(true));
        getRootPane().setDefaultButton(botaoEntrar);
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(botaoCadastrar);
        botoes.add(botaoEntrar);
        JPanel conteudo = new JPanel(new BorderLayout(0, Visual.MARGEM));
        conteudo.setBorder(Visual.margem());
        conteudo.add(montarFormulario(), BorderLayout.CENTER);
        conteudo.add(botoes, BorderLayout.SOUTH);
        add(Visual.cabecalho("WhatsUT"), BorderLayout.NORTH);
        add(conteudo, BorderLayout.CENTER);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    // Monta-se o formulário com servidor, porta, nome e senha.
    private JPanel montarFormulario() {
        JPanel formulario = new JPanel(new GridLayout(0, 2, 8, 8));
        formulario.add(new JLabel("Servidor (IP)"));
        formulario.add(campoServidor);
        formulario.add(new JLabel("Porta"));
        formulario.add(campoPorta);
        formulario.add(new JLabel("Nome"));
        formulario.add(campoNome);
        formulario.add(new JLabel("Senha"));
        formulario.add(campoSenha);
        return formulario;
    }

    // Lê-se a tela e conecta-se ao servidor em outra thread, para a janela não travar esperando a rede.
    private void entrar(boolean cadastrarAntes) {
        int porta;
        try {
            porta = Integer.parseInt(campoPorta.getText().trim());
        } catch (NumberFormatException erro) {
            JOptionPane.showMessageDialog(this, "A porta precisa ser um número.");
            return;
        }
        String servidor = campoServidor.getText().trim();
        String nome = campoNome.getText().trim();
        String senha = new String(campoSenha.getPassword());
        TelaPrincipal telaPrincipal = new TelaPrincipal(nome);
        TelaPrincipal.executarNoServidor(this,
                () -> conectar(servidor, porta, nome, senha, cadastrarAntes, telaPrincipal));
    }

    // Procura-se o servidor, cifra-se a senha, cadastra-se (se pedido) e faz-se o login com o callback.
    private void conectar(String servidor, int porta, String nome, String senha, boolean cadastrarAntes,
                          TelaPrincipal telaPrincipal) throws RemoteException, ChatException {
        ServicoChat servico = ConexaoRmi.procurar(servidor, porta);
        byte[] senhaCifrada = Criptografia.cifrar(senha, servico.obterChavePublica());
        if (cadastrarAntes) {
            servico.cadastrar(nome, senhaCifrada);
        }
        ClienteCallback callback = new ClienteCallbackImpl(telaPrincipal);
        try {
            // O callback vai por referência: o servidor recebe um stub que aponta para este cliente.
            String token = servico.login(nome, senhaCifrada, callback);
            SwingUtilities.invokeLater(() -> abrirTelaPrincipal(telaPrincipal, servico, token, callback));
        } catch (RemoteException | ChatException erro) {
            // Não entrou: o callback sai do ar, porque o servidor nunca vai chamá-lo.
            ConexaoRmi.tirarDoAr(callback);
            throw erro;
        }
    }

    // Fecha-se o login e mostra-se a tela principal, já ligada ao servidor.
    private void abrirTelaPrincipal(TelaPrincipal telaPrincipal, ServicoChat servico, String token,
                                    ClienteCallback callback) {
        telaPrincipal.iniciar(servico, token, callback);
        dispose();
        telaPrincipal.setVisible(true);
    }

    // Abre-se a tela de login com o visual do WhatsUT.
    public static void main(String[] argumentos) {
        Visual.aplicar();
        SwingUtilities.invokeLater(() -> new TelaLogin().setVisible(true));
    }
}
