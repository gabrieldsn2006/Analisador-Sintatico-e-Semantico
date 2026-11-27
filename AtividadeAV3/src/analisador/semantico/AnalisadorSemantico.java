package analisador.semantico;

import analisador.Diagnosticos;
import analisador.ast.No;
import analisador.ast.No.*;
import analisador.ast.Tipo;
import java.util.ArrayList;
import java.util.List;

/**
 * Análise semântica: percorre a árvore sintática, preenche a tabela de símbolos e verifica
 *  - declarações: variável usada sem ser declarada, ou declarada duas vezes no mesmo escopo;
 *  - escopo: cada bloco de se/senao/enquanto abre um escopo novo, que some ao fechar o bloco;
 *  - tipos: atribuições, condições, operadores e argumentos das chamadas de função.
 * Cada expressão recebe um tipo (campo Expr.tipo), que aparece na árvore impressa.
 */
public class AnalisadorSemantico {
    private final Diagnosticos diag;
    private final TabelaSimbolos tabela = new TabelaSimbolos();

    public AnalisadorSemantico(Diagnosticos diag) { this.diag = diag; }

    public TabelaSimbolos analisar(Programa programa) {
        tabela.abrir("global");
        // Funções pré-definidas, para as chamadas da AV2 (ex.: soma(x, mult(y, z))).
        tabela.inserir(Simbolo.funcao("soma", Tipo.INT, Tipo.INT, Tipo.INT));
        tabela.inserir(Simbolo.funcao("mult", Tipo.INT, Tipo.INT, Tipo.INT));
        tabela.inserir(Simbolo.funcao("par", Tipo.BOOL, Tipo.INT));
        for (No c : programa.comandos) comando(c);
        tabela.fechar();
        return tabela;
    }

    // =============================== Comandos ===============================

    private void comando(No c) {
        if (c instanceof DeclVar) {
            declVar((DeclVar) c);
        } else if (c instanceof Atribuicao) {
            atribuicao((Atribuicao) c);
        } else if (c instanceof Se) {
            Se s = (Se) c;
            condicao(s.condicao, "se");
            bloco(s.entao, "se");
            if (s.senao != null) bloco(s.senao, "senao");
        } else if (c instanceof Enquanto) {
            Enquanto w = (Enquanto) c;
            condicao(w.condicao, "enquanto");
            bloco(w.corpo, "enquanto");
        } else if (c instanceof Escreva) {
            expr(((Escreva) c).valor);   // escreva aceita int ou bool
        }
    }

    private void declVar(DeclVar d) {
        // O valor inicial é analisado antes de declarar: em "int x = x + 1;" o x da direita não é o novo x.
        if (d.inicial != null) atribuivel(d.tipo, expr(d.inicial), d.nome, d);

        Simbolo existente = tabela.buscarNoEscopoAtual(d.nome);
        if (existente != null)
            erro(d, "'" + d.nome + "' já foi declarado neste escopo ("
                    + (existente.funcao ? "função pré-definida" : "linha " + existente.linha) + ")");
        else
            tabela.inserir(Simbolo.variavel(d.nome, d.tipo, d.linha, d.coluna));
    }

    private void atribuicao(Atribuicao a) {
        Tipo valor = expr(a.valor);
        Simbolo s = tabela.buscar(a.nome);
        if (s == null)      erro(a, "variável '" + a.nome + "' não declarada");
        else if (s.funcao)  erro(a, "'" + a.nome + "' é uma função e não pode receber valor");
        else                atribuivel(s.tipo, valor, a.nome, a);
    }

    private void atribuivel(Tipo variavel, Tipo valor, String nome, No onde) {
        if (valor != Tipo.ERRO && valor != variavel)
            erro(onde, "não é possível atribuir " + valor + " a '" + nome + "', que é " + variavel);
    }

    private void condicao(Expr c, String comando) {
        Tipo t = expr(c);
        if (t != Tipo.ERRO && t != Tipo.BOOL)
            erro(c, "a condição do '" + comando + "' deve ser bool, mas é " + t);
    }

    private void bloco(Bloco b, String comando) {
        tabela.abrir(comando + " (linha " + b.linha + ")");
        for (No c : b.comandos) comando(c);
        tabela.fechar();
    }

    // ============================== Expressões ==============================

    /** Calcula o tipo da expressão, guarda no nó e devolve. */
    private Tipo expr(Expr e) {
        if (e instanceof Literal)       e.tipo = ((Literal) e).tipoLiteral;
        else if (e instanceof Variavel) e.tipo = variavel((Variavel) e);
        else if (e instanceof Chamada)  e.tipo = chamada((Chamada) e);
        else if (e instanceof Unaria)   e.tipo = unaria((Unaria) e);
        else                            e.tipo = binaria((Binaria) e);
        return e.tipo;
    }

    private Tipo variavel(Variavel v) {
        Simbolo s = tabela.buscar(v.nome);
        if (s == null) {
            erro(v, "variável '" + v.nome + "' não declarada");
            return Tipo.ERRO;
        }
        if (s.funcao) {
            erro(v, "'" + v.nome + "' é uma função e não pode ser usada como valor");
            return Tipo.ERRO;
        }
        return s.tipo;
    }

    private Tipo chamada(Chamada c) {
        List<Tipo> recebidos = new ArrayList<>();
        for (Expr a : c.args) recebidos.add(expr(a));

        Simbolo s = tabela.buscar(c.nome);
        if (s == null) {
            erro(c, "função '" + c.nome + "' não declarada");
            return Tipo.ERRO;
        }
        if (!s.funcao) {
            erro(c, "'" + c.nome + "' é uma variável, não uma função");
            return Tipo.ERRO;
        }
        if (recebidos.size() != s.parametros.size()) {
            erro(c, "'" + c.nome + "' espera " + s.parametros.size() + " argumento(s), mas recebeu " + recebidos.size());
        } else {
            for (int i = 0; i < recebidos.size(); i++) {
                Tipo recebido = recebidos.get(i), esperado = s.parametros.get(i);
                if (recebido != Tipo.ERRO && recebido != esperado)
                    erro(c.args.get(i), "argumento " + (i + 1) + " de '" + c.nome + "' deve ser "
                                        + esperado + ", mas é " + recebido);
            }
        }
        return s.tipo;
    }

    private Tipo unaria(Unaria u) {
        Tipo esperado = u.op.equals("!") ? Tipo.BOOL : Tipo.INT;
        Tipo t = expr(u.operando);
        if (t != Tipo.ERRO && t != esperado)
            erro(u, "operador '" + u.op + "' exige " + esperado + ", mas recebeu " + t);
        return esperado;
    }

    /** O tipo do resultado depende só do operador, mesmo que um operando tenha erro. */
    private Tipo binaria(Binaria b) {
        Tipo esq = expr(b.esq), dir = expr(b.dir);
        switch (b.op) {
            case "+": case "-": case "*": case "/":
                operandos(b, esq, dir, Tipo.INT);
                return Tipo.INT;
            case "<": case "<=": case ">": case ">=":
                operandos(b, esq, dir, Tipo.INT);
                return Tipo.BOOL;
            case "&&": case "||":
                operandos(b, esq, dir, Tipo.BOOL);
                return Tipo.BOOL;
            default:   // "==" e "!=": qualquer tipo, desde que os dois lados sejam iguais
                if (esq != Tipo.ERRO && dir != Tipo.ERRO && esq != dir)
                    erro(b, "operador '" + b.op + "' compara tipos diferentes: " + esq + " e " + dir);
                return Tipo.BOOL;
        }
    }

    private void operandos(Binaria b, Tipo esq, Tipo dir, Tipo esperado) {
        boolean esqErrado = esq != Tipo.ERRO && esq != esperado;
        boolean dirErrado = dir != Tipo.ERRO && dir != esperado;
        if (esqErrado || dirErrado)
            erro(b, "operador '" + b.op + "' exige operandos " + esperado + ", mas recebeu " + esq + " e " + dir);
    }

    private void erro(No onde, String msg) {
        diag.erro(Diagnosticos.Fase.SEMANTICO, onde.linha, onde.coluna, msg);
    }
}
