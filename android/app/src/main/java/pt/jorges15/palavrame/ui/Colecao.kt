package pt.jorges15.palavrame.ui

import pt.jorges15.palavrame.textos
import pt.jorges15.palavrame.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pt.jorges15.palavrame.data.Lingua
import pt.jorges15.palavrame.jogo.chave
import pt.jorges15.palavrame.data.PalavraGuardada
import pt.jorges15.palavrame.data.Texto
import pt.jorges15.palavrame.ui.theme.Cores
import pt.jorges15.palavrame.ui.theme.Estilo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * A coleção: a razão de a app se chamar Palavra-me. Não é uma lista de
 * favoritos, é o registo do que se foi aprendendo, e por isso agrupa-se por
 * livro quando o livro é conhecido.
 */
@Composable
fun EcraColecao(
    vm: PesquisaViewModel,
    desenvolvedor: Boolean = false,
    aoVoltar: () -> Unit,
    aoAbrirPalavra: (String) -> Unit = { vm.procurarGuardada(it); aoVoltar() },
    /** Livro em que abrir (tocado na estante do ecrã inicial), ou nulo. */
    livroInicial: String? = null,
    /** Avisa que o livro inicial já foi aplicado, para não se repetir. */
    aoUsarLivroInicial: () -> Unit = {},
    /** Abre a página do livro (separador Livros). */
    aoAbrirLivro: (String) -> Unit = {},
) {
    // Nulo só antes da primeira leitura da base (no arranque da app): aí não
    // se desenha a lista, em vez de a mostrar vazia por um instante.
    val carregadas by vm.colecao.collectAsState()
    val palavras = carregadas.orEmpty()
    val aCarregar = carregadas == null
    var agruparPorLivro by rememberSaveable { mutableStateOf(true) }
    var porData by rememberSaveable { mutableStateOf(true) }
    var filtro by rememberSaveable { mutableStateOf("") }
    // Os livros recolhidos (só o cabeçalho, sem as palavras). Tocar no
    // cabeçalho de um livro recolhe-o ou volta a abri-lo.
    var recolhidos by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val estadoLista = rememberLazyListState()

    // Vindo da estante: abre esse livro e recolhe os outros, com o livro no
    // topo da lista. Espera pelas palavras (o primeiro valor é a lista vazia),
    // senão não haveria livros para recolher nem posição para onde ir.
    LaunchedEffect(livroInicial, palavras.isNotEmpty()) {
        val alvo = livroInicial?.trim() ?: return@LaunchedEffect
        if (palavras.isEmpty()) return@LaunchedEffect
        agruparPorLivro = true
        filtro = ""
        val grupos = agrupar(if (porData) palavras else palavras.sortedBy { Texto.normalizar(it.lemma) })
        recolhidos = grupos.map { it.first }.filter { it != alvo }
        // Com os outros recolhidos, cada livro antes do alvo ocupa uma linha.
        val indice = grupos.indexOfFirst { it.first == alvo }
        if (indice >= 0) estadoLista.scrollToItem(indice)
        aoUsarLivroInicial()
    }
    // O id, em `rememberSaveable`: a folha aberta sobrevive a rodar o telemóvel.
    var aEditar by rememberSaveable { mutableStateOf<Long?>(null) }
    val livros by vm.livrosUsados.collectAsState(initial = emptyList())
    val livrosCompletos by vm.livros.collectAsState()
    val focus = LocalFocusManager.current

    // Esquecer uma palavra apaga o livro e a frase que lhe estavam anotados,
    // e isso não se reconstrói. Em vez de um diálogo de confirmação (que
    // trava sempre, mesmo quando o toque foi de propósito) apaga-se já e
    // dá-se uns segundos para anular. É o padrão do Android para isto.
    val estadoSnackbar = remember { SnackbarHostState() }
    val ambito = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val res = androidx.compose.ui.platform.LocalResources.current
    fun esquecerComAnular(p: PalavraGuardada) {
        vm.apagar(p)
        ambito.launch {
            estadoSnackbar.currentSnackbarData?.dismiss()
            val r = estadoSnackbar.showSnackbar(
                message = res.getString(R.string.col_esqueceste, p.lemma),
                actionLabel = res.getString(R.string.col_anular),
                duration = SnackbarDuration.Short,
            )
            if (r == SnackbarResult.ActionPerformed) vm.repor(p)
        }
    }

    // Partilhar como imagem: as definições vêm do dicionário no momento.
    var aPartilhar by remember { mutableStateOf<DadosPartilha?>(null) }
    aPartilhar?.let { DialogoPartilhar(it, aoFechar = { aPartilhar = null }) }

    aEditar?.let { id -> palavras.firstOrNull { it.id == id } }?.let { palavra ->
        FolhaRegistar(
            lemma = palavra.lemma,
            livrosAnteriores = livros,
            existente = palavra,
            aoCancelar = { aEditar = null },
            aoGuardar = { atualizada -> vm.atualizar(atualizada); aEditar = null },
        )
    }

    val nLivros = remember(palavras) {
        palavras.mapNotNull { it.livro?.trim()?.takeIf(String::isNotEmpty) }.distinct().size
    }

    Scaffold(
        containerColor = Cores.bg,
        snackbarHost = { AnfitriaoSnackbar(estadoSnackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
                Text(stringResource(R.string.col_titulo), style = Estilo.tituloEcra, color = Cores.ink)
                Spacer(Modifier.height(4.dp))
                val quantas = if (palavras.size == 1) stringResource(R.string.lido_1_palavra)
                    else stringResource(R.string.lido_palavras, palavras.size)
                val quantosLivros = if (nLivros == 1) stringResource(R.string.liv_1_livro)
                    else stringResource(R.string.liv_n_livros, nLivros)
                Text(
                    when {
                        aCarregar -> ""
                        nLivros > 0 -> "$quantas · $quantosLivros"
                        else -> quantas
                    },
                    style = Estilo.texto.copy(fontSize = 14.sp),
                    color = Cores.ink2,
                )
            }

            if (aCarregar) {
                // Só no arranque, um instante: nada a mostrar ainda.
            } else if (palavras.isEmpty()) {
                Text(
                    stringResource(R.string.col_vazia),
                    style = Estilo.corpo,
                    color = Cores.ink2,
                    modifier = Modifier.padding(20.dp),
                )
            } else {
                Spacer(Modifier.height(16.dp))
                CampoPesquisa(
                    texto = filtro,
                    aoMudar = { filtro = it },
                    aoProcurar = { focus.clearFocus() },
                    aoLimpar = { filtro = "" },
                    placeholder = stringResource(R.string.col_filtrar),
                    altura = 46.dp,
                    raio = 14.dp,
                    estilo = Estilo.campo,
                    tamanhoIcone = 20.dp,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Segmentado(
                        listOf(stringResource(R.string.col_por_livro), stringResource(R.string.col_todas)),
                        selecionado = if (agruparPorLivro) 0 else 1,
                        aoEscolher = { agruparPorLivro = it == 0 },
                        modifier = Modifier.width(210.dp),
                        altura = 40.dp,
                    )
                    Spacer(Modifier.weight(1f))
                    // Por data é o que serve para rever o que se aprendeu há
                    // pouco; alfabética é o que serve para procurar.
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { porData = !porData }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (porData) Icons.Rounded.Schedule else Icons.Rounded.SortByAlpha,
                            contentDescription = null,
                            tint = Cores.ink2,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(if (porData) R.string.col_recentes else R.string.col_az),
                            style = Estilo.controlo.copy(fontSize = 14.sp),
                            color = Cores.ink2,
                        )
                    }
                }

                val ordenadas = if (porData) palavras
                else palavras.sortedBy { Texto.normalizar(it.lemma) }

                // Filtro sem acentos, por qualquer campo (a palavra, o livro, o
                // autor ou a frase), para se poder puxar "tudo do livro X".
                val consulta = Texto.normalizar(filtro)
                val filtradas = if (consulta.isBlank()) ordenadas
                else ordenadas.filter { p ->
                    listOfNotNull(p.lemma, p.livro, p.autor, p.frase)
                        .any { Texto.normalizar(it).contains(consulta) }
                }

                if (filtradas.isEmpty()) {
                    Text(
                        stringResource(R.string.col_nenhuma, filtro),
                        style = Estilo.texto,
                        color = Cores.ink2,
                        modifier = Modifier.padding(20.dp),
                    )
                } else {
                    val grupos: List<Pair<String, List<PalavraGuardada>>> =
                        if (agruparPorLivro) agrupar(filtradas) else listOf("" to filtradas)
                    // A filtrar, mostra-se tudo o que corresponde: um resultado
                    // escondido num livro recolhido parecia não existir.
                    val aFiltrar = consulta.isNotBlank()

                    LazyColumn(
                        state = estadoLista,
                        contentPadding = PaddingValues(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 24.dp),
                    ) {
                        grupos.forEach { (livro, lista) ->
                            val recolhido = livro.isNotEmpty() && !aFiltrar && livro in recolhidos
                            if (livro.isNotEmpty()) {
                                item(key = "grupo-$livro") {
                                    val livroCompleto = livrosCompletos[livro]
                                    CabecalhoGrupo(
                                        titulo = livro,
                                        autor = if (livro == SEM_LIVRO) null
                                        else livroCompleto?.ficha?.autor
                                            ?: lista.firstNotNullOfOrNull { it.autor?.takeIf(String::isNotBlank) },
                                        quantas = lista.size,
                                        semLivro = livro == SEM_LIVRO,
                                        recolhido = recolhido,
                                        periodo = if (livro == SEM_LIVRO) null else periodoDeLeitura(textosLivros(), livroCompleto),
                                        menu = if (livro == SEM_LIVRO) null else {
                                            {
                                                // O livro abre-se na sua página (separador
                                                // Livros), onde estão as leituras e o resto.
                                                IconButton(
                                                    onClick = { aoAbrirLivro(livro) },
                                                    modifier = Modifier.size(44.dp),
                                                ) {
                                                    Icon(Icons.Rounded.AutoStories, stringResource(R.string.col_abrir_livro), tint = Cores.ink3)
                                                }
                                            }
                                        },
                                        aoTocar = if (aFiltrar) null else {
                                            {
                                                recolhidos = if (livro in recolhidos) recolhidos - livro
                                                else recolhidos + livro
                                            }
                                        },
                                    )
                                }
                            }
                            if (!recolhido) items(lista, key = { it.id }) { p ->
                                LinhaPalavra(
                                    p,
                                    desenvolvedor = desenvolvedor,
                                    mostrarLivro = !agruparPorLivro,
                                    aoProcurar = { aoAbrirPalavra(p.chave) },
                                    aoEditar = { aEditar = p.id },
                                    aoApagar = { esquecerComAnular(p) },
                                    aoPartilhar = {
                                        ambito.launch {
                                            aPartilhar = dadosPartilha(vm.entradaPara(p.lemma, p.lingua), p, ctx.textos(), pt.jorges15.palavrame.LinguaDaApp.emUso(ctx))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** O grupo das palavras registadas sem livro. */
private const val SEM_LIVRO = "Sem livro"

/**
 * As palavras por livro, na ordem em que chegam (a mais recente primeiro, ou
 * alfabética). "Sem livro" vai sempre no fim.
 */
private fun agrupar(palavras: List<PalavraGuardada>): List<Pair<String, List<PalavraGuardada>>> {
    val todos = palavras
        .groupBy { it.livro?.trim()?.takeIf(String::isNotEmpty) ?: SEM_LIVRO }
        .toList()
    return todos.filter { it.first != SEM_LIVRO } + todos.filter { it.first == SEM_LIVRO }
}

@Composable
private fun CabecalhoGrupo(
    titulo: String,
    autor: String?,
    quantas: Int,
    semLivro: Boolean,
    recolhido: Boolean = false,
    /** Nulo quando não se pode recolher (a filtrar). */
    aoTocar: (() -> Unit)? = null,
    /** "A ler desde 3 de março", "Lido de março a maio de 2026" (1.22). */
    periodo: String? = null,
    /** O menu do livro (a ler, acabei, datas); nulo no "Sem livro". */
    menu: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (aoTocar != null) Modifier.clickable(onClick = aoTocar) else Modifier)
            .padding(top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Lombada(if (semLivro) Cores.ink3 else (corDoLivro(titulo) ?: Cores.ink3), 8.dp, 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (semLivro) stringResource(R.string.col_sem_livro) else titulo,
                style = Estilo.grupoTitulo, color = Cores.ink,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            autor?.let {
                Text(it, style = Estilo.meta.copy(fontSize = 12.5.sp), color = Cores.ink2)
            }
            periodo?.let {
                Text(it, style = Estilo.meta.copy(fontSize = 12.5.sp), color = Cores.accentInk)
            }
        }
        Spacer(Modifier.width(12.dp))
        // A contagem por livro é o número que dá gosto ver crescer.
        Text(
            quantas.toString(),
            style = Estilo.numeroEstat.copy(fontSize = 22.sp),
            color = Cores.accent,
        )
        if (aoTocar != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                if (recolhido) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                contentDescription = stringResource(if (recolhido) R.string.col_mostrar else R.string.col_ocultar),
                tint = Cores.ink3,
            )
        }
        menu?.invoke()
    }
}

@Composable
private fun LinhaPalavra(
    palavra: PalavraGuardada,
    desenvolvedor: Boolean,
    mostrarLivro: Boolean,
    aoProcurar: () -> Unit,
    aoEditar: () -> Unit,
    aoApagar: () -> Unit,
    aoPartilhar: () -> Unit,
) {
    val esteAno = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val padraoCurto = stringResource(R.string.fmt_dia_mes_curto)
    val padraoLongo = stringResource(R.string.fmt_dia_mes_ano_curto)
    val curto = remember(padraoCurto, androidx.compose.ui.platform.LocalConfiguration.current) { SimpleDateFormat(padraoCurto, pt.jorges15.palavrame.LinguaDaApp.locale(ctx)) }
    val longo = remember(padraoLongo, androidx.compose.ui.platform.LocalConfiguration.current) { SimpleDateFormat(padraoLongo, pt.jorges15.palavrame.LinguaDaApp.locale(ctx)) }
    val data = remember(palavra.guardadaEm) {
        val c = Calendar.getInstance().apply { timeInMillis = palavra.guardadaEm }
        val f = if (c.get(Calendar.YEAR) == esteAno) curto else longo
        f.format(Date(palavra.guardadaEm)).replace(".", "")
    }

    Column {
        DivisoriaGrupo()
        // Sem diálogo de confirmação: o apagar é reversível pelo "Anular" da
        // snackbar (ver `esquecerComAnular`).
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clickable(onClick = aoProcurar)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        palavra.lemma, style = Estilo.linhaLema, color = Cores.ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    // As palavras inglesas dizem que o são (as portuguesas, a maioria, não).
                    if (palavra.lingua != Lingua.PT) {
                        Spacer(Modifier.width(8.dp))
                        Text(Lingua.sigla(palavra.lingua), style = Estilo.rotulo, color = Cores.ink3)
                    }
                    // Os pontinhos do nível de domínio são do Modo Desenvolvedor.
                    if (desenvolvedor) {
                        Spacer(Modifier.width(10.dp))
                        PontosDominio(palavra.mastery)
                    }
                }
                palavra.frase?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "\"$it\"",
                        style = Estilo.dominio.copy(fontStyle = FontStyle.Italic),
                        color = Cores.ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(3.dp))
                val pagina = palavra.page?.let { stringResource(R.string.liv_pagina, it) }
                Text(
                    buildString {
                        append(data)
                        if (mostrarLivro) palavra.livro?.takeIf { it.isNotBlank() }?.let { append(" · ").append(it) }
                        pagina?.let { append(" · ").append(it) }
                    },
                    style = Estilo.meta,
                    color = Cores.ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Um menu de três pontos em vez de três ícones de 40 dp seguidos:
            // com o "esquecer" colado ao "editar", um toque ao lado apagava a
            // palavra (com só uns segundos para anular). O alvo tem 48 dp.
            var menuAberto by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menuAberto = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.col_mais), tint = Cores.ink3)
                }
                DropdownMenu(
                    expanded = menuAberto,
                    onDismissRequest = { menuAberto = false },
                    containerColor = Cores.card,
                ) {
                    ItemMenu(stringResource(R.string.ent_partilhar), Icons.Rounded.Share) { menuAberto = false; aoPartilhar() }
                    ItemMenu(stringResource(R.string.ent_editar), Icons.Rounded.EditNote) { menuAberto = false; aoEditar() }
                    ItemMenu(stringResource(R.string.col_esquecer), Icons.Rounded.DeleteOutline, cor = Cores.err) {
                        menuAberto = false; aoApagar()
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemMenu(
    texto: String,
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    cor: androidx.compose.ui.graphics.Color = Cores.ink,
    aoTocar: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(texto, style = Estilo.controlo, color = cor) },
        leadingIcon = { Icon(icone, contentDescription = null, tint = cor) },
        onClick = aoTocar,
    )
}
