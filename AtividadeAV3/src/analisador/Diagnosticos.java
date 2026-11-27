package analisador;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Junta os erros das três fases, cada um com linha e coluna. */
public class Diagnosticos {

    public enum Fase {
        LEXICO("erro léxico"), SINTATICO("erro sintático"), SEMANTICO("erro semântico");

        final String descricao;
        Fase(String descricao) { this.descricao = descricao; }
    }

    private static final class Item {
        final Fase fase;
        final int linha, coluna;
        final String mensagem;
        Item(Fase fase, int linha, int coluna, String mensagem) {
            this.fase = fase; this.linha = linha; this.coluna = coluna; this.mensagem = mensagem;
        }
    }

    private final List<Item> itens = new ArrayList<>();

    public void erro(Fase fase, int linha, int coluna, String mensagem) {
        itens.add(new Item(fase, linha, coluna, mensagem));
    }

    public int quantidade(Fase fase) {
        int n = 0;
        for (Item i : itens) if (i.fase == fase) n++;
        return n;
    }

    public int total() { return itens.size(); }

    /** Lista ordenada pela posição no código. */
    public String formatar() {
        if (itens.isEmpty()) return "Nenhum erro.\n";
        List<Item> ordenados = new ArrayList<>(itens);
        ordenados.sort(Comparator.comparingInt((Item i) -> i.linha).thenComparingInt(i -> i.coluna));
        StringBuilder sb = new StringBuilder();
        for (Item i : ordenados)
            sb.append(String.format("[linha %d, coluna %d] %s: %s%n", i.linha, i.coluna, i.fase.descricao, i.mensagem));
        return sb.toString();
    }
}
