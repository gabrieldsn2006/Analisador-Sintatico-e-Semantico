package analisador.semantico;

import analisador.ast.Tipo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Uma entrada da tabela de símbolos: uma variável declarada ou uma função pré-definida. */
public class Simbolo {
    public final String nome;
    public final boolean funcao;
    public final Tipo tipo;               // tipo da variável ou tipo de retorno da função
    public final List<Tipo> parametros;   // só para funções
    public final int linha, coluna;       // posição da declaração (0 nas funções pré-definidas)

    private Simbolo(String nome, boolean funcao, Tipo tipo, List<Tipo> parametros, int linha, int coluna) {
        this.nome = nome; this.funcao = funcao; this.tipo = tipo;
        this.parametros = parametros; this.linha = linha; this.coluna = coluna;
    }

    public static Simbolo variavel(String nome, Tipo tipo, int linha, int coluna) {
        return new Simbolo(nome, false, tipo, new ArrayList<Tipo>(), linha, coluna);
    }

    public static Simbolo funcao(String nome, Tipo retorno, Tipo... parametros) {
        return new Simbolo(nome, true, retorno, Arrays.asList(parametros), 0, 0);
    }

    public String categoria() { return funcao ? "função" : "variável"; }

    /** "int" para variáveis; "(int, int) -> int" para funções. */
    public String descricaoTipo() {
        if (!funcao) return tipo.toString();
        List<String> ps = new ArrayList<>();
        for (Tipo t : parametros) ps.add(t.toString());
        return "(" + String.join(", ", ps) + ") -> " + tipo;
    }

    public String declaracao() { return funcao ? "pré-definida" : linha + ":" + coluna; }
}
