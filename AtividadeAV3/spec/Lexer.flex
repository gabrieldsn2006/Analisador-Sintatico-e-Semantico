/*
 * Analisador léxico da linguagem Mini (AV3).
 *
 * Evolução do ChamadaFuncao.flex da AV2. Lá o lexer reconhecia ID, "(", ")" e ","
 * e ele mesmo simulava o autômato com pilha. Aqui ele reconhece também palavras
 * reservadas, números, operadores, chaves e ";", e só entrega os tokens ao parser
 * gerado pelo CUP (opção %cup), que passou a fazer o papel do autômato.
 * Cada token leva sua linha e coluna (Symbol.left = linha, Symbol.right = coluna).
 */
package analisador;

import java_cup.runtime.Symbol;

%%

%class Lexer
%public
%unicode
%cupsym Sym
%cup
%line
%column

%{
  private Diagnosticos diag = new Diagnosticos();

  public Lexer(java.io.Reader entrada, Diagnosticos diag) {
    this(entrada);
    this.diag = diag;
  }

  /* linhas e colunas começam em 1 nas mensagens */
  private Symbol token(int tipo)               { return token(tipo, yytext()); }
  private Symbol token(int tipo, Object valor) { return new Symbol(tipo, yyline + 1, yycolumn + 1, valor); }

  private void erro(String msg) { diag.erro(Diagnosticos.Fase.LEXICO, yyline + 1, yycolumn + 1, msg); }
%}

ID     = [a-zA-Z_][a-zA-Z0-9_]*
NUM    = [0-9]+
BRANCO = [ \t\f\r\n]+

%%

/* palavras reservadas: vêm antes de {ID}, que também casaria esse texto */
"int"          { return token(Sym.INT); }
"bool"         { return token(Sym.BOOL); }
"se"           { return token(Sym.SE); }
"senao"        { return token(Sym.SENAO); }
"enquanto"     { return token(Sym.ENQUANTO); }
"escreva"      { return token(Sym.ESCREVA); }
"verdadeiro"   { return token(Sym.VERDADEIRO); }
"falso"        { return token(Sym.FALSO); }

/* operadores: "<=" vence "<" pela regra do maior casamento */
"+"            { return token(Sym.MAIS); }
"-"            { return token(Sym.MENOS); }
"*"            { return token(Sym.VEZES); }
"/"            { return token(Sym.DIVIDE); }
"=="           { return token(Sym.IGUAL); }
"!="           { return token(Sym.DIFERENTE); }
"<"            { return token(Sym.MENOR); }
"<="           { return token(Sym.MENOR_IGUAL); }
">"            { return token(Sym.MAIOR); }
">="           { return token(Sym.MAIOR_IGUAL); }
"&&"           { return token(Sym.E); }
"||"           { return token(Sym.OU); }
"!"            { return token(Sym.NAO); }
"="            { return token(Sym.ATRIB); }

/* delimitadores ("(", ")" e "," já existiam na AV2) */
"("            { return token(Sym.APAR); }
")"            { return token(Sym.FPAR); }
","            { return token(Sym.VIRGULA); }
"{"            { return token(Sym.ACHAVE); }
"}"            { return token(Sym.FCHAVE); }
";"            { return token(Sym.PV); }

{ID}           { return token(Sym.ID); }
{NUM}          { try {
                   return token(Sym.NUM, Integer.valueOf(yytext()));
                 } catch (NumberFormatException e) {
                   erro("número fora do intervalo de int: " + yytext());
                   return token(Sym.NUM, 0);
                 } }

{BRANCO}       { /* ignora */ }
"//" [^\r\n]*  { /* comentário até o fim da linha */ }

<<EOF>>        { return token(Sym.EOF, null); }

/* qualquer outro caractere: erro léxico; o caractere é descartado e a análise continua */
[^]            { erro("caractere inválido '" + yytext() + "'"); }
