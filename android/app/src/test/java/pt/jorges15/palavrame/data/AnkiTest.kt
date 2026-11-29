package pt.jorges15.palavrame.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * O pacote para o Anki: os campos de cada nota, os cartões e o tipo de nota.
 * Um id que mude entre exportações duplica tudo no Anki; uma palavra por
 * tapar dá a resposta no cartão de a escrever. Estes testes guardam isso.
 */
class AnkiTest {

    private val ensonado = PalavraGuardada(
        lemma = "ensonado",
        livro = "Memorial do Convento",
        autor = "José Saramago",
        page = 214,
        frase = "os olhos ensonados, a ver a chuva",
    )

    private fun campo(campos: List<String>, nome: String) = campos[Anki.CAMPOS.indexOf(nome)]

    @Test
    fun `uma palavra com tudo enche os campos`() {
        val c = Anki.campos(Anki.Nota(ensonado, "adjetivo", listOf("Que tem sono.", "Sonolento.")))!!
        assertEquals(Anki.CAMPOS.size, c.size)
        assertEquals("ensonado", campo(c, "Palavra"))
        assertEquals("adjetivo", campo(c, "Classe"))
        assertEquals("<ol><li>Que tem sono.</li><li>Sonolento.</li></ol>", campo(c, "Definições"))
        assertEquals("os olhos ensonados, a ver a chuva", campo(c, "Frase"))
        assertEquals("Memorial do Convento, José Saramago, p. 214", campo(c, "Livro"))
        assertEquals("", campo(c, "O teu significado"))
    }

    @Test
    fun `a pista tapa a palavra`() {
        val p = PalavraGuardada(lemma = "esgar", significado = "Um Esgar de troça.")
        val c = Anki.campos(Anki.Nota(p, null, listOf("Gesto do rosto; esgar.", "Esgares.")))!!
        val pista = campo(c, "Pista")
        assertTrue(pista.contains("Um … de troça."))
        assertTrue(pista.contains("Gesto do rosto; …."))
        // Só a palavra inteira: "esgares" fica.
        assertTrue(pista.contains("Esgares."))
        assertFalse(Regex("\\besgar\\b", RegexOption.IGNORE_CASE).containsMatchIn(pista))
    }

    @Test
    fun `tapar respeita acentos nas fronteiras`() {
        assertEquals("… e nãoé", Anki.tapar("não e nãoé", "não"))
        assertEquals("cão", Anki.tapar("cão", "ão"))
    }

    @Test
    fun `sem significado nenhum fica de fora`() {
        val p = PalavraGuardada(lemma = "escangalhante", frase = "Uma frase.")
        assertNull(Anki.campos(Anki.Nota(p, null, emptyList())))
        assertTrue(Anki.pacote(listOf(Anki.Nota(p, null, emptyList())), 1_000L).notas.isEmpty())
    }

    @Test
    fun `marcacao no texto e escapada`() {
        val p = PalavraGuardada(lemma = "x", frase = "Disse \"<não>\"\nE foi.")
        val c = Anki.campos(Anki.Nota(p, null, listOf("Uma <b> & outra")))!!
        assertEquals("<div class=def>Uma &lt;b&gt; &amp; outra</div>", campo(c, "Definições"))
        assertEquals("Disse \"&lt;não&gt;\"<br>E foi.", campo(c, "Frase"))
    }

    @Test
    fun `cada nota da dois cartoes no baralho, com ids fixos para o Anki`() {
        val p = Anki.pacote(
            listOf(
                Anki.Nota(ensonado, "adjetivo", listOf("Que tem sono.")),
                Anki.Nota(PalavraGuardada(lemma = "real", lingua = Lingua.EN), null, listOf("Actual.")),
            ),
            agoraMs = 1_764_000_000_000L,
        )
        assertEquals(2, p.notas.size)
        assertEquals(4, p.cartoes.size)
        val nota = p.notas[0]
        assertEquals("palavra-me:ensonado", nota[1])
        assertEquals(Anki.ID_MODELO, nota[2])
        assertEquals(" palavra-me livro::Memorial_do_Convento ", nota[5])
        assertEquals(Anki.CAMPOS.size, (nota[6] as String).split('\u001f').size)
        assertEquals("palavra-me:en:real", p.notas[1][1])
        assertEquals(" palavra-me ingles ", p.notas[1][5])
        // Os cartões apontam para a nota, no baralho da Palavra-me, ord 0 e 1.
        assertEquals(listOf(0, 1), p.cartoes.filter { it[1] == nota[0] }.map { it[3] })
        assertTrue(p.cartoes.all { it[2] == Anki.ID_BARALHO })
        assertEquals(p.cartoes.size, p.cartoes.map { it[0] }.toSet().size)
        assertEquals(18, p.cartoes[0].size)
        assertEquals(11, nota.size)
        assertEquals(13, p.col.size)
    }

    @Test
    fun `soma de controlo como a do Anki`() {
        // sha1("ensonado") começa por 0x… ; o Anki guarda os 8 primeiros dígitos.
        val sha = java.security.MessageDigest.getInstance("SHA-1").digest("ensonado".toByteArray())
        val esperado = sha.joinToString("") { "%02x".format(it) }.take(8).toLong(16)
        assertEquals(esperado, Anki.somaDeControlo("ensonado"))
    }

    @Test
    fun `o tipo de nota tem os campos e os dois cartoes`() {
        val m = Anki.modelo(0)
        assertEquals("Palavra-me", m.getString("name"))
        assertEquals(Anki.ID_BARALHO, m.getLong("did"))
        val nomes = (0 until m.getJSONArray("flds").length()).map { m.getJSONArray("flds").getJSONObject(it).getString("name") }
        assertEquals(Anki.CAMPOS, nomes)
        val t = m.getJSONArray("tmpls")
        assertEquals(2, t.length())
        assertTrue(t.getJSONObject(1).getString("qfmt").contains("{{type:Palavra}}"))
        assertTrue(t.getJSONObject(1).getString("afmt").contains("{{type:Palavra}}"))
        // Todos os campos usados nos modelos existem.
        val usados = Regex("\\{\\{[#/^]?(?:type:)?([^}]+)}}").findAll(
            (0 until t.length()).joinToString { t.getJSONObject(it).let { o -> o.getString("qfmt") + o.getString("afmt") } }
        ).map { it.groupValues[1] }.toSet()
        assertTrue(usados.toString(), Anki.CAMPOS.containsAll(usados))
    }

    @Test
    fun `a colecao diz onde estao o modelo e o baralho`() {
        val col = Anki.pacote(emptyList(), 1_764_000_000_000L).col
        assertEquals(11, col[4])
        assertTrue(JSONObject(col[9] as String).has(Anki.ID_MODELO.toString()))
        assertEquals("Palavra-me", JSONObject(col[10] as String).getJSONObject(Anki.ID_BARALHO.toString()).getString("name"))
    }
}
