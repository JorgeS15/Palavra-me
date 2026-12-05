package pt.jorges15.palavrame.jogo

import pt.jorges15.palavrame.data.Lingua
import pt.jorges15.palavrame.data.Texto
import kotlin.random.Random

/**
 * Uma palavra da coleção pronta a entrar no jogo.
 *
 * A definição já vem escolhida e possivelmente juntada — ver
 * `definicaoParaJogo`. Aqui o gerador só decide quem joga contra quem.
 */
data class Candidata(
    val lemma: String,
    val pos: String,
    val definicao: String,
    val livro: String? = null,
    val frase: String? = null,
    val autor: String? = null,
    val page: Int? = null,
    /** A língua da palavra: as distrações são sempre da mesma. */
    val lingua: String = Lingua.PT,
)

data class Pergunta(
    val lemma: String,
    val pos: String,
    /** Três definições, já baralhadas. */
    val opcoes: List<String>,
    /**
     * A palavra que cada opção define, alinhada com `opcoes`. Serve para
     * revelar, depois de responder, de que palavra era cada distração — assim
     * a pergunta ensina três palavras e não só uma. A da opção certa é o
     * próprio `lemma`.
     */
    val lemasOpcoes: List<String>,
    val indiceCerto: Int,
    val livro: String?,
    val frase: String?,
    val lingua: String = Lingua.PT,
) {
    val definicaoCerta: String get() = opcoes[indiceCerto]
}

/**
 * Constrói perguntas de escolha múltipla a partir da coleção do utilizador.
 *
 * Sem Android nenhum, de propósito: é a peça onde está o maior risco do modo
 * jogo, e é a única que se pode verificar sem instalar nada.
 *
 * A regra que atravessa tudo: **mais vale não fazer a pergunta do que fazer
 * uma pergunta má.** Uma pergunta que se acerta por eliminação — porque a
 * resposta certa é a mais comprida, ou a única do assunto — ensina a
 * eliminar, não ensina a palavra.
 */
object Perguntas {

    // --- escrever a palavra (1.22) ----------------------------------------

    /**
     * A partir de que caixa se pode pedir para escrever a palavra: só nas que
     * já se acertaram algumas vezes. Escrever é mais difícil do que
     * reconhecer, e pedi-lo a uma palavra nova era desanimar.
     */
    const val CAIXA_PARA_ESCREVER = 2

    /**
     * Esta pergunta pede para escrever a palavra? Com a opção ligada, numa
     * palavra já acertada e de uma só palavra (as locuções ficam de escolha
     * múltipla), em metade das vezes: a escolha múltipla continua a aparecer.
     */
    fun pedeEscrita(ligado: Boolean, caixa: Int, lemma: String, aleatorio: Random): Boolean =
        ligado && caixa >= CAIXA_PARA_ESCREVER && lemma.none { it.isWhitespace() } &&
            aleatorio.nextBoolean()

    /**
     * A resposta escrita está certa? Sem contar acentos nem maiúsculas: quem
     * escreve "laconico" sabe a palavra. A grafia certa mostra-se depois (ver
     * `grafiaDiferente`).
     */
    fun escritaCerta(escrito: String, lemma: String): Boolean {
        val e = Texto.normalizar(escrito)
        return e.isNotEmpty() && e == Texto.normalizar(lemma)
    }

    /** Certa, mas escrita de outra maneira ("laconico" para "lacónico"). */
    fun grafiaDiferente(escrito: String, lemma: String): Boolean =
        escritaCerta(escrito, lemma) && escrito.trim().lowercase() != lemma.lowercase()

    /** A pista: a primeira letra e o tamanho ("Começa por "l", 8 letras"). */
    fun pista(t: pt.jorges15.palavrame.Textos, lemma: String): String {
        val primeira = lemma.first().lowercase()
        val letras = lemma.count { it.isLetter() }
        return if (letras == 1) t.s(pt.jorges15.palavrame.R.string.pista_1_letra, primeira)
        else t.s(pt.jorges15.palavrame.R.string.pista_letras, primeira, letras)
    }

    /** Uma definição curta demais não dá pergunta: a certa salta à vista. */
    const val MIN_CARACTERES = 25

    /** Quanto pode uma distração ser mais curta ou mais longa do que a certa. */
    private const val RACIO_COMPRIMENTO = 2.5

    /** Acima disto, duas definições dizem o mesmo e a pergunta é injusta. */
    private const val MAX_SEMELHANCA = 0.34

    /**
     * A partir de quantas palavras a coleção se basta a si própria.
     *
     * Abaixo disto as distrações repetir-se-iam de tal maneira que se
     * acertaria por eliminação, e completam-se com o dicionário.
     */
    const val COLECAO_AUTOSSUFICIENTE = 15

    /**
     * Junta as aceções de uma palavra numa definição utilizável.
     *
     * O Dicionário Aberto escreve muitas entradas como palavras soltas
     * (*"Magro."*, *"Pálido."*), e cada uma delas sozinha é curta demais
     * para jogar. Juntá-las é fiel à fonte — é assim que 1913 as apresenta —
     * e produz uma definição com corpo.
     *
     * **Junta-se sempre a partir da primeira**, nunca se salta à procura de
     * uma aceção comprida. A versão anterior escolhia a primeira aceção com
     * 25 caracteres ou mais, e isso escolhia o sentido errado sempre que os
     * sentidos correntes eram curtos: para `deferente`, cujas aceções são
     * *"que defere"*, *"gentil, cortês"* e *"Que condescende."*, saltava para
     * a quarta — *"Diz-se de cada um dos vasos excretores dos testículos"* —
     * e perguntava anatomia a quem tinha encontrado a palavra a significar
     * cortesia. As primeiras aceções são as principais; é por aí que se
     * começa.
     */
    fun definicaoParaJogo(acecoes: List<String>, lemma: String? = null): String? {
        // As remissões ("Vide ação") não são definições: saltam-se. Juntadas
        // às outras davam opções como "Vide ação; modo de actuar", que
        // entregavam a resposta a quem lia, e o `revelaOLema` não apanha
        // "ação" a partir de "acção".
        val definicoes = acecoes.filterNot(::eRemissao)
        // Com o lema, tira-se primeiro de cada aceção o pedaço que o nomeia
        // ("Que periclita" em `periclitante`), e só depois se junta. Se se
        // tirasse depois de juntar, "Que está em perigo; que periclita" ficava
        // curta de mais e a palavra perdia-se, quando a aceção seguinte ("Que
        // decai de maneira perigosa") servia perfeitamente.
        val alvo = lemma?.let { Texto.normalizar(it) }?.takeIf { it.length >= 3 }
        val limpas = definicoes
            .map { a -> if (alvo == null) a.trim() else retirarPedacos(a.trim(), alvo) }
            .filter { it.isNotEmpty() }
        if (limpas.isEmpty()) return null

        // A principal, quando já se basta a si própria.
        if (limpas.first().length >= MIN_CARACTERES) return limpas.first()

        val juntas = StringBuilder()
        for (a in limpas) {
            val pedaco = a.trimEnd('.', ';', ',', ' ')
            if (pedaco.isEmpty()) continue
            if (juntas.isEmpty()) {
                juntas.append(maiusculaInicial(pedaco))
            } else {
                // "Magro; pálido; amortecido." e não "Magro. Pálido.
                // Amortecido." nem "Magro Pálido Amortecido": são sentidos
                // da mesma palavra, e o ponto e vírgula é o que os separa
                // num dicionário.
                juntas.append("; ").append(minusculaInicial(pedaco))
            }
            if (juntas.length >= MIN_CARACTERES) break
        }
        if (juntas.length < MIN_CARACTERES) return null
        return juntas.append('.').toString()
    }

    /**
     * A aceção é só uma remissão para outra palavra?
     *
     * Três formas na base: "Vide ação" e "V. rhizophoráceas." (Dicionário
     * Aberto, quase sempre grafias anteriores ao acordo ortográfico) e "Ver
     * bulevar" (Wikcionário). As duas primeiras nunca são definições. A
     * terceira só conta quando é "Ver" seguido de uma palavra (com, quando
     * muito, uma nota entre parênteses), porque há definições a sério que
     * começam pelo verbo: "Ver com atenção".
     */
    fun eRemissao(acecao: String): Boolean {
        val t = acecao.trim()
        return REMISSAO.containsMatchIn(t) || REMISSAO_VER.matches(t)
    }

    /**
     * A remissão aponta para a própria palavra? "lacónico: Vide lacónico",
     * "Abril: Vide abril", "alcalóide: Vide alcaloide": 284 casos na base de
     * 2026-11-04, quase todos variantes de grafia que, sem acentos nem
     * maiúsculas, são a mesma palavra. Não levam a lado nenhum (a pesquisa
     * do alvo dá a mesma entrada), por isso não se mostram.
     */
    fun eAutoRemissao(acecao: String, lemma: String): Boolean {
        if (!eRemissao(acecao)) return false
        val alvo = ALVO.find(acecao.trim())?.groupValues?.get(1) ?: return false
        return Texto.normalizar(alvo) == Texto.normalizar(lemma)
    }

    private val ALVO =
        Regex("""^(?:vide|v\.|ver)\s+(.+?)\s*(?:\([^)]*\))?\s*\.?$""", RegexOption.IGNORE_CASE)

    private val REMISSAO = Regex("""^(vide|v\.)\s+\S""", RegexOption.IGNORE_CASE)
    private val REMISSAO_VER =
        Regex("""^ver\s+[^\s,;.()]+\s*(\([^)]*\))?\s*\.?$""", RegexOption.IGNORE_CASE)

    /**
     * Desmaiuscula a inicial de uma aceção que vai entrar a meio de outra.
     *
     * Só quando é maiúscula de início de frase — `Pálido` -> `pálido`. Uma
     * sigla ou um nome próprio em maiúsculas fica como está.
     */
    private fun minusculaInicial(texto: String): String {
        if (texto.length < 2) return texto
        if (!texto[0].isUpperCase() || !texto[1].isLowerCase()) return texto
        return texto[0].lowercaseChar() + texto.substring(1)
    }

    /**
     * Gera a pergunta para `alvo`, ou `null` se não houver distrações à
     * altura.
     *
     * As candidatas a distração são ordenadas por qualidade — primeiro a
     * classe gramatical igual, depois o comprimento parecido — e só entram
     * as que passam os filtros. Sem duas, não há pergunta.
     */
    fun gerar(
        alvo: Candidata,
        outras: List<Candidata>,
        aleatorio: Random,
        /**
         * Definições do dicionário, para completar quando a coleção ainda é
         * pequena.
         *
         * Com quatro palavras registadas, as distrações seriam sempre as
         * mesmas três e ao fim de dias acertava-se por eliminação — o jogo
         * mediria memória de posição, não vocabulário. Estas entram só
         * quando faltam, e vão desaparecendo à medida que a coleção cresce.
         *
         * Note-se que a palavra da distração **nunca aparece no ecrã**, só
         * a definição. Não é preciso escolher palavras que o leitor
         * reconheça: basta que a definição seja credível.
         */
        reserva: List<Candidata> = emptyList(),
        /**
         * Sinónimos do alvo, a excluir das distrações: uma palavra com o mesmo
         * sentido pode ter uma definição diferente que escapa ao filtro de
         * semelhança e daria duas opções certas (ponto 1.7 da revisão).
         */
        sinonimosDoAlvo: Set<String> = emptySet(),
    ): Pergunta? {
        // A definição certa sem a parte que nomeia a palavra. Antes escondia-se
        // o lema com "…", mas era quase sempre a certa que o continha ("que
        // defere" passava a "que …") e as reticências denunciavam a resposta.
        // Agora tira-se o pedaço inteiro; se não sobrar definição que chegue,
        // usam-se os sinónimos; se nem isso, não se pergunta.
        val definicaoAlvo = definicaoSemOLema(alvo.definicao, alvo.lemma)
            ?: sinonimosComoDefinicao(sinonimosDoAlvo, alvo.lemma)
            ?: return null
        val certa = alvo.copy(definicao = definicaoAlvo)

        fun filtrar(lista: List<Candidata>) = lista
            .filter { it.lemma != certa.lemma }
            .filter { it.lemma !in sinonimosDoAlvo }
            // Uma distração que nomeie o alvo também perde esse pedaço, para
            // as opções serem tratadas todas da mesma maneira.
            .mapNotNull { c ->
                definicaoSemOLema(c.definicao, certa.lemma)?.let { c.copy(definicao = it) }
            }
            .filter { comprimentoCompativel(certa.definicao, it.definicao) }
            .filter { semelhanca(certa.definicao, it.definicao) <= MAX_SEMELHANCA }

        // Baralha primeiro para não escolher sempre as mesmas duas, e só
        // depois ordena pela classe gramatical — assim a preferência
        // mantém-se sem tornar a pergunta previsível.
        fun ordenar(lista: List<Candidata>) = lista
            .shuffled(aleatorio)
            .sortedByDescending { it.pos == alvo.pos && alvo.pos.isNotBlank() }

        val daColecao = ordenar(filtrar(outras))
        // O gatilho não é "não chegam para duas" — é "são sempre as mesmas".
        // Com quatro palavras registadas há sempre duas distrações
        // disponíveis, mas são as mesmas todos os dias, e ao terceiro dia
        // acerta-se por eliminação. Abaixo deste tamanho, mistura-se sempre.
        val colecaoDaMalGasta = outras.size < COLECAO_AUTOSSUFICIENTE
        val escolhidas = if (daColecao.size >= 2 && !colecaoDaMalGasta) {
            daColecao.take(2)
        } else {
            // Completa com o dicionário, evitando repetir definições. Uma
            // da coleção e uma do dicionário é a mistura preferida: revisita
            // uma palavra registada e mantém a variedade.
            val jaUsadas = daColecao.map { it.definicao }.toSet() + certa.definicao
            val doDicionario = ordenar(filtrar(reserva))
                .filter { it.definicao !in jaUsadas }
                .distinctBy { it.definicao }
            (daColecao.take(1) + doDicionario + daColecao.drop(1)).take(2)
        }
        if (escolhidas.size < 2) return null

        // Os pedaços que nomeavam o lema já saíram acima. A máscara fica só
        // como rede de segurança, e normalmente não encontra nada. Cada opção
        // guarda a sua palavra, para se revelar depois de responder.
        val baralhadas = (
            escolhidas.map { OpcaoGerada(mascararLema(it.definicao, certa.lemma), it.lemma, false) }
                + OpcaoGerada(mascararLema(certa.definicao, certa.lemma), certa.lemma, true)
            ).shuffled(aleatorio)
        return Pergunta(
            lemma = alvo.lemma,
            pos = alvo.pos,
            opcoes = baralhadas.map { it.definicao },
            lemasOpcoes = baralhadas.map { it.lema },
            indiceCerto = baralhadas.indexOfFirst { it.certa },
            livro = alvo.livro,
            frase = alvo.frase,
            lingua = alvo.lingua,
        )
    }

    /** Uma opção a caminho da pergunta: o texto (já mascarado), a palavra que
     *  define, e se é a resposta certa. */
    private data class OpcaoGerada(val definicao: String, val lema: String, val certa: Boolean)

    private val PALAVRA = Regex("\\p{L}[\\p{L}\\p{N}'\\-]*")

    /**
     * Esconde o lema — e as flexões da mesma raiz — numa opção antes de a
     * mostrar. Uma definição que nomeia a própria palavra (*"...da espécie
     * Lasiommata megera"*) entregava a resposta a quem só tinha de escolher a
     * opção onde a palavra aparecia. O lema já está no topo do ecrã; na
     * definição não faz falta, e vale mais um "…" do que uma resposta grátis.
     */
    internal fun mascararLema(texto: String, lemma: String): String {
        val alvo = Texto.normalizar(lemma)
        if (alvo.length < 3) return texto
        return PALAVRA.replace(texto) { m ->
            if (revelaOLema(Texto.normalizar(m.value), alvo)) "…" else m.value
        }
    }

    /**
     * A definição sem os pedaços que nomeiam o lema, ou nulo se o que sobra
     * não chega para uma opção.
     *
     * Parte-se nos separadores de sentido (`;` e fim de frase) e deitam-se
     * fora os pedaços onde aparece o lema ou uma palavra da mesma raiz:
     * "Que defere; gentil, cortês." fica "Gentil, cortês.". Quando nada é
     * tirado, o texto volta exatamente como estava.
     */
    internal fun definicaoSemOLema(texto: String, lemma: String): String? {
        val alvo = Texto.normalizar(lemma)
        val limpo = if (alvo.length < 3) texto else retirarPedacos(texto, alvo)
        return limpo.takeIf { it.length >= MIN_CARACTERES }
    }

    private val SEPARADOR = Regex(";|\\.(?=\\s|$)")

    private fun retirarPedacos(texto: String, alvo: String): String {
        val pedacos = texto.split(SEPARADOR).map { it.trim() }.filter { it.isNotEmpty() }
        fun revela(p: String) = PALAVRA.findAll(p).any { revelaOLema(Texto.normalizar(it.value), alvo) }
        if (pedacos.none(::revela)) return texto
        val ficam = pedacos.filterNot(::revela)
        if (ficam.isEmpty()) return ""
        return ficam.mapIndexed { i, p -> if (i == 0) maiusculaInicial(p) else minusculaInicial(p) }
            .joinToString("; ") + "."
    }

    /**
     * Os sinónimos do alvo escritos como uma definição de 1913 ("Júbilo;
     * regozijo; alegria."), para quando a definição, sem a parte que nomeava a
     * palavra, já não chega. É o mesmo feitio das definições curtas do
     * Dicionário Aberto, por isso não destoa das outras opções. Ficam de fora
     * os sinónimos da mesma raiz, que voltariam a denunciar a resposta.
     */
    internal fun sinonimosComoDefinicao(sinonimos: Collection<String>, lemma: String): String? {
        val alvo = Texto.normalizar(lemma)
        val uteis = sinonimos
            .filter { !revelaOLema(Texto.normalizar(it), alvo) }
            .take(5)
        if (uteis.isEmpty()) return null
        val texto = uteis.mapIndexed { i, s -> if (i == 0) maiusculaInicial(s) else s }
            .joinToString("; ") + "."
        return texto.takeIf { it.length >= MIN_CARACTERES }
    }

    private fun maiusculaInicial(texto: String): String =
        if (texto.isEmpty()) texto else texto[0].uppercaseChar() + texto.substring(1)

    /**
     * Uma palavra da definição denuncia o lema? Sim se for o lema, ou uma
     * palavra que partilha com ele uma raiz longa — megera/megeras,
     * cantar/cantará. Exige-se raiz comum de cinco letras para não esconder
     * palavras só por partilharem um início curto (casa/casaco).
     */
    private fun revelaOLema(palavra: String, lema: String): Boolean {
        if (palavra == lema) return true
        if (lema.length < 5 || palavra.length < 5) return false
        var i = 0
        val n = minOf(lema.length, palavra.length)
        while (i < n && lema[i] == palavra[i]) i++
        return i >= 5
    }

    private fun comprimentoCompativel(certa: String, distracao: String): Boolean {
        if (distracao.length < MIN_CARACTERES) return false
        val maior = maxOf(certa.length, distracao.length).toDouble()
        val menor = minOf(certa.length, distracao.length).toDouble()
        return maior / menor <= RACIO_COMPRIMENTO
    }

    /**
     * Semelhança entre duas definições, por palavras significativas.
     *
     * Serve para rejeitar distrações que dizem o mesmo que a resposta
     * certa: *"livro antigo e raro"* contra *"livro velho e de pouco
     * valor"* seria uma pergunta sem resposta correta defensável. As
     * palavras gramaticais são ignoradas, senão duas definições quaisquer
     * pareceriam parecidas por partilharem "de" e "que".
     */
    internal fun semelhanca(a: String, b: String): Double {
        val pa = significativas(a)
        val pb = significativas(b)
        if (pa.isEmpty() || pb.isEmpty()) return 0.0
        val comuns = pa.intersect(pb).size.toDouble()
        return comuns / minOf(pa.size, pb.size)
    }

    private val VAZIAS = setOf(
        "a", "o", "as", "os", "um", "uma", "uns", "umas", "de", "do", "da",
        "dos", "das", "em", "no", "na", "nos", "nas", "por", "para", "com",
        "sem", "que", "se", "e", "ou", "ao", "aos", "à", "às", "é", "ser",
        "seu", "sua", "ter", "mais", "muito", "como", "qual", "cujo", "seja",
    )

    private fun significativas(texto: String): Set<String> =
        texto.lowercase()
            .split(Regex("[^\\p{L}\\p{N}-]+"))
            .filter { it.length > 2 && it !in VAZIAS }
            .toSet()
}
