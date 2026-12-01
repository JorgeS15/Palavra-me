package pt.jorges15.palavrame.ui

import pt.jorges15.palavrame.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.jorges15.palavrame.data.Lingua
import pt.jorges15.palavrame.data.PalavraGuardada
import pt.jorges15.palavrame.ui.theme.Cores
import pt.jorges15.palavrame.ui.theme.Estilo
// `Livro` vive no PesquisaViewModel, no mesmo pacote — sem import.

/**
 * A folha de registo (e de edição). **Tudo é opcional menos a palavra**: quem está a
 * meio de um livro não deve ter de preencher burocracia para guardar uma
 * palavra. O livro e a frase são o que dá valor à coleção mais tarde, mas
 * exigi-los travaria o gesto que a app existe para tornar fácil.
 *
 * Por isso nenhum campo diz "(opcional)": dizê-lo em dois e não nos outros
 * insinuava que os restantes eram obrigatórios. O aviso vive aqui em cima,
 * onde não estorva ninguém.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FolhaRegistar(
    lemma: String,
    /** A língua com que a palavra se regista (a do dicionário onde foi encontrada). */
    lingua: String = Lingua.PT,
    livrosAnteriores: List<Livro> = emptyList(),
    /** Não nulo = estamos a editar um registo que já existe. */
    existente: PalavraGuardada? = null,
    /** Frase de contexto a pré-preencher (seleção vinda do leitor de e-books). */
    fraseInicial: String? = null,
    /**
     * Mostra o campo do significado próprio. Liga-se quando a palavra não está
     * no dicionário ou está lá sem definição — os casos em que faz sentido a
     * pessoa escrever o que a palavra quer dizer.
     */
    pedirSignificado: Boolean = false,
    aoCancelar: () -> Unit,
    aoGuardar: (PalavraGuardada) -> Unit,
    /** O livro que se está a ler agora, se há (1.22). */
    livroEmCurso: String? = null,
    /**
     * Marca o livro escolhido como o que se está a ler. Nulo esconde a opção
     * (na Coleção, onde isso se faz no menu do livro).
     */
    aoMarcarEmCurso: ((String) -> Unit)? = null,
) {
    // Quem está a ler um livro regista dele muitas palavras seguidas. Voltar
    // a escrever o título de cada vez é a fricção mais fácil de eliminar:
    // o último livro vem já preenchido e os anteriores estão a um toque.
    // `rememberSaveable` (com chave no lema): o que já foi escrito sobrevive a
    // rodar o telemóvel ou ao sistema recriar o processo. Perder o livro/frase
    // a meio de um registo, num diálogo com cinco campos, é a fricção que mais
    // dói. A chave no lema reinicia os campos quando se abre outra palavra.
    // Ao editar, o que já lá estava; senão o último livro usado.
    // Com um livro em curso (1.22), é esse que vem; senão o último usado.
    val livroInicial = existente?.livro
        ?: livroEmCurso
        ?: livrosAnteriores.firstOrNull()?.titulo.orEmpty()
    var livro by rememberSaveable(lemma) { mutableStateOf(livroInicial) }
    // Ao editar, o autor é o que já lá estava. Ao registar de novo, é o que
    // ficou associado ao livro pré-preenchido — se registaste dez palavras de
    // "Os Maias", não escreves "Eça de Queirós" onze vezes.
    var autor by rememberSaveable(lemma) {
        mutableStateOf(
            existente?.autor
                ?: livrosAnteriores.firstOrNull { it.titulo == livroInicial }?.autor
                ?: ""
        )
    }
    // O autor vai agarrado ao livro. Guarda-se o último autor que a app pôs
    // sozinha: enquanto a caixa tiver esse valor, mudar de livro muda também o
    // autor; se o escreveste à mão, fica como está.
    var autorAutomatico by rememberSaveable(lemma) { mutableStateOf(autor) }

    /** O autor conhecido para um título, dos livros já usados. */
    fun autorDoLivro(titulo: String): String {
        val t = titulo.trim()
        return livrosAnteriores.firstOrNull { it.titulo.equals(t, ignoreCase = true) }?.autor
            ?: ""
    }

    fun mudarLivro(novo: String) {
        livro = novo
        if (autor == autorAutomatico) {
            autor = autorDoLivro(novo)
            autorAutomatico = autor
        }
    }
    var marcarEmCurso by rememberSaveable(lemma) { mutableStateOf(false) }
    var pagina by rememberSaveable(lemma) { mutableStateOf(existente?.page?.toString().orEmpty()) }
    // A frase pré-preenche-se com a seleção do leitor, quando vem uma; ao
    // editar, é a que já lá estava.
    var frase by rememberSaveable(lemma) {
        mutableStateOf(existente?.frase ?: fraseInicial ?: "")
    }
    var nota by rememberSaveable(lemma) { mutableStateOf(existente?.note.orEmpty()) }
    var significado by rememberSaveable(lemma) { mutableStateOf(existente?.significado.orEmpty()) }
    // O campo do significado só aparece quando a palavra não tem definição.
    // Numa palavra com definição, o teu sentido ("rebarbativo" só tinha o de
    // 1913, ligado à gordura, e a leitora tinha-a lido no sentido de
    // antipático) escreve-se em "Corrigir ou acrescentar", por baixo das
    // definições (1.30; até aí era um campo recolhido aqui). Ao editar, o que
    // já lá estava guarda-se na mesma.
    // Um livro que não está entre os chips (um novo, ou um antigo que já saiu
    // da lista) escreve-se à mão, no "+ Outro".
    val chips = livrosAnteriores.take(6)
    var escreverOutro by rememberSaveable(lemma) {
        mutableStateOf(
            livroInicial.isNotBlank() &&
                chips.none { it.titulo.equals(livroInicial.trim(), ignoreCase = true) }
        )
    }

    ModalBottomSheet(
        onDismissRequest = aoCancelar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Cores.card,
        contentColor = Cores.ink,
        scrimColor = Cores.scrim,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(36.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Cores.line)
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Overline(stringResource(if (existente == null) R.string.ent_registar else R.string.ent_editar), cor = Cores.accentInk)
                Spacer(Modifier.height(4.dp))
                Text(lemma, style = Estilo.lemaFolha, color = Cores.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.reg_so_palavra),
                    style = Estilo.ajuda,
                    color = Cores.ink2,
                )
            }

            // Primeiro, quando é pedido: numa palavra que falta ao dicionário,
            // o significado é o que mais interessa guardar.
            if (pedirSignificado) {
                Column {
                    CampoFormulario(
                        stringResource(R.string.reg_significado), significado, { significado = it },
                        linhas = 2, borda = Cores.accent,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.reg_sem_definicao),
                        style = Estilo.ajuda,
                        color = Cores.ink2,
                    )
                }
            }

            Column {
                Text(stringResource(R.string.reg_livro), style = Estilo.rotulo, color = Cores.ink2)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    chips.forEach { anterior ->
                        ChipLivro(
                            anterior.titulo,
                            cor = corDoLivro(anterior.titulo),
                            ativo = !escreverOutro &&
                                livro.trim().equals(anterior.titulo, ignoreCase = true),
                            aoTocar = {
                                // Escolher um livro é dizer qual é: o autor passa
                                // a ser o desse livro (ou nenhum), sempre.
                                escreverOutro = false
                                livro = anterior.titulo
                                autor = anterior.autor.orEmpty()
                                autorAutomatico = autor
                            },
                        )
                    }
                    ChipLivro(
                        stringResource(R.string.col_sem_livro),
                        cor = Cores.ink3,
                        ativo = !escreverOutro && livro.isBlank(),
                        aoTocar = {
                            escreverOutro = false
                            livro = ""
                            if (autor == autorAutomatico) autor = ""
                            autorAutomatico = autor
                        },
                    )
                    ChipLivro(
                        stringResource(R.string.reg_outro),
                        cor = null,
                        ativo = escreverOutro,
                        aoTocar = {
                            if (!escreverOutro) {
                                escreverOutro = true
                                mudarLivro("")
                            }
                        },
                    )
                }
                if (escreverOutro) {
                    Spacer(Modifier.height(10.dp))
                    CampoFormulario(
                        null, livro, { mudarLivro(it) },
                        placeholder = stringResource(R.string.reg_titulo_livro),
                        capitalizacao = KeyboardCapitalization.Words,
                    )
                }
            }

            // stringResource(R.string.reg_estou_a_ler): a forma de chegar ao Registar com um
            // toque, para as palavras seguintes. Só para um livro escolhido
            // que ainda não é o que se está a ler.
            val tituloEscolhido = livro.trim()
            if (aoMarcarEmCurso != null && tituloEscolhido.isNotEmpty() &&
                tituloEscolhido != livroEmCurso
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { marcarEmCurso = !marcarEmCurso }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = marcarEmCurso,
                        onCheckedChange = { marcarEmCurso = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Cores.accent,
                            uncheckedColor = Cores.ink3,
                            checkmarkColor = Cores.bg,
                        ),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.reg_estou_a_ler),
                            style = Estilo.controlo.copy(fontSize = 15.sp),
                            color = Cores.ink,
                        )
                        Text(
                            stringResource(R.string.reg_vem_escolhido),
                            style = Estilo.ajuda,
                            color = Cores.ink2,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CampoFormulario(
                    stringResource(R.string.liv_campo_autor), autor, { autor = it },
                    modifier = Modifier.weight(1f),
                    capitalizacao = KeyboardCapitalization.Words,
                )
                CampoFormulario(
                    stringResource(R.string.liv_campo_pagina), pagina,
                    { novo -> pagina = novo.filter { it.isDigit() }.take(5) },
                    modifier = Modifier.width(86.dp),
                    numerico = true,
                )
            }
            CampoFormulario(
                stringResource(R.string.reg_frase), frase, { frase = it },
                linhas = 3, italico = true,
            )

            CampoFormulario(stringResource(R.string.liv_campo_nota), nota, { nota = it }, placeholder = stringResource(R.string.reg_para_ti))

            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = aoCancelar,
                    modifier = Modifier.weight(1f).height(52.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Cores.ink2),
                ) { Text(stringResource(R.string.comum_cancelar), style = Estilo.botao) }
                BotaoPrincipal(
                    stringResource(R.string.comum_guardar),
                    aoTocar = {
                        if (marcarEmCurso && livro.isNotBlank()) aoMarcarEmCurso?.invoke(livro.trim())
                        aoGuardar(
                            // `copy` quando existe, para preservar o id, a data de
                            // registo e o progresso de revisão: editar as notas de
                            // uma palavra não é registá-la de novo.
                            (existente ?: PalavraGuardada(lemma = lemma, lingua = lingua)).copy(
                                // TEXTO, não id: a coleção sobrevive a uma
                                // substituição do dicionario.db.
                                lemma = lemma,
                                livro = livro.trim().ifBlank { null },
                                autor = autor.trim().ifBlank { null },
                                page = pagina.toIntOrNull(),
                                frase = frase.trim().ifBlank { null },
                                note = nota.trim().ifBlank { null },
                                significado = significado.trim().ifBlank { null },
                            )
                        )
                    },
                    modifier = Modifier.weight(2f),
                    altura = 52.dp,
                )
            }
        }
    }
}

/** Um chip de livro: mini-lombada com a cor do livro e o título. */
@Composable
private fun ChipLivro(titulo: String, cor: Color?, ativo: Boolean, aoTocar: () -> Unit) {
    val forma = RoundedCornerShape(percent = 50)
    Row(
        Modifier
            .height(38.dp)
            .clip(forma)
            .background(if (ativo) Cores.ink else Cores.bg)
            .then(if (ativo) Modifier else Modifier.border(1.5.dp, Cores.line, forma))
            .clickable(onClick = aoTocar)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (cor != null) {
            Lombada(cor, 9.dp, 14.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            titulo,
            style = Estilo.chipLivro,
            color = if (ativo) Cores.bg else Cores.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 220.dp),
        )
    }
}
