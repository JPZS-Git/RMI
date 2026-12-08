package whatsut.servidor.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.rmi.RemoteException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import whatsut.Aparencia;
import whatsut.comum.ServicoChat;
import whatsut.servidor.ConfiguracaoServidor;
import whatsut.servidor.rmi.ServidorRMI;

/** Porta, IP e limite de arquivo, com os botões Iniciar e Parar. */
public final class PainelConfiguracao extends JPanel {

    private final ServidorRMI servidor;
    private final ConfiguracaoServidor configuracao;
    private final SpinnerNumberModel modeloPorta = new SpinnerNumberModel(ServicoChat.PORTA_PADRAO, 1, 65535, 1);
    private final SpinnerNumberModel modeloLimiteMb = new SpinnerNumberModel(5, 1, 100, 1);
    private final JSpinner campoPorta = new JSpinner(modeloPorta);
    private final JTextField campoIp = new JTextField();
    private final JButton botaoIniciar = new JButton("Iniciar");
    private final JButton botaoParar = new JButton("Parar");
    private final JLabel rotuloEstado = new JLabel();
    private boolean rodando;

    public PainelConfiguracao(ServidorRMI servidor, ConfiguracaoServidor configuracao) {
        super(new BorderLayout(0, 10));
        this.servidor = servidor;
        this.configuracao = configuracao;
        setBorder(BorderFactory.createTitledBorder("Configuração"));

        campoPorta.setEditor(new JSpinner.NumberEditor(campoPorta, "#")); // sem separador de milhar
        campoIp.putClientProperty("JTextField.placeholderText", "automático"); // texto de dica do FlatLaf
        JSpinner campoLimite = new JSpinner(modeloLimiteMb);
        // O limite vale na hora, mesmo com o servidor rodando.
        campoLimite.addChangeListener(evento ->
                configuracao.setLimiteArquivoBytes(modeloLimiteMb.getNumber().longValue() * 1024 * 1024));

        JPanel formulario = new JPanel(new GridLayout(0, 2, 8, 8));
        formulario.add(new JLabel("Porta"));
        formulario.add(campoPorta);
        formulario.add(new JLabel("IP do servidor"));
        formulario.add(campoIp);
        formulario.add(new JLabel("Limite de arquivo (MB)"));
        formulario.add(campoLimite);

        botaoIniciar.addActionListener(evento -> iniciar());
        botaoParar.addActionListener(evento -> parar());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(botaoParar);
        botoes.add(botaoIniciar);

        add(rotuloEstado, BorderLayout.NORTH);
        add(formulario, BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);
        definirRodando(false);
    }

    /** Usado ao fechar a janela: os clientes são avisados antes de o programa terminar. */
    public void pararSeEstiverRodando() {
        if (rodando) {
            parar();
        }
    }

    private void iniciar() {
        configuracao.setPorta(modeloPorta.getNumber().intValue());
        configuracao.setIp(campoIp.getText());
        try {
            servidor.iniciar();
            definirRodando(true);
        } catch (RemoteException erro) {
            JOptionPane.showMessageDialog(this, "Não foi possível iniciar: " + erro.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void parar() {
        try {
            servidor.parar();
        } catch (RemoteException erro) {
            JOptionPane.showMessageDialog(this, "Erro ao parar: " + erro.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
        definirRodando(false);
    }

    /** Porta e IP só podem mudar com o servidor parado. */
    private void definirRodando(boolean rodando) {
        this.rodando = rodando;
        campoPorta.setEnabled(!rodando);
        campoIp.setEnabled(!rodando);
        botaoIniciar.setEnabled(!rodando);
        botaoParar.setEnabled(rodando);
        rotuloEstado.setText(rodando ? "● Rodando na porta " + configuracao.getPorta() : "● Parado");
        rotuloEstado.setForeground(rodando ? Aparencia.COR_ONLINE : Aparencia.COR_OFFLINE);
    }
}
