package pt.jorges15.palavrame.ui

/**
 * Por onde se andou na pesquisa, para o "retroceder" voltar sempre ao ecrã
 * anterior, como num navegador.
 *
 * Guarda o estado inteiro (o que se escreveu, as sugestões, a lista de
 * opções, a palavra aberta), e não só as palavras abertas, como até à 1.32:
 * tocar numa sugestão e voltar dava o início vazio, e era preciso escrever
 * tudo outra vez para ver as outras opções.
 *
 * Só se toca na thread principal (as mutações de estado acontecem sempre aí),
 * portanto não precisa de sincronização.
 */
internal class HistoricoPesquisa {

    private val estados = ArrayDeque<EstadoPesquisa>()

    /**
     * Guarda `atual` antes de o trocar por `novo`. O início vazio não se
     * guarda (é o fim da linha), nem um ecrã que fica igual: um toque duplo
     * não pode obrigar a retroceder duas vezes.
     */
    fun guardar(atual: EstadoPesquisa, novo: EstadoPesquisa) {
        if (atual.noInicio || mesmoEcra(atual, novo)) return
        estados.addLast(atual)
    }

    /** O ecrã anterior, que sai do histórico. Nulo se não há nenhum. */
    fun voltar(): EstadoPesquisa? = estados.removeLastOrNull()

    /**
     * Mudou-se de dicionário: as palavras e as listas visitadas são do outro
     * e esquecem-se. Fica só o que se tinha escrito, já na língua nova.
     */
    fun mudarLingua(lingua: String) {
        val escrito = estados.firstOrNull()?.takeIf { it.aMeioDeEscrever }
        estados.clear()
        escrito?.let { estados.addLast(EstadoPesquisa(texto = it.texto, lingua = lingua)) }
    }

    fun limpar() = estados.clear()

    private fun mesmoEcra(a: EstadoPesquisa, b: EstadoPesquisa): Boolean = when {
        a.lingua != b.lingua -> false
        a.entrada != null || b.entrada != null -> a.entrada?.lemmaId == b.entrada?.lemmaId
        else -> a.texto == b.texto && a.procurou == b.procurou && a.candidatos == b.candidatos
    }
}
