package pt.jorges15.palavrame

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.jorges15.palavrame.data.Leitura
import pt.jorges15.palavrame.ui.TextosLivros
import pt.jorges15.palavrame.ui.textoDaLeitura
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * A app em duas línguas (1.32): um texto que falte numa delas, ou com outros
 * `%1$s`, só se via a correr nessa língua (ou rebentava a formatar).
 */
class TextosTest {

    private val pt = TextosDeTeste.ler(File("src/main/res/values-pt/strings.xml"))
    private val en = TextosDeTeste.ler(File("src/main/res/values/strings.xml"))

    @Test
    fun `as duas linguas tem os mesmos textos`() {
        assertEquals(emptySet<String>(), en.keys - pt.keys - setOf("app_name"))
        assertEquals(emptySet<String>(), pt.keys - en.keys)
    }

    @Test
    fun `e os mesmos argumentos`() {
        val arg = Regex("%\\d\\$[sd]")
        pt.forEach { (k, v) ->
            assertEquals(k, arg.findAll(v).map { it.value }.sorted().toList(),
                arg.findAll(en.getValue(k)).map { it.value }.sorted().toList())
        }
    }

    @Test
    fun `datas em ingles`() {
        val zona = ZoneOffset.UTC
        fun dia(a: Int, m: Int, d: Int) = LocalDate.of(a, m, d).atTime(12, 0).toInstant(zona).toEpochMilli()
        val t = TextosLivros(TextosDeTeste.en, java.util.Locale.ENGLISH)
        val l = Leitura(livroId = 1, iniciadaEm = dia(2026, 3, 3), terminadaEm = dia(2026, 5, 20))
        assertEquals("From March 3 to May 20, 2026", textoDaLeitura(t, l, zona))
        assertTrue(textoDaLeitura(t, Leitura(livroId = 1, iniciadaEm = dia(2026, 3, 3), parada = true), zona)
            .endsWith(", paused"))
    }
}
