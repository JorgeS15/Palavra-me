package pt.jorges15.palavrame.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A que aceção pertence cada correção, quando o dicionário muda. */
class CorrecoesTest {

    private fun acecao(ord: Int, definicao: String) =
        Acecao(ord.toLong(), ord, definicao, emptyList(), "Wikcionário", false)

    private fun correcao(id: Long, ord: Int, definicao: String, texto: String = "t$id") =
        CorrecaoGuardada(id = id, lemma = "manga", acecaoOrd = ord, acecaoTexto = definicao, texto = texto, criadaEm = 0)

    @Test
    fun `com o mesmo dicionario fica no mesmo sitio`() {
        val c = correcao(1, 2, "Fruto.")
        assertEquals(mapOf(2 to c), emparelharCorrecoes(listOf(c), listOf(acecao(1, "Parte da roupa."), acecao(2, "Fruto."))))
    }

    @Test
    fun `segue a definicao quando os numeros mudam`() {
        // O inglês numerava de 0 até à 1.33.0; passou a numerar de 1.
        val a = correcao(1, 0, "Fruto.")
        val b = correcao(2, 1, "Parte da roupa.")
        val novas = listOf(acecao(1, "Fruto."), acecao(2, "Parte da roupa."))
        assertEquals(mapOf(1 to a, 2 to b), emparelharCorrecoes(listOf(a, b), novas))
    }

    @Test
    fun `uma definicao que desapareceu nao vai para outra`() {
        val c = correcao(1, 1, "Fraseado de 1913.")
        assertTrue(emparelharCorrecoes(listOf(c), listOf(acecao(1, "Fruto."))).isEmpty())
    }

    @Test
    fun `sem o texto guardado vale o numero`() {
        val c = correcao(1, 1, "")
        assertEquals(mapOf(1 to c), emparelharCorrecoes(listOf(c), listOf(acecao(1, "Fruto."))))
    }

    @Test
    fun `duas acecoes com o mesmo texto desempatam pelo numero`() {
        val a = correcao(1, 1, "Fruto.")
        val b = correcao(2, 2, "Fruto.")
        val r = emparelharCorrecoes(listOf(b, a), listOf(acecao(1, "Fruto."), acecao(2, "Fruto.")))
        assertEquals(a, r[1])
        assertEquals(b, r[2])
    }

    @Test
    fun `guardar nao apaga a correcao que tinha esse numero`() {
        val antiga = correcao(1, 1, "Já não existe.")
        val fruto = correcao(2, 2, "Fruto.")
        val r = realinharCorrecoes(listOf(antiga, fruto), listOf(acecao(1, "Roupa."), acecao(2, "Animal."), acecao(3, "Fruto.")), 1)
        assertEquals(listOf(1L, 2L), r.map { it.id })
        assertEquals(3, r[1].acecaoOrd)
        assertTrue(r[0].acecaoOrd !in 1..3)
        assertEquals(2, r.map { it.acecaoOrd }.toSet().size)
    }

    @Test
    fun `da copia entra a de outra definicao com o mesmo numero`() {
        val daqui = listOf(correcao(1, 1, "Fruto."))
        assertEquals(2, correcaoAJuntar(daqui, correcao(9, 1, "Roupa."))?.acecaoOrd)
        assertNull(correcaoAJuntar(daqui, correcao(9, 4, "Fruto.")))
        assertEquals(3, correcaoAJuntar(daqui, correcao(9, 3, "Roupa."))?.acecaoOrd)
        assertNull(correcaoAJuntar(daqui, correcao(9, 1, "")))
    }
}
