# AV3: Analisador léxico, sintático e semântico da linguagem Mini (JFlex + CUP)

Evolução da AV2 (`AtividadeAV2/`). Lá, um lexer JFlex simulava à mão um autômato com pilha que
reconhecia chamadas de função como `soma(x, mult(y,z))`. Aqui o lexer entrega os tokens a um parser
LALR(1) gerado pelo CUP. A chamada de função virou uma regra da gramática de uma mini-linguagem
com variáveis `int`/`bool`, expressões, `se`/`senao` e `enquanto`. O parser monta a árvore
sintática, e a análise semântica preenche a tabela de símbolos e verifica escopo e tipos.

A versão anterior, maior (com declaração de funções, tipo `real` e avisos), está no branch git
`av3-completa`.

## Estrutura

| Caminho | Conteúdo |
|---|---|
| `spec/Lexer.flex` | especificação léxica (JFlex) |
| `spec/Parser.cup` | gramática + ações que montam a árvore (CUP) |
| `src/analisador/Main.java` | programa principal: integra as três fases |
| `src/analisador/ast/` | nós da árvore sintática (`No.java`) e tipos (`Tipo.java`) |
| `src/analisador/semantico/` | tabela de símbolos e analisador semântico |
| `testes/validos/`, `testes/invalidos/` | programas de teste (`.mini`) |
| `saidas/` | saída do analisador para cada teste |
| `lib/` | JFlex 1.9.1 e CUP 11b |

## Como executar (Windows, JDK 11 ou superior)

```bat
build.bat                                :: gera Lexer/Parser, compila e monta analisador.jar
run.bat                                  :: roda todos os testes e grava saidas\*.txt
run.bat testes\validos\01_basico.mini    :: analisa um arquivo
run.bat -t testes\validos\01_basico.mini :: -t lista também os tokens
```

`analisador.jar` já inclui o runtime do CUP e roda sozinho (`java -jar analisador.jar arquivo.mini`).
Os arquivos gerados pelo JFlex e pelo CUP ficam em `gerado/analisador/` (Lexer.java, Parser.java, Sym.java).
