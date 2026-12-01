package pt.jorges15.palavrame.jogo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * O gerador de perguntas é a peça onde está o risco do modo jogo, e a única
 * que se verifica sem instalar nada. Os textos aqui são definições reais do
 * `dicionario.db`.
 */
class PerguntasTest {

    private val macilento = Candidata(
        "macilento", "adjetivo", "Magro. Pálido. Amortecido.",
        livro = "Os Maias", frase = "Tinha o rosto macilento.",
    )
    private val alfarrabio = Candidata(
        "alfarrábio", "substantivo", "livro antigo, de pouco uso ou raro",
    )
    private val enxovia = Candidata(
        "enxovia", "substantivo", "Cárcere térreo ou subterrâneo, escuro e húmido.",
    )
    private val janota = Candidata(
        "janota", "adjetivo", "diz-se do indivíduo que se veste com demasiada correção",
    )

    private val colecao = listOf(macilento, alfarrabio, enxovia, janota)

    @Test
    fun `gera tres opcoes com uma certa`() {
        val p = Perguntas.gerar(macilento, colecao, Random(1))
        assertNotNull(p)
        assertEquals(3, p!!.opcoes.size)
        assertEquals(macilento.definicao, p.definicaoCerta)
        assertEquals(3, p.opcoes.toSet().size)   // sem repetidas
    }

    @Test
    fun `leva o livro e a frase, que sao o que ancora a memoria`() {
        val p = Perguntas.gerar(macilento, colecao, Random(2))!!
        assertEquals("Os Maias", p.livro)
        assertEquals("Tinha o rosto macilento.", p.frase)
    }

    @Test
    fun `sem duas distracoes nao ha pergunta`() {
        // Uma pergunta com menos de três opções, ou com opções fracas, é
        // pior do que não perguntar nada.
        assertNull(Perguntas.gerar(macilento, listOf(macilento, alfarrabio), Random(3)))
    }

    @Test
    fun `rejeita distracao muito mais comprida, que denuncia a resposta`() {
        val comprida = Candidata(
            "verbete", "substantivo",
            "Palavra que encabeça um artigo de dicionário e que é seguida da " +
                "respetiva definição, da classe gramatical, da etimologia e, " +
                "quando os há, de exemplos de uso retirados de autores.",
        )
        // 'macilento' tem 26 caracteres; esta tem mais de 150.
        assertNull(Perguntas.gerar(macilento, listOf(alfarrabio, comprida), Random(4)))
    }

    @Test
    fun `rejeita distracao que diz o mesmo que a resposta certa`() {
        val quaseIgual = Candidata(
            "alfarrabista", "substantivo", "livro antigo, de pouco uso e raro",
        )
        assertNull(
            Perguntas.gerar(alfarrabio, listOf(quaseIgual, enxovia), Random(5))
        )
    }

    @Test
    fun `junta acecoes curtas de 1913 numa definicao com corpo`() {
        // A entrada real de 'macilento' são três palavras soltas; qualquer
        // uma sozinha seria curta demais para jogar.
        val junta = Perguntas.definicaoParaJogo(listOf("Magro.", "Pálido.", "Amortecido."))
        assertEquals("Magro; pálido; amortecido.", junta)
        assertTrue(junta!!.length >= Perguntas.MIN_CARACTERES)
    }

    @Test
    fun `usa a primeira acecao quando ela ja se basta`() {
        val d = Perguntas.definicaoParaJogo(
            listOf("Cárcere térreo ou subterrâneo, escuro e húmido.", "Curta.")
        )
        assertEquals("Cárcere térreo ou subterrâneo, escuro e húmido.", d)
    }

    @Test
    fun `nunca salta a acecao principal para ir buscar uma mais longa`() {
        // A regressão do 'deferente', encontrada a jogar com a coleção real.
        //
        // As aceções correntes são todas curtas e a quarta — anatómica — era
        // a única com 25 caracteres. O jogo perguntava os canais deferentes a
        // quem tinha encontrado a palavra num romance a significar cortesia.
        val d = Perguntas.definicaoParaJogo(
            listOf(
                "que defere",
                "gentil, cortês",
                "Que condescende.",
                "Diz-se de cada um dos vasos excretores dos testículos.",
            )
        )
        assertEquals("Que defere; gentil, cortês.", d)
        assertTrue("não pode ir parar à anatomia", !d!!.contains("testículos"))
    }

    @Test
    fun `sigla a meio nao perde as maiusculas`() {
        val d = Perguntas.definicaoParaJogo(listOf("Sigla.", "ADN nuclear e que se transmite."))
        assertEquals("Sigla; ADN nuclear e que se transmite.", d)
    }

    @Test
    fun `palavra sem definicao utilizavel fica de fora, em silencio`() {
        assertNull(Perguntas.definicaoParaJogo(emptyList()))
        assertNull(Perguntas.definicaoParaJogo(listOf("Cão.")))
    }

    @Test
    fun `a posicao da resposta certa varia`() {
        val posicoes = (1..40).map {
            Perguntas.gerar(macilento, colecao, Random(it))!!.indiceCerto
        }.toSet()
        // Se a certa saísse sempre no mesmo sítio, bastava aprender o sítio.
        assertTrue("a certa sai sempre em ${posicoes}", posicoes.size >= 2)
    }

    @Test
    fun `a opcao nao mostra o proprio lema`() {
        // O caso real: a definição de 'megera' acabava em "...da espécie
        // Lasiommata megera", e bastava procurar a opção onde a palavra
        // estava.
        val d = "Mulher de mau génio; da espécie Lasiommata megera."
        val m = Perguntas.mascararLema(d, "megera")
        assertTrue("não pode conter o lema: $m", !m.lowercase().contains("megera"))
        assertTrue("devia mascarar algo: $m", m.contains("…"))
    }

    @Test
    fun `a mascara apanha flexoes da mesma raiz`() {
        val m = Perguntas.mascararLema("As megeras gritavam à janela.", "megera")
        assertTrue("flexão não mascarada: $m", !m.lowercase().contains("megera"))
        assertTrue("não devia mexer no resto: $m", m.contains("janela"))
    }

    @Test
    fun `a mascara nao mexe onde o lema nao aparece`() {
        val d = "Magro. Pálido. Amortecido."
        assertEquals(d, Perguntas.mascararLema(d, "macilento"))
    }

    @Test
    fun `a mascara nao esconde palavras de raiz curta parecida`() {
        // 'casa' não deve esconder 'casaco' só por partilharem 'casa'.
        val m = Perguntas.mascararLema("Peça de vestuário; casaco.", "casa")
        assertTrue("escondeu de mais: $m", m.contains("casaco"))
    }

    @Test
    fun `cada opcao sabe de que palavra e`() {
        val p = Perguntas.gerar(macilento, colecao, Random(3))!!
        assertEquals(p.opcoes.size, p.lemasOpcoes.size)
        // A palavra da opção certa é o lema da pergunta.
        assertEquals(macilento.lemma, p.lemasOpcoes[p.indiceCerto])
        // As outras são as palavras das distrações, vindas da coleção.
        val lemasColecao = colecao.map { it.lemma }
        p.lemasOpcoes.forEachIndexed { i, lema ->
            if (i != p.indiceCerto) assertTrue("distração desconhecida: $lema", lema in lemasColecao)
        }
    }

    @Test
    fun `a opcao certa gerada nunca contem o lema`() {
        val megera = Candidata(
            "megera", "substantivo",
            "Mulher perversa e de mau génio; da espécie Lasiommata megera.",
        )
        val p = Perguntas.gerar(megera, colecao, Random(7))!!
        assertTrue(
            "a certa mostra o lema: ${p.definicaoCerta}",
            !p.definicaoCerta.lowercase().contains("megera"),
        )
    }

    @Test
    fun `um sinonimo do alvo nao entra nas distracoes`() {
        // 'sonolento' é sinónimo de 'ensonado' mas a definição é redigida de
        // forma diferente — passaria o filtro de semelhança e daria uma
        // pergunta com duas opções certas. A exclusão por sinónimo trava isso.
        val ensonado = Candidata(
            "ensonado", "adjetivo", "Que tem sono; com vontade de dormir.",
        )
        val sonolento = Candidata(
            "sonolento", "adjetivo",
            "Diz-se de quem cabeceia e mal mantém os olhos abertos.",
        )
        val p = Perguntas.gerar(
            ensonado,
            outras = listOf(sonolento, alfarrabio, enxovia, janota),
            aleatorio = Random(1),
            sinonimosDoAlvo = setOf("sonolento"),
        )
        assertNotNull(p)
        assertTrue(
            "o sinónimo não podia ser uma opção: ${p!!.lemasOpcoes}",
            "sonolento" !in p.lemasOpcoes,
        )
    }

    @Test
    fun `a definicao salta a acecao que nomeia a palavra e junta a seguinte`() {
        // O caso real: a notificação anunciou "periclitante" e o jogo, sem
        // pergunta possível para ela, perguntou outra palavra. Tirando "Que
        // periclita" só depois de juntar, sobrava "Que está em perigo", curta
        // de mais. Tirando antes, junta-se a aceção seguinte.
        val acecoes = listOf(
            "Que está em perigo",
            "Que periclita",
            "Que decai de maneira perigosa",
            "Que periclita, que corre perigo.",
        )
        assertEquals(
            "Que está em perigo; que decai de maneira perigosa.",
            Perguntas.definicaoParaJogo(acecoes, "periclitante"),
        )
        // Sem o lema, o comportamento antigo mantém-se.
        assertEquals(
            "Que está em perigo; que periclita.",
            Perguntas.definicaoParaJogo(acecoes),
        )
    }

    @Test
    fun `tira o pedaco que nomeia a palavra em vez de mostrar reticencias`() {
        // As reticências apareciam quase sempre na opção certa e denunciavam-na.
        val deferente = Candidata(
            "deferente", "adjetivo", "Que defere; gentil, cortês e atencioso.",
        )
        val p = Perguntas.gerar(deferente, colecao, Random(4))!!
        assertEquals("Gentil, cortês e atencioso.", p.definicaoCerta)
        p.opcoes.forEach { assertTrue("ficaram reticências: $it", !it.contains("…")) }
    }

    @Test
    fun `sem definicao que sobre usa os sinonimos`() {
        val exultacao = Candidata("exultação", "substantivo", "Ato ou efeito de exultar.")
        val p = Perguntas.gerar(
            exultacao, colecao, Random(5),
            sinonimosDoAlvo = setOf("júbilo", "regozijo", "alegria"),
        )!!
        assertEquals("Júbilo; regozijo; alegria.", p.definicaoCerta)
    }

    @Test
    fun `sem definicao nem sinonimos nao ha pergunta`() {
        val exultacao = Candidata("exultação", "substantivo", "Ato ou efeito de exultar.")
        assertNull(Perguntas.gerar(exultacao, colecao, Random(6)))
    }

    @Test
    fun `definicao sem o lema fica igual quando nao ha nada a tirar`() {
        val d = "Cárcere térreo ou subterrâneo, escuro e húmido."
        assertEquals(d, Perguntas.definicaoSemOLema(d, "enxovia"))
    }

    @Test
    fun `semelhanca ignora palavras gramaticais`() {
        // Sem ignorar 'de'/'que', duas definições quaisquer pareceriam
        // parecidas e o gerador rejeitaria distrações boas.
        val baixa = Perguntas.semelhanca(
            "livro antigo, de pouco uso ou raro",
            "cárcere que fica de baixo, escuro e húmido",
        )
        assertTrue("semelhança inesperada: $baixa", baixa < 0.34)
    }

    // --- remissões ("Vide ação") -------------------------------------------

    @Test
    fun `reconhece as remissoes das tres fontes`() {
        assertTrue(Perguntas.eRemissao("Vide ação"))
        assertTrue(Perguntas.eRemissao("V. rhizophoráceas."))
        assertTrue(Perguntas.eRemissao("V. t. (e der.)"))
        assertTrue(Perguntas.eRemissao("Ver bulevar"))
        assertTrue(Perguntas.eRemissao("Ver roquefor (variedade de queijo)"))
    }

    @Test
    fun `definicoes que comecam como remissoes nao sao remissoes`() {
        assertFalse(Perguntas.eRemissao("Ver com atenção."))
        assertFalse(Perguntas.eRemissao("Videira pequena."))
        assertFalse(Perguntas.eRemissao("Vista; visão."))
    }

    @Test
    fun `o jogo nunca usa uma remissao como definicao`() {
        // "acção": a remissão vinha à frente e dava "Vide ação; modo de
        // actuar", uma opção que entregava a resposta.
        val d = Perguntas.definicaoParaJogo(
            listOf("Vide ação", "Modo de actuar; maneira de agir sobre alguma coisa."),
            "acção",
        )
        assertNotNull(d)
        assertFalse("ficou a remissão: $d", d!!.contains("Vide") || d.contains("ação;"))
    }

    @Test
    fun `palavra so com remissoes nao joga`() {
        assertNull(Perguntas.definicaoParaJogo(listOf("Vide ótimo"), "óptimo"))
    }

    @Test
    fun `remissao para a propria palavra reconhece-se, mesmo com outra grafia`() {
        assertTrue(Perguntas.eAutoRemissao("Vide lacónico", "lacónico"))
        assertTrue(Perguntas.eAutoRemissao("Vide abril", "Abril"))
        assertTrue(Perguntas.eAutoRemissao("Vide alcaloide", "alcalóide"))
        // Uma remissão para outra palavra fica: é a única pista que há.
        assertFalse(Perguntas.eAutoRemissao("Vide ação", "acção"))
        assertFalse(Perguntas.eAutoRemissao("Ver bulevar", "boulevard"))
        // E uma definição a sério nunca é remissão.
        assertFalse(Perguntas.eAutoRemissao("Que fala pouco.", "lacónico"))
    }

    // --- escrever a palavra (1.22) ------------------------------------------

    @Test
    fun `a escrita conta sem acentos nem maiusculas`() {
        assertTrue(Perguntas.escritaCerta("lacónico", "lacónico"))
        assertTrue(Perguntas.escritaCerta("  Laconico ", "lacónico"))
        assertFalse(Perguntas.escritaCerta("lacónica", "lacónico"))
        assertFalse(Perguntas.escritaCerta("", "lacónico"))
        assertFalse(Perguntas.escritaCerta("   ", "lacónico"))
    }

    @Test
    fun `certa sem acentos diz a grafia, certa igual nao`() {
        assertTrue(Perguntas.grafiaDiferente("laconico", "lacónico"))
        assertFalse(Perguntas.grafiaDiferente("Lacónico", "lacónico"))
        assertFalse(Perguntas.grafiaDiferente("outra", "lacónico"))
    }

    @Test
    fun `a pista da a primeira letra e as letras`() {
        val txPt = pt.jorges15.palavrame.TextosDeTeste.pt
        assertEquals("Começa por \"l\", 8 letras", Perguntas.pista(txPt, "lacónico"))
        assertEquals("Começa por \"g\", 11 letras", Perguntas.pista(txPt, "guarda-chuva"))
        assertEquals("Começa por \"a\", 1 letra", Perguntas.pista(txPt, "a"))
        assertEquals("Starts with \"l\", 8 letters", Perguntas.pista(pt.jorges15.palavrame.TextosDeTeste.en, "lacónico"))
    }

    @Test
    fun `so se pede escrita com a opcao ligada, a palavra ja acertada e sem espacos`() {
        val sempre = object : Random() {
            override fun nextBits(bitCount: Int) = 1
            override fun nextBoolean() = true
        }
        assertFalse(Perguntas.pedeEscrita(false, 5, "lacónico", sempre))
        assertFalse(Perguntas.pedeEscrita(true, 1, "lacónico", sempre))
        assertFalse(Perguntas.pedeEscrita(true, 5, "de facto", sempre))
        assertTrue(Perguntas.pedeEscrita(true, Perguntas.CAIXA_PARA_ESCREVER, "lacónico", sempre))
    }
}
