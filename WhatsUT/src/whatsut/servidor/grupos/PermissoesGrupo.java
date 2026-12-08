package whatsut.servidor.grupos;

import whatsut.comum.ChatException;
import whatsut.servidor.modelo.Grupo;

/** Quem pode fazer o quê em um grupo; cada verificação lança ChatException quando não pode. */
public class PermissoesGrupo {

    public static void exigirAtivo(Grupo grupo) throws ChatException {
        if (grupo.isEliminado()) {
            throw new ChatException("O grupo " + grupo.getNome() + " foi eliminado.");
        }
    }

    public static void exigirMembro(Grupo grupo, String usuario) throws ChatException {
        if (!grupo.isMembro(usuario)) {
            throw new ChatException(usuario + " não participa do grupo " + grupo.getNome() + ".");
        }
    }

    public static void exigirAdmin(Grupo grupo, String usuario) throws ChatException {
        if (!usuario.equals(grupo.getAdmin())) {
            throw new ChatException("Só o admin do grupo pode fazer isso.");
        }
    }

    /** Alvo de exclusão pelo admin: membro que não é o próprio admin. */
    public static void exigirMembroComum(Grupo grupo, String usuario) throws ChatException {
        exigirMembro(grupo, usuario);
        if (usuario.equals(grupo.getAdmin())) {
            throw new ChatException("O admin não pode ser excluído; para deixar o grupo, ele usa Sair.");
        }
    }
}
