package pt.jorges15.palavrame.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PalavraTocadaTest {

    private fun tocar(texto: String, em: String, lingua: String = "pt") =
        palavraTocada(texto, texto.indexOf(em), lingua)?.termo

    @Test
    fun `da a palavra inteira, em qualquer letra dela`() {
        val texto = "Que tem sono; sonolento."
        val inicio = texto.indexOf("sonolento")
        for (i in inicio..inicio + "sonolento".length) {
            assertEquals(PalavraTocada(inicio, inicio + 9, "sonolento"), palavraTocada(texto, i, "pt"))
        }
    }

    @Test
    fun `espacos, numeros e palavras curtas nao contam`() {
        assertNull(palavraTocada("casa  velha", 5, "pt"))
        assertNull(tocar("Obra de 1913.", "1913"))
        assertNull(tocar("Obra de 1913.", "de"))
        assertNull(palavraTocada("", 0, "pt"))
    }

    @Test
    fun `em portugues o pronome sai do verbo`() {
        assertEquals("diz", tocar("Diz-se do que é áspero", "iz-se")?.lowercase())
        assertEquals("dar", tocar("dar-lhes forma", "dar"))
        assertEquals("fazê", tocar("para fazê-lo", "fazê"))
    }

    @Test
    fun `as palavras compostas ficam inteiras`() {
        assertEquals("guarda-chuva", tocar("Um guarda-chuva velho", "chuva"))
        assertEquals("d’água", tocar("Queda d’água", "água"))
        assertEquals("passers-by", tocar("Among passers-by", "passers", "en"))
        assertEquals("person's", tocar("A person's home", "person", "en"))
    }
}
