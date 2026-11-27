package analisador.ast;

/**
 * Tipos da linguagem Mini. ERRO marca uma expressão que já teve erro reportado:
 * ele é aceito em qualquer lugar, para um erro não gerar outros em cascata.
 */
public enum Tipo {
    INT("int"), BOOL("bool"), ERRO("<erro>");

    private final String nome;
    Tipo(String nome) { this.nome = nome; }

    @Override
    public String toString() { return nome; }
}
