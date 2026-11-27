package analisador.ast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Nós da árvore sintática. Cada classe interna corresponde a uma construção da
 * linguagem e é criada por uma ação do Parser.cup.
 */
public abstract class No {
    public final int linha, coluna;

    protected No(int linha, int coluna) {
        this.linha = linha;
        this.coluna = coluna;
    }

    /** Texto do nó na árvore impressa. */
    public abstract String rotulo();

    /** Filhos na ordem em que aparecem no código-fonte. */
    public List<No> filhos() { return new ArrayList<>(); }

    protected String pos() { return "  [" + linha + ":" + coluna + "]"; }

    /** Desenha a árvore a partir deste nó. */
    public String arvore() {
        StringBuilder sb = new StringBuilder(rotulo()).append('\n');
        desenhar(this, "", sb);
        return sb.toString();
    }

    private static void desenhar(No no, String prefixo, StringBuilder sb) {
        List<No> filhos = no.filhos();
        for (int i = 0; i < filhos.size(); i++) {
            boolean ultimo = i == filhos.size() - 1;
            No f = filhos.get(i);
            sb.append(prefixo).append(ultimo ? "└── " : "├── ").append(f.rotulo()).append('\n');
            desenhar(f, prefixo + (ultimo ? "    " : "│   "), sb);
        }
    }

    private static List<No> lista(No... nos) { return new ArrayList<>(Arrays.asList(nos)); }

    // ============================== Comandos ==============================

    public static class Programa extends No {
        public final List<No> comandos;
        public Programa(List<No> comandos) { super(1, 1); this.comandos = comandos; }
        public String rotulo() { return "Programa"; }
        public List<No> filhos() { return new ArrayList<>(comandos); }
    }

    public static class Bloco extends No {
        public final List<No> comandos;
        public Bloco(List<No> comandos, int l, int c) { super(l, c); this.comandos = comandos; }
        public String rotulo() { return "Bloco" + pos(); }
        public List<No> filhos() { return new ArrayList<>(comandos); }
    }

    public static class DeclVar extends No {
        public final Tipo tipo;
        public final String nome;
        public final Expr inicial;   // null em "int x;"
        public DeclVar(Tipo tipo, String nome, Expr inicial, int l, int c) {
            super(l, c); this.tipo = tipo; this.nome = nome; this.inicial = inicial;
        }
        public String rotulo() { return "DeclVar " + nome + " : " + tipo + pos(); }
        public List<No> filhos() { return inicial == null ? new ArrayList<>() : lista(inicial); }
    }

    public static class Atribuicao extends No {
        public final String nome;
        public final Expr valor;
        public Atribuicao(String nome, Expr valor, int l, int c) { super(l, c); this.nome = nome; this.valor = valor; }
        public String rotulo() { return "Atribuição " + nome + " =" + pos(); }
        public List<No> filhos() { return lista(valor); }
    }

    public static class Se extends No {
        public final Expr condicao;
        public final Bloco entao, senao;   // senao pode ser null
        public Se(Expr condicao, Bloco entao, Bloco senao, int l, int c) {
            super(l, c); this.condicao = condicao; this.entao = entao; this.senao = senao;
        }
        public String rotulo() { return "Se" + pos(); }
        public List<No> filhos() {
            List<No> f = lista(new Grupo("Condição", condicao), new Grupo("Então", entao));
            if (senao != null) f.add(new Grupo("Senão", senao));
            return f;
        }
    }

    public static class Enquanto extends No {
        public final Expr condicao;
        public final Bloco corpo;
        public Enquanto(Expr condicao, Bloco corpo, int l, int c) { super(l, c); this.condicao = condicao; this.corpo = corpo; }
        public String rotulo() { return "Enquanto" + pos(); }
        public List<No> filhos() { return lista(new Grupo("Condição", condicao), corpo); }
    }

    public static class Escreva extends No {
        public final Expr valor;
        public Escreva(Expr valor, int l, int c) { super(l, c); this.valor = valor; }
        public String rotulo() { return "Escreva" + pos(); }
        public List<No> filhos() { return lista(valor); }
    }

    // ============================= Expressões =============================

    /** Expressão: o campo tipo é preenchido pela análise semântica. */
    public abstract static class Expr extends No {
        public Tipo tipo;
        protected Expr(int l, int c) { super(l, c); }
        protected String tipado(String texto) { return tipo == null ? texto : texto + " : " + tipo; }
    }

    public static class Binaria extends Expr {
        public final String op;
        public final Expr esq, dir;
        public Binaria(String op, Expr esq, Expr dir, int l, int c) { super(l, c); this.op = op; this.esq = esq; this.dir = dir; }
        public String rotulo() { return tipado("Op " + op); }
        public List<No> filhos() { return lista(esq, dir); }
    }

    public static class Unaria extends Expr {
        public final String op;
        public final Expr operando;
        public Unaria(String op, Expr operando, int l, int c) { super(l, c); this.op = op; this.operando = operando; }
        public String rotulo() { return tipado("Op " + op + " (unário)"); }
        public List<No> filhos() { return lista(operando); }
    }

    public static class Literal extends Expr {
        public final Object valor;
        public final Tipo tipoLiteral;
        public Literal(Object valor, Tipo tipoLiteral, int l, int c) { super(l, c); this.valor = valor; this.tipoLiteral = tipoLiteral; }
        public String rotulo() {
            String texto = valor instanceof Boolean ? ((Boolean) valor ? "verdadeiro" : "falso") : String.valueOf(valor);
            return tipado("Lit " + texto);
        }
    }

    public static class Variavel extends Expr {
        public final String nome;
        public Variavel(String nome, int l, int c) { super(l, c); this.nome = nome; }
        public String rotulo() { return tipado("Var " + nome); }
    }

    /** Chamada de função, como na AV2: soma(x, mult(y, z)). */
    public static class Chamada extends Expr {
        public final String nome;
        public final List<Expr> args;
        public Chamada(String nome, List<Expr> args, int l, int c) { super(l, c); this.nome = nome; this.args = args; }
        public String rotulo() { return tipado("Chamada " + nome); }
        public List<No> filhos() { return new ArrayList<>(args); }
    }

    /** Nó auxiliar, só para dar nome a um grupo de filhos na impressão. */
    private static class Grupo extends No {
        private final String nome;
        private final No item;
        Grupo(String nome, No item) { super(0, 0); this.nome = nome; this.item = item; }
        public String rotulo() { return nome; }
        public List<No> filhos() { return lista(item); }
    }
}
