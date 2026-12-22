package pt.jorges15.palavrame.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pt.jorges15.palavrame.data.Candidato
import pt.jorges15.palavrame.data.Entrada
import pt.jorges15.palavrame.data.Sugestao

class HistoricoPesquisaTest {

    private fun entrada(id: Long, lemma: String) =
        Entrada(id, lemma, "substantivo", null, emptyList(), emptyList(), emptyList())

    private fun candidato(id: Long, lemma: String) = Candidato(id, lemma, "substantivo", null, null)

    private val escrito = EstadoPesquisa(
        texto = "de fa", sugestoes = listOf(Sugestao("de facto", "locucao"), Sugestao("de fachada", "locucao")),
    )
    private val lista = EstadoPesquisa(
        texto = "cantada", procurou = true, candidatos = listOf(candidato(1, "cantada"), candidato(2, "cantar")),
    )
    private fun palavra(id: Long, lemma: String) =
        EstadoPesquisa(texto = lemma, procurou = true, entrada = entrada(id, lemma), candidatos = listOf(candidato(id, lemma)))

    @Test
    fun `de uma sugestao volta-se ao que se escreveu, com as sugestoes`() {
        val h = HistoricoPesquisa()
        h.guardar(escrito, palavra(3, "de facto"))
        assertEquals(escrito, h.voltar())
        assertNull(h.voltar())
    }

    @Test
    fun `a lista de opcoes nao se perde ao seguir um sinonimo`() {
        val h = HistoricoPesquisa()
        val aberta = lista.copy(entrada = entrada(2, "cantar"))
        h.guardar(lista, aberta)
        h.guardar(aberta, palavra(9, "entoar"))
        assertEquals(aberta, h.voltar())
        assertEquals(lista, h.voltar())
    }

    @Test
    fun `o inicio vazio nao se guarda`() {
        val h = HistoricoPesquisa()
        h.guardar(EstadoPesquisa(), palavra(1, "casa"))
        assertNull(h.voltar())
    }

    @Test
    fun `um toque duplo conta uma vez`() {
        val h = HistoricoPesquisa()
        h.guardar(escrito, palavra(3, "de facto"))
        h.guardar(palavra(3, "de facto"), palavra(3, "de facto"))
        h.guardar(lista, lista)
        assertEquals(escrito, h.voltar())
        assertNull(h.voltar())
    }

    @Test
    fun `da nao encontrada volta-se ao texto escrito`() {
        val h = HistoricoPesquisa()
        val aEscrever = EstadoPesquisa(texto = "xpto")
        h.guardar(aEscrever, aEscrever.copy(procurou = true))
        assertEquals(aEscrever, h.voltar())
    }

    @Test
    fun `mudar de lingua guarda so o que se escreveu`() {
        val h = HistoricoPesquisa()
        h.guardar(escrito, palavra(3, "de facto"))
        h.guardar(palavra(3, "de facto"), palavra(4, "facto"))
        h.mudarLingua("en")
        assertEquals(EstadoPesquisa(texto = "de fa", lingua = "en"), h.voltar())
        assertNull(h.voltar())

        h.guardar(palavra(4, "facto"), palavra(5, "feito"))
        h.mudarLingua("en")
        assertNull(h.voltar())
    }
}
