package whatsut.cliente.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

import whatsut.comum.dto.RegraSucessao;

/** Criação de grupo: nome e a regra (obrigatória) do que acontece quando o admin sair. */
public final class DialogoNovoGrupo extends JDialog {

    private final TelaPrincipal tela;
    private final JTextField campoNome = new JTextField(22);
    private final ButtonGroup grupoRegras = new ButtonGroup();

    public DialogoNovoGrupo(TelaPrincipal tela) {
        super(tela, "Novo grupo", true);
        this.tela = tela;

        JPanel linhaNome = new JPanel(new BorderLayout(8, 0));
        linhaNome.add(new JLabel("Nome do grupo"), BorderLayout.WEST);
        linhaNome.add(campoNome, BorderLayout.CENTER);

        // Nenhuma opção vem marcada: o criador precisa escolher.
        JPanel regras = new JPanel(new GridLayout(0, 1, 0, 4));
        regras.setBorder(BorderFactory.createTitledBorder("Quando o admin sair do grupo"));
        for (RegraSucessao regra : RegraSucessao.values()) {
            JRadioButton opcao = new JRadioButton(regra.toString());
            opcao.setActionCommand(regra.name());
            grupoRegras.add(opcao);
            regras.add(opcao);
        }

        JButton botaoCancelar = new JButton("Cancelar");
        JButton botaoCriar = new JButton("Criar");
        botaoCancelar.addActionListener(evento -> dispose());
        botaoCriar.addActionListener(evento -> criar());
        getRootPane().setDefaultButton(botaoCriar);
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(botaoCancelar);
        botoes.add(botaoCriar);

        JPanel conteudo = new JPanel(new BorderLayout(0, 12));
        conteudo.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        conteudo.add(linhaNome, BorderLayout.NORTH);
        conteudo.add(regras, BorderLayout.CENTER);
        conteudo.add(botoes, BorderLayout.SOUTH);
        setContentPane(conteudo);
        pack();
        setLocationRelativeTo(tela);
    }

    private void criar() {
        ButtonModel opcaoEscolhida = grupoRegras.getSelection();
        // Sem escolha, vai null e o servidor responde "Escolha a regra de sucessão do admin."
        RegraSucessao regra = opcaoEscolhida == null ? null : RegraSucessao.valueOf(opcaoEscolhida.getActionCommand());
        boolean criou = ChamadaRemota.executar(this,
                () -> tela.getServico().criarGrupo(tela.getToken(), campoNome.getText(), regra));
        if (criou) {
            dispose();
        }
    }
}
