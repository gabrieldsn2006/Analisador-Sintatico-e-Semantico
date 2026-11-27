package analisador;

import analisador.ast.No.Programa;
import analisador.semantico.AnalisadorSemantico;
import analisador.semantico.TabelaSimbolos;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java_cup.runtime.Symbol;

/**
 * Analisador integrado da linguagem Mini:
 * Lexer (JFlex) -> Parser (CUP, monta a árvore) -> AnalisadorSemantico (tabela de símbolos e tipos).
 *
 * Uso: java -jar analisador.jar [-t] arquivo.mini ...
 *      -t  lista também os tokens produzidos pelo analisador léxico
 */
public class Main {
    private static PrintStream out;

    public static void main(String[] args) throws IOException {
        out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8");
        boolean tokens = false;
        List<String> arquivos = new ArrayList<>();
        for (String a : args) {
            if (a.equals("-t")) tokens = true;
            else arquivos.add(a);
        }
        if (arquivos.isEmpty()) {
            out.println("Uso: java -jar analisador.jar [-t] arquivo.mini ...");
            System.exit(2);
        }
        boolean todosAceitos = true;
        for (String arq : arquivos) todosAceitos &= analisar(arq, tokens);
        System.exit(todosAceitos ? 0 : 1);
    }

    static boolean analisar(String caminho, boolean listarTokens) throws IOException {
        String fonte = new String(Files.readAllBytes(Paths.get(caminho)), StandardCharsets.UTF_8);
        if (fonte.startsWith("﻿")) fonte = fonte.substring(1);   // BOM do Bloco de Notas

        out.println("=".repeat(78));
        out.println(" Arquivo: " + caminho);
        out.println("=".repeat(78));

        secao("Código-fonte");
        String[] linhas = fonte.split("\r?\n", -1);
        for (int i = 0; i < linhas.length; i++)
            if (i < linhas.length - 1 || !linhas[i].isEmpty())
                out.printf("%3d | %s%n", i + 1, linhas[i]);

        if (listarTokens) {
            secao("Tokens (análise léxica)");
            Lexer lx = new Lexer(new StringReader(fonte), new Diagnosticos());
            for (Symbol t = lx.next_token(); t.sym != Sym.EOF; t = lx.next_token())
                out.printf("  %-7s %-12s %s%n", t.left + ":" + t.right, Sym.terminalNames[t.sym], t.value);
        }

        // Análise léxica + sintática: o parser pede os tokens ao lexer, um de cada vez.
        Diagnosticos diag = new Diagnosticos();
        Parser parser = new Parser(new Lexer(new StringReader(fonte), diag), diag);
        Programa programa = null;
        try {
            Symbol raiz = parser.parse();
            if (diag.quantidade(Diagnosticos.Fase.SINTATICO) == 0) programa = (Programa) raiz.value;
        } catch (Exception e) {
            diag.erro(Diagnosticos.Fase.SINTATICO, 0, 0, "falha inesperada no parser: " + e);
        }

        // Análise semântica: só roda se a árvore está completa (sem erros sintáticos).
        if (programa != null) {
            TabelaSimbolos tabela = new AnalisadorSemantico(diag).analisar(programa);
            secao("Árvore sintática (com o tipo de cada expressão)");
            out.print(programa.arvore());
            secao("Tabela de símbolos");
            out.print(tabela.formatar());
        } else {
            secao("Árvore sintática e tabela de símbolos");
            out.println("(não exibidas: há erros sintáticos, então a análise semântica não foi feita)");
        }

        secao("Erros");
        out.print(diag.formatar());

        boolean aceito = diag.total() == 0;
        out.printf("%nResultado: %s  (léxicos: %d | sintáticos: %d | semânticos: %d)%n%n",
                aceito ? "PROGRAMA ACEITO" : "PROGRAMA REJEITADO",
                diag.quantidade(Diagnosticos.Fase.LEXICO),
                diag.quantidade(Diagnosticos.Fase.SINTATICO),
                diag.quantidade(Diagnosticos.Fase.SEMANTICO));
        return aceito;
    }

    private static void secao(String titulo) {
        out.println();
        out.println("--- " + titulo + " " + "-".repeat(Math.max(3, 73 - titulo.length())));
    }
}
