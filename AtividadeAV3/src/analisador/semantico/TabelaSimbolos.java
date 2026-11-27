package analisador.semantico;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabela de símbolos com escopos aninhados.
 * Uma pilha guarda os escopos abertos (o topo é o atual) e a busca de um nome
 * sobe do escopo atual até o global. Os escopos já fechados ficam guardados em
 * 'todos' para a tabela poder ser exibida no final.
 */
public class TabelaSimbolos {

    /** Um escopo: o global ou o bloco de um se/senao/enquanto. */
    private static class Escopo {
        final String nome;
        final int nivel;
        final Escopo pai;
        final Map<String, Simbolo> simbolos = new LinkedHashMap<>();
        Escopo(String nome, int nivel, Escopo pai) { this.nome = nome; this.nivel = nivel; this.pai = pai; }
    }

    private final Deque<Escopo> pilha = new ArrayDeque<>();
    private final List<Escopo> todos = new ArrayList<>();

    public void abrir(String nome) {
        Escopo e = new Escopo(nome, pilha.size(), pilha.peek());
        pilha.push(e);
        todos.add(e);
    }

    public void fechar() { pilha.pop(); }

    /** Insere no escopo atual (quem chama já verificou que o nome está livre). */
    public void inserir(Simbolo s) { pilha.peek().simbolos.put(s.nome, s); }

    public Simbolo buscarNoEscopoAtual(String nome) { return pilha.peek().simbolos.get(nome); }

    /** Busca do escopo mais interno para o mais externo. */
    public Simbolo buscar(String nome) {
        for (Escopo e = pilha.peek(); e != null; e = e.pai) {
            Simbolo s = e.simbolos.get(nome);
            if (s != null) return s;
        }
        return null;
    }

    /** Tabela em texto, agrupada por escopo na ordem em que os escopos foram abertos. */
    public String formatar() {
        String[] cab = {"#", "Nome", "Categoria", "Tipo", "Escopo", "Nível", "Declaração"};
        List<String[]> linhas = new ArrayList<>();
        int n = 1;
        for (Escopo e : todos)
            for (Simbolo s : e.simbolos.values())
                linhas.add(new String[] {
                    String.valueOf(n++), s.nome, s.categoria(), s.descricaoTipo(),
                    e.nome, String.valueOf(e.nivel), s.declaracao()
                });

        int[] larg = new int[cab.length];
        for (int i = 0; i < cab.length; i++) larg[i] = cab[i].length();
        for (String[] l : linhas)
            for (int i = 0; i < l.length; i++) larg[i] = Math.max(larg[i], l[i].length());

        StringBuilder sb = new StringBuilder();
        linha(sb, cab, larg);
        for (int i = 0; i < larg.length; i++) sb.append(i == 0 ? "" : "-+-").append("-".repeat(larg[i]));
        sb.append('\n');
        for (String[] l : linhas) linha(sb, l, larg);
        return sb.toString();
    }

    private static void linha(StringBuilder sb, String[] cols, int[] larg) {
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(" | ");
            sb.append(cols[i]);
            if (i < cols.length - 1) sb.append(" ".repeat(larg[i] - cols[i].length()));
        }
        sb.append('\n');
    }
}
