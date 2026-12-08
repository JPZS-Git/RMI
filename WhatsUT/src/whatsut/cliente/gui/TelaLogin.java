package whatsut.cliente.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;

import whatsut.Aparencia;
import whatsut.cliente.SessaoCliente;
import whatsut.cliente.rede.ConexaoServidor;
import whatsut.comum.ServicoChat;

/** Tela de entrada: onde está o servidor, nome e senha; Entrar ou Cadastrar. */
public final class TelaLogin extends JFrame {

    private final JTextField campoServidor = new JTextField("localhost");
    private final SpinnerNumberModel modeloPorta = new SpinnerNumberModel(ServicoChat.PORTA_PADRAO, 1, 65535, 1);
    private final JTextField campoNome = new JTextField(16);
    private final JPasswordField campoSenha = new JPasswordField();

    public TelaLogin() {
        super("WhatsUT — Entrar");
        JLabel titulo = new JLabel("WhatsUT", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 30f));
        titulo.setForeground(Aparencia.COR_DESTAQUE);
        JLabel subtitulo = new JLabel("Chat em Java RMI", SwingConstants.CENTER);
        subtitulo.setForeground(Aparencia.COR_OFFLINE);
        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.add(titulo, BorderLayout.NORTH);
        cabecalho.add(subtitulo, BorderLayout.SOUTH);

        JSpinner campoPorta = new JSpinner(modeloPorta);
        campoPorta.setEditor(new JSpinner.NumberEditor(campoPorta, "#")); // sem separador de milhar

        JPanel formulario = new JPanel(new GridLayout(0, 2, 8, 8));
        formulario.add(new JLabel("IP do servidor"));
        formulario.add(campoServidor);
        formulario.add(new JLabel("Porta do servidor"));
        formulario.add(campoPorta);
        formulario.add(new JLabel("Nome"));
        formulario.add(campoNome);
        formulario.add(new JLabel("Senha"));
        formulario.add(campoSenha);

        JButton botaoCadastrar = new JButton("Cadastrar");
        JButton botaoEntrar = new JButton("Entrar");
        botaoCadastrar.addActionListener(evento -> entrar(true));
        botaoEntrar.addActionListener(evento -> entrar(false));
        getRootPane().setDefaultButton(botaoEntrar); // Enter = Entrar
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(botaoCadastrar);
        botoes.add(botaoEntrar);

        JPanel conteudo = new JPanel(new BorderLayout(0, 16));
        conteudo.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        conteudo.add(cabecalho, BorderLayout.NORTH);
        conteudo.add(formulario, BorderLayout.CENTER);
        conteudo.add(botoes, BorderLayout.SOUTH);
        setContentPane(conteudo);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void entrar(boolean novoCadastro) {
        String servidor = campoServidor.getText().trim();
        int porta = modeloPorta.getNumber().intValue();
        String nome = campoNome.getText().trim();
        String senha = new String(campoSenha.getPassword());
        // A tela principal já é o ouvinte do callback criado no login.
        TelaPrincipal telaPrincipal = new TelaPrincipal();
        SessaoCliente sessao = ChamadaRemota.consultar(this, () -> ConexaoServidor.entrar(
                ConexaoServidor.localizar(servidor, porta), nome, senha, novoCadastro, telaPrincipal));
        if (sessao != null && telaPrincipal.iniciar(sessao)) {
            dispose();
            telaPrincipal.setVisible(true);
        }
    }
}
