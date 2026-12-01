package pt.jorges15.palavrame.data

/**
 * O nome de uma classe gramatical, que a base guarda por slug em português sem
 * acento ("nome proprio", "adverbio", "substantivo"...), nos dois
 * dicionários. Em português leva os acentos que o slug não tem; com a app em
 * inglês (`linguaDaApp` = "en", 1.32), vai em inglês. Uma classe desconhecida
 * passa como está.
 */
fun rotuloPos(pos: String, linguaDaApp: String = Lingua.PT): String =
    if (linguaDaApp == Lingua.EN) POS_EN[pos] ?: pos
    else when (pos) {
        "nome proprio" -> "nome próprio"
        "adverbio" -> "advérbio"
        "preposicao" -> "preposição"
        "conjuncao" -> "conjunção"
        "interjeicao" -> "interjeição"
        "locucao" -> "locução"
        else -> pos
    }

private val POS_EN = mapOf(
    "substantivo" to "noun",
    "nome proprio" to "proper noun",
    "verbo" to "verb",
    "adjetivo" to "adjective",
    "adverbio" to "adverb",
    "pronome" to "pronoun",
    "preposicao" to "preposition",
    "conjuncao" to "conjunction",
    "interjeicao" to "interjection",
    "locucao" to "phrase",
    "artigo" to "article",
    "numeral" to "numeral",
    "prefixo" to "prefix",
    "sufixo" to "suffix",
    "contracao" to "contraction",
    "particula" to "particle",
    "abreviatura" to "abbreviation",
    "sigla" to "acronym",
    "simbolo" to "symbol",
    "expressao" to "expression",
    "particípio" to "participle",
    "participio" to "participle",
)

/** Um candidato devolvido pela pesquisa. "cantada" pode ser mais do que um. */
data class Candidato(
    val lemmaId: Long,
    val lemma: String,
    val pos: String,
    val frequencyRank: Int?,
    /** Como a palavra foi escrita, quando difere do lema: "couberam" -> "caber". */
    val viaForma: String?,
)

data class Acecao(
    val id: Long,
    val ord: Int,
    val definicao: String,
    val dominios: List<String>,
    val fonte: String,
    val modernizada: Boolean,
    /** A classe desta aceção; nula num dicionário anterior à 1.21. */
    val pos: String? = null,
    /** "Vide ação", "O mesmo que e-mail": o lema de destino (dicionário 1.21+). */
    val remetePara: String? = null,
    /** A primeira definição do destino, para se ver sem tocar. */
    val definicaoDoDestino: String? = null,
)

data class Exemplo(
    val frase: String,
    val fonte: String,
    val referencia: String?,
    val variante: String?,
    val gerado: Boolean,
    val acecaoId: Long?,
)

/**
 * Uma palavra relacionada. `temDefinicao` diz se abri-la leva a algum lado:
 * as que não têm aceção nenhuma mostram-se mais apagadas.
 */
data class Relacionada(val lemma: String, val relacao: String, val temDefinicao: Boolean = true)

/** Uma sugestão enquanto se escreve: o lema e a classe, para a lista. */
data class Sugestao(val lemma: String, val pos: String)

/** Um "Querias dizer": o lema e a primeira definição, se houver. */
data class Parecida(val lemma: String, val definicao: String?)

/** Uma entrada completa, pronta a mostrar. */
data class Entrada(
    val lemmaId: Long,
    val lemma: String,
    val pos: String,
    val silabas: String?,
    val acecoes: List<Acecao>,
    val exemplos: List<Exemplo>,
    val relacionadas: List<Relacionada>,
    /** De que dicionário veio (`Lingua`): é a língua com que a palavra se regista. */
    val lingua: String = Lingua.PT,
) {
    /**
     * As classes da palavra, pela ordem em que se mostram: a com mais
     * aceções primeiro (empate: a que aparece primeiro). Num dicionário sem a
     * classe por aceção, só a do lema.
     */
    val classes: List<String>
        get() {
            val porAcecao = acecoes.map { it.pos ?: pos }.filter { it.isNotBlank() && it != "desconhecido" }
            if (porAcecao.isEmpty()) return listOf(pos).filter { it.isNotBlank() && it != "desconhecido" }
            val contagem = porAcecao.groupingBy { it }.eachCount()
            return porAcecao.distinct().sortedByDescending { contagem[it] }
        }

    /** Exemplos que não estão presos a nenhuma aceção (ver docs: cascata). */
    val exemplosSoltos: List<Exemplo> get() = exemplos.filter { it.acecaoId == null }

    fun exemplosDe(acecao: Acecao): List<Exemplo> =
        exemplos.filter { it.acecaoId == acecao.id }
}

data class Fonte(
    val nome: String,
    val url: String?,
    val licenca: String,
    val licencaUrl: String?,
    val atribuicao: String,
)
