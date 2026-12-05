package pt.jorges15.palavrame.jogo

import androidx.annotation.StringRes
import pt.jorges15.palavrame.R

/**
 * Um nível do jogo: número, nome (um texto da app: "Leitor atento",
 * "Attentive reader") e quantos acertos são precisos para lá chegar.
 */
data class Nivel(val numero: Int, @StringRes val nome: Int, val desde: Int)

/**
 * Os níveis, contados pelos **acertos totais**.
 *
 * Três decisões, tomadas com o Jorge:
 *
 * * **Medem o que se aprendeu, não o quanto se joga.** Os pontos misturam
 *   acertos, castigos e bónus de sequência; os acertos só contam respostas
 *   certas. Já estão guardados no progresso e vão na cópia de segurança.
 * * **Nunca descem.** Errar faz parte da repetição espaçada; perder um nível
 *   por isso seria um castigo que faz desistir. Os acertos só sobem.
 * * **Nomes ligados à leitura**, com número à frente, para se ver logo onde se
 *   está e quanto falta.
 */
object Niveis {

    val TODOS = listOf(
        Nivel(1, R.string.nivel_1, 0),
        Nivel(2, R.string.nivel_2, 10),
        Nivel(3, R.string.nivel_3, 25),
        Nivel(4, R.string.nivel_4, 50),
        Nivel(5, R.string.nivel_5, 100),
        Nivel(6, R.string.nivel_6, 200),
        Nivel(7, R.string.nivel_7, 400),
    )

    /** O nível de quem tem estes acertos. */
    fun para(acertos: Int): Nivel = TODOS.last { acertos >= it.desde }

    /** O nível seguinte, ou nulo se já se está no último. */
    fun seguinte(acertos: Int): Nivel? = TODOS.firstOrNull { it.desde > acertos }

    /** O nível novo, se a resposta fez subir; nulo se não subiu. */
    fun subiu(acertosAntes: Int, acertosDepois: Int): Nivel? =
        para(acertosDepois).takeIf { it.numero > para(acertosAntes).numero }

    /**
     * Uma palavra "que já sabes": acertada pelo menos três vezes seguidas
     * (caixa de Leitner 3 ou mais). Diz mais sobre o que se aprendeu do que
     * o total de pontos.
     */
    const val CAIXA_SABIDA = 3
}
