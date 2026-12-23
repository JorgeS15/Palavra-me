package pt.jorges15.palavrame.ui

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import pt.jorges15.palavrame.data.Acecao
import pt.jorges15.palavrame.data.Lingua
import pt.jorges15.palavrame.data.UtilizadorDb

/** O que só se vê com o ViewModel e a base a sério: pesquisas em curso e correções. */
@RunWith(AndroidJUnit4::class)
class PesquisaViewModelTest {

    private val instr = InstrumentationRegistry.getInstrumentation()
    private val db = Room.inMemoryDatabaseBuilder(instr.targetContext, UtilizadorDb::class.java).build()

    /** Sem dicionário, mas a demorar a responder: é a demora que interessa. */
    private val vm = PesquisaViewModel(
        obterDicionario = { Thread.sleep(300); null },
        utilizador = db,
        obterLinguas = { Lingua.todas },
    )

    @After
    fun fechar() = db.close()

    private fun noEcra(f: () -> Unit) = instr.runOnMainSync(f)
    private fun esperar() { Thread.sleep(2500); instr.waitForIdleSync() }

    @Test
    fun escreverCancelaAPesquisaEmCurso() {
        noEcra { vm.procurar("lenta") }
        Thread.sleep(100)
        noEcra { vm.escrever("nova") }
        esperar()
        assertEquals("nova", vm.estado.value.texto)
        assertFalse(vm.estado.value.procurou)
    }

    @Test
    fun aUltimaPesquisaGanha() {
        noEcra { vm.procurar("primeira") }
        Thread.sleep(400)
        noEcra { vm.procurar("segunda") }
        esperar()
        assertEquals("segunda", vm.estado.value.texto)
        assertTrue(vm.estado.value.procurou)
    }

    @Test
    fun limparEMudarDeLinguaCancelam() {
        noEcra { vm.procurar("lenta"); vm.limpar() }
        esperar()
        assertTrue(vm.estado.value.noInicio)
        noEcra { vm.procurar("lenta"); vm.escolherLingua(Lingua.EN) }
        esperar()
        assertEquals(Lingua.EN, vm.estado.value.lingua)
        assertFalse(vm.estado.value.procurou)
    }

    @Test
    fun guardarUmaCorrecaoAcertaAsOutras() = runBlocking {
        fun a(ord: Int, texto: String) = Acecao(ord.toLong(), ord, texto, emptyList(), "Wiktionary", false)
        val velhas = listOf(a(0, "First."), a(1, "Second."))
        vm.guardarCorrecao("bleak", Lingua.EN, velhas[0], velhas, null, "um")
        vm.guardarCorrecao("bleak", Lingua.EN, velhas[1], velhas, null, "dois")
        // O dicionário novo numera de 1: a segunda não pode apagar a primeira.
        val novas = listOf(a(1, "First."), a(2, "Second."))
        vm.guardarCorrecao("bleak", Lingua.EN, novas[0], novas, null, "um, melhor")
        val guardadas = db.correcoes().daPalavra("bleak", Lingua.EN).first()
        assertEquals(listOf(1 to "um, melhor", 2 to "dois"), guardadas.map { it.acecaoOrd to it.texto })
        vm.guardarCorrecao("bleak", Lingua.EN, novas[1], novas, null, null)
        assertEquals(1, db.correcoes().daPalavraAgora("bleak", Lingua.EN).size)
    }
}
