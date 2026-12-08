package whatsut.cliente.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.SwingConstants;

import whatsut.Aparencia;
import whatsut.comum.dto.Arquivo;
import whatsut.comum.dto.ArquivoInfo;
import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.Mensagem;

/** Conversa aberta (privada ou de grupo): mensagens, campo de texto e arquivos. */
public final class PainelConversa extends JPanel {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final TelaPrincipal tela;
    private final JLabel rotuloTitulo = new JLabel();
    private final JLabel rotuloDetalhe = new JLabel(" ");
    private final DefaultListModel<Mensagem> modeloMensagens = new DefaultListModel<>();
    private final JList<Mensagem> listaMensagens = new JList<>(modeloMensagens);
    private final JTextField campoTexto = new JTextField();
    private final JButton botaoEnviar = new JButton("Enviar");
    private final JButton botaoArquivo = new JButton("Enviar arquivo...");
    // Nome do outro usuário ou do grupo; null quando nenhuma conversa está aberta.
    private String destino;
    private boolean conversaDeGrupo;

    public PainelConversa(TelaPrincipal tela) {
        super(new BorderLayout(0, 8));
        this.tela = tela;
        rotuloTitulo.setFont(rotuloTitulo.getFont().deriveFont(Font.BOLD, 18f));
        rotuloDetalhe.setForeground(Aparencia.COR_OFFLINE);
        listaMensagens.setCellRenderer(new RenderizadorMensagem());

        JButton botaoBaixar = new JButton("Baixar arquivo selecionado");
        botaoBaixar.addActionListener(evento -> baixar());
        campoTexto.addActionListener(evento -> enviar()); // Enter envia
        botaoEnviar.addActionListener(evento -> enviar());
        botaoArquivo.addActionListener(evento -> enviarArquivo());

        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.add(rotuloTitulo, BorderLayout.NORTH);
        cabecalho.add(rotuloDetalhe, BorderLayout.SOUTH);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(botaoBaixar);
        botoes.add(botaoArquivo);
        botoes.add(botaoEnviar);
        JPanel rodape = new JPanel(new BorderLayout(0, 8));
        rodape.add(campoTexto, BorderLayout.CENTER);
        rodape.add(botoes, BorderLayout.SOUTH);

        add(cabecalho, BorderLayout.NORTH);
        add(new JScrollPane(listaMensagens), BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
        mostrarAviso("Selecione um usuário ou um grupo");
    }

    public void abrirPrivada(String outroUsuario, boolean podeEnviar, List<Mensagem> historico) {
        destino = outroUsuario;
        conversaDeGrupo = false;
        rotuloTitulo.setText(outroUsuario);
        botaoArquivo.setVisible(true); // arquivos só no chat privado
        mostrarHistorico(historico);
        definirSituacaoPrivada(podeEnviar);
    }

    public void abrirGrupo(GrupoInfo grupo, List<Mensagem> historico) {
        destino = grupo.getNome();
        conversaDeGrupo = true;
        botaoArquivo.setVisible(false);
        mostrarHistorico(historico);
        atualizarGrupo(grupo);
    }

    /** A conversa privada fica só leitura quando o outro usuário é banido. */
    private void definirSituacaoPrivada(boolean podeEnviar) {
        rotuloDetalhe.setText(podeEnviar ? "Conversa privada" : "Somente leitura: o usuário foi banido");
        habilitarEnvio(podeEnviar);
    }

    public void atualizarGrupo(GrupoInfo grupo) {
        rotuloTitulo.setText(grupo.getNome());
        rotuloDetalhe.setText(grupo.isEliminado()
                ? "Grupo eliminado: somente leitura"
                : "Admin: " + grupo.getAdmin() + "  ·  " + grupo.getMembros().size() + " membros"
                        + (grupo.podeEnviar() ? "" : "  ·  somente leitura"));
        habilitarEnvio(grupo.podeEnviar());
    }

    /** Fecha a conversa e mostra só um texto (ex.: "Selecione um usuário"). */
    public void mostrarAviso(String texto) {
        destino = null;
        rotuloTitulo.setText(texto);
        rotuloDetalhe.setText(" ");
        modeloMensagens.clear();
        botaoArquivo.setVisible(false);
        habilitarEnvio(false);
    }

    /** Grupo de que o usuário não participa: fica aberto para mostrar a conversa assim que ele for aceito. */
    public void mostrarGrupoSemAcesso(String nomeGrupo) {
        mostrarAviso("Você não participa de " + nomeGrupo + ": use \"Pedir entrada\"");
        destino = nomeGrupo;
        conversaDeGrupo = true;
    }

    public boolean estaAberta(Mensagem mensagem) {
        boolean mensagemDeGrupo = mensagem.getTipo() != Mensagem.Tipo.PRIVADA;
        return destino != null && conversaDeGrupo == mensagemDeGrupo
                && destino.equals(tela.nomeDaConversa(mensagem));
    }

    public boolean estaAberta(String nome, boolean deGrupo) {
        return destino != null && conversaDeGrupo == deGrupo && destino.equals(nome);
    }

    public void adicionar(Mensagem mensagem) {
        modeloMensagens.addElement(mensagem);
        listaMensagens.ensureIndexIsVisible(modeloMensagens.size() - 1);
    }

    private void mostrarHistorico(List<Mensagem> historico) {
        modeloMensagens.clear();
        modeloMensagens.addAll(historico);
        if (!historico.isEmpty()) {
            listaMensagens.ensureIndexIsVisible(historico.size() - 1);
        }
    }

    private void habilitarEnvio(boolean podeEnviar) {
        campoTexto.setEnabled(podeEnviar);
        botaoEnviar.setEnabled(podeEnviar);
        botaoArquivo.setEnabled(podeEnviar);
        campoTexto.putClientProperty("JTextField.placeholderText", podeEnviar ? "Digite uma mensagem" : "Somente leitura");
    }

    private void enviar() {
        String texto = campoTexto.getText();
        boolean enviou = ChamadaRemota.executar(tela, () -> {
            if (conversaDeGrupo) {
                tela.getServico().enviarGrupo(tela.getToken(), destino, texto);
            } else {
                tela.getServico().enviarPrivado(tela.getToken(), destino, texto);
            }
        });
        // A mensagem aparece quando o servidor a devolve pelo callback, já com o horário dele.
        if (enviou) {
            campoTexto.setText("");
        }
    }

    private void enviarArquivo() {
        JFileChooser seletor = new JFileChooser();
        if (seletor.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File escolhido = seletor.getSelectedFile();
        byte[] conteudo;
        try {
            conteudo = Files.readAllBytes(escolhido.toPath());
        } catch (IOException erro) {
            JOptionPane.showMessageDialog(this, "Não foi possível ler o arquivo.", "Erro", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Arquivo arquivo = new Arquivo(escolhido.getName(), conteudo);
        ChamadaRemota.executar(tela, () -> tela.getServico().enviarArquivo(tela.getToken(), destino, arquivo));
    }

    /** Se o arquivo chegou pelo callback, usa a cópia local; senão, pede ao servidor. */
    private void baixar() {
        Mensagem mensagem = listaMensagens.getSelectedValue();
        if (mensagem == null || !mensagem.temAnexo()) {
            JOptionPane.showMessageDialog(this, "Selecione uma mensagem com arquivo.");
            return;
        }
        ArquivoInfo descricao = mensagem.getAnexo();
        Arquivo arquivo = tela.arquivoRecebido(descricao.getId());
        if (arquivo == null) {
            arquivo = ChamadaRemota.consultar(tela,
                    () -> tela.getServico().baixarArquivo(tela.getToken(), descricao.getId()));
        }
        if (arquivo != null) {
            salvar(arquivo);
        }
    }

    private void salvar(Arquivo arquivo) {
        JFileChooser seletor = new JFileChooser();
        seletor.setSelectedFile(new File(arquivo.getNome()));
        if (seletor.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Files.write(seletor.getSelectedFile().toPath(), arquivo.getConteudo());
        } catch (IOException erro) {
            JOptionPane.showMessageDialog(this, "Não foi possível salvar o arquivo.", "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Aviso no centro, em cinza; minhas mensagens à direita; as dos outros à esquerda. */
    private final class RenderizadorMensagem implements ListCellRenderer<Mensagem> {

        private final DefaultListCellRenderer padrao = new DefaultListCellRenderer();

        @Override
        public Component getListCellRendererComponent(JList<? extends Mensagem> lista, Mensagem mensagem, int indice,
                                                      boolean selecionado, boolean comFoco) {
            padrao.getListCellRendererComponent(lista, formatar(mensagem), indice, selecionado, comFoco);
            padrao.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            padrao.setFont(lista.getFont());
            if (mensagem.getTipo() == Mensagem.Tipo.AVISO) {
                padrao.setHorizontalAlignment(SwingConstants.CENTER);
                padrao.setFont(lista.getFont().deriveFont(Font.ITALIC));
                padrao.setForeground(Aparencia.COR_OFFLINE);
            } else {
                boolean minha = tela.isEu(mensagem.getRemetente());
                padrao.setHorizontalAlignment(minha ? SwingConstants.RIGHT : SwingConstants.LEFT);
                if (minha && !selecionado) {
                    padrao.setBackground(Aparencia.COR_MINHA_MENSAGEM);
                }
            }
            return padrao;
        }

        private String formatar(Mensagem mensagem) {
            if (mensagem.getTipo() == Mensagem.Tipo.AVISO) {
                return "— " + mensagem.getTexto() + " —";
            }
            String conteudo = mensagem.temAnexo()
                    ? "[arquivo] " + mensagem.getAnexo().getNome()
                            + " (" + ArquivoInfo.formatarTamanho(mensagem.getAnexo().getTamanho()) + ")"
                    : mensagem.getTexto();
            return "[" + mensagem.getDataHora().format(FORMATO_HORA) + "] " + mensagem.getRemetente() + ": " + conteudo;
        }
    }
}
