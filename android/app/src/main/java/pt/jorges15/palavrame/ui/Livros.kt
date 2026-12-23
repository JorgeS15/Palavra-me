package pt.jorges15.palavrame.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pt.jorges15.palavrame.data.EstadoLeitura
import pt.jorges15.palavrame.data.Leitura
import pt.jorges15.palavrame.data.LivroCompleto
import pt.jorges15.palavrame.data.Lingua
import pt.jorges15.palavrame.jogo.chave
import pt.jorges15.palavrame.data.PalavraGuardada
import pt.jorges15.palavrame.data.ResultadoFicha
import pt.jorges15.palavrame.ui.theme.Cores
import pt.jorges15.palavrame.ui.theme.Estilo
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import pt.jorges15.palavrame.LinguaDaApp
import pt.jorges15.palavrame.R
import pt.jorges15.palavrame.Textos
import pt.jorges15.palavrame.textos
import java.time.temporal.ChronoUnit
import java.util.Locale

/*
 * Os livros (1.22): o separador "Livros", a página de cada livro e os seus
 * diálogos. Estilo diário de leitura, calmo: as leituras com as datas, uma
 * nota, o progresso pelas páginas das palavras. Sem estrelas, metas nem
 * desafios.
 *
 * Os dados estão em `data/Livros.kt`; aqui, o que se mostra. O texto das
 * datas e do resumo vive em funções puras, testadas em `LivrosTest`.
 */

// --- texto (puro, testado) -------------------------------------------------------

/**
 * Os textos e os formatos de data na língua da app (1.32): "3 de março de
 * 2026" ou "March 3, 2026". Nos testes, com `TextosDeTeste`.
 */
internal class TextosLivros(private val tx: Textos, locale: Locale) {
    val mes: DateTimeFormatter = DateTimeFormatter.ofPattern(tx.s(R.string.fmt_mes), locale)
    val mesAno: DateTimeFormatter = DateTimeFormatter.ofPattern(tx.s(R.string.fmt_mes_ano), locale)
    val diaMes: DateTimeFormatter = DateTimeFormatter.ofPattern(tx.s(R.string.formato_dia_mes), locale)
    val diaMesAno: DateTimeFormatter = DateTimeFormatter.ofPattern(tx.s(R.string.fmt_dia_mes_ano), locale)
    fun s(@StringRes id: Int, vararg args: Any): String = tx.s(id, *args)
}

@Composable
internal fun textosLivros(): TextosLivros {
    val c = LocalContext.current
    return remember(c, androidx.compose.ui.platform.LocalConfiguration.current) { TextosLivros(c.textos(), LinguaDaApp.locale(c)) }
}

internal fun diaDe(millis: Long, zona: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(millis).atZone(zona).toLocalDate()

/**
 * Um dia guardado como meio-dia local: longe da meia-noite, uma mudança de
 * hora ou de fuso não o passa para o dia ao lado.
 */
internal fun millisDoDia(dia: LocalDate, zona: ZoneId = ZoneId.systemDefault()): Long =
    dia.atTime(12, 0).atZone(zona).toInstant().toEpochMilli()

/** "março a maio de 2026", "dezembro de 2025 a fevereiro de 2026", "maio de 2026". */
private fun meses(t: TextosLivros, inicio: LocalDate?, fim: LocalDate): String = when {
    inicio == null || inicio.isAfter(fim) -> fim.format(t.mesAno)
    inicio.year == fim.year && inicio.month == fim.month -> fim.format(t.mesAno)
    inicio.year == fim.year -> t.s(R.string.liv_intervalo, inicio.format(t.mes), fim.format(t.mesAno))
    else -> t.s(R.string.liv_intervalo, inicio.format(t.mesAno), fim.format(t.mesAno))
}

/**
 * A linha por baixo do livro (na lista, na Coleção), ou nula se não há nada a
 * dizer: "A ler desde 3 de março", "Parado", "Lido de março a maio de 2026",
 * "Lido 2 vezes, a última em maio de 2026".
 */
internal fun periodoDeLeitura(
    t: TextosLivros,
    livro: LivroCompleto?,
    hoje: LocalDate = LocalDate.now(),
    zona: ZoneId = ZoneId.systemDefault(),
): String? {
    livro ?: return null
    val atual = livro.atual ?: return null
    val inicio = atual.iniciadaEm?.let { diaDe(it, zona) }
    return when (livro.estado) {
        EstadoLeitura.SEM_LEITURA -> null
        EstadoLeitura.A_LER -> if (inicio == null) t.s(R.string.liv_a_ler) else
            t.s(R.string.liv_a_ler_desde, inicio.format(if (inicio.year == hoje.year) t.diaMes else t.diaMesAno))
        EstadoLeitura.PARADO -> t.s(R.string.liv_em_pausa)
        EstadoLeitura.LIDO -> {
            val fim = diaDe(atual.terminadaEm!!, zona)
            if (livro.lidas.size > 1) t.s(R.string.liv_lido_vezes, livro.lidas.size, fim.format(t.mesAno))
            else periodoDaLeituraAcabada(t, atual, zona)
        }
    }
}

/** "Lido de março a maio de 2026", "Lido em maio de 2026"; nulo se a leitura não acabou. */
internal fun periodoDaLeituraAcabada(t: TextosLivros, l: Leitura?, zona: ZoneId = ZoneId.systemDefault()): String? {
    val fim = l?.terminadaEm?.let { diaDe(it, zona) } ?: return null
    val inicio = l.iniciadaEm?.let { diaDe(it, zona) }
    val noMesmoMes = inicio == null || inicio.isAfter(fim) ||
        inicio.month == fim.month && inicio.year == fim.year
    return t.s(if (noMesmoMes) R.string.liv_lido_em else R.string.liv_lido_de, meses(t, inicio, fim))
}

/**
 * Uma leitura, na página do livro: "De 3 de março a 20 de maio de 2026",
 * "Desde 3 de março de 2026", "Acabada a 20 de maio de 2026", com "parada" se
 * foi posta de lado.
 */
internal fun textoDaLeitura(t: TextosLivros, l: Leitura, zona: ZoneId = ZoneId.systemDefault()): String {
    val inicio = l.iniciadaEm?.let { diaDe(it, zona) }
    val fim = l.terminadaEm?.let { diaDe(it, zona) }
    val base = when {
        inicio != null && fim != null -> {
            val de = if (inicio.year == fim.year) inicio.format(t.diaMes) else inicio.format(t.diaMesAno)
            t.s(R.string.liv_de_a, de, fim.format(t.diaMesAno))
        }
        fim != null -> t.s(R.string.liv_acabada_a, fim.format(t.diaMesAno))
        inicio != null -> t.s(R.string.liv_desde, inicio.format(t.diaMesAno))
        else -> t.s(R.string.liv_sem_datas)
    }
    return if (l.parada && fim == null) t.s(R.string.liv_com_pausa, base) else base
}

/** Quantos dias levou a ler, contando o primeiro e o último. */
internal fun diasDeLeitura(inicio: Long?, fim: Long?, zona: ZoneId = ZoneId.systemDefault()): Int? {
    if (inicio == null || fim == null) return null
    val a = diaDe(inicio, zona)
    val b = diaDe(fim, zona)
    if (b.isBefore(a)) return null
    return ChronoUnit.DAYS.between(a, b).toInt() + 1
}

/** O resumo de um livro. */
internal data class ResumoLivro(
    val palavras: Int,
    /** Caixa 3 ou mais: já respondidas certas várias vezes seguidas. */
    val sabidas: Int,
    /** As que ainda custam: as de caixa mais baixa, até quatro. */
    val aCustar: List<String>,
    /** Lido: em quantos dias. A ler: há quantos dias (até hoje). */
    val dias: Int?,
    val lido: Boolean = false,
)

/** O resumo, da leitura mais recente. Num livro por acabar, os dias contam até hoje. */
internal fun resumoDoLivro(
    palavras: List<PalavraGuardada>,
    livro: LivroCompleto?,
    agora: Long = System.currentTimeMillis(),
): ResumoLivro {
    val atual = livro?.atual
    return ResumoLivro(
        palavras = palavras.size,
        sabidas = palavras.count { it.mastery >= 3 },
        aCustar = palavras.filter { it.mastery < 3 }
            .sortedWith(compareBy({ it.mastery }, { it.guardadaEm }))
            .take(4)
            .map { it.lemma },
        dias = if (livro?.estado == EstadoLeitura.PARADO) null
        else diasDeLeitura(atual?.iniciadaEm, atual?.terminadaEm ?: atual?.let { agora }),
        lido = livro?.estado == EstadoLeitura.LIDO,
    )
}

/** As frases do resumo, numa linha: "A ler há 12 dias. Guardaste 8 palavras. Já sabes 3." */
internal fun frasesDoResumo(t: TextosLivros, r: ResumoLivro): String = buildList {
    r.dias?.let {
        add(
            when {
                r.lido && it == 1 -> t.s(R.string.res_lido_num_dia)
                r.lido -> t.s(R.string.res_lido_em_dias, it)
                it == 1 -> t.s(R.string.res_comecado_hoje)
                else -> t.s(R.string.res_a_ler_ha, it)
            }
        )
    }
    add(
        when (r.palavras) {
            0 -> t.s(R.string.res_sem_palavras)
            1 -> t.s(R.string.res_guardaste_1)
            else -> t.s(R.string.res_guardaste, r.palavras)
        }
    )
    if (r.palavras > 0) {
        add(
            when (r.sabidas) {
                0 -> t.s(R.string.res_nenhuma_sabida)
                r.palavras -> t.s(if (r.palavras == 1) R.string.res_ja_a_sabes else R.string.res_ja_as_sabes)
                1 -> t.s(R.string.res_ja_sabes, 1)
                else -> t.s(R.string.res_ja_sabes, r.sabidas)
            }
        )
    }
}.joinToString(" ")

/**
 * A frase da imagem do livro lido e a parte dela em destaque:
 * "Guardei 32 palavras neste livro, em 47 dias de leitura." Na primeira
 * pessoa, porque a imagem é de quem a partilha.
 */
internal fun fraseDoLivroLido(t: TextosLivros, palavras: Int, dias: Int?): Pair<String, String?> {
    if (palavras <= 0) {
        return when (dias) {
            null -> t.s(R.string.lido_li)
            1 -> t.s(R.string.lido_li_num_dia)
            else -> t.s(R.string.lido_li_em_dias, dias)
        } to null
    }
    val destaque = if (palavras == 1) t.s(R.string.lido_1_palavra) else t.s(R.string.lido_palavras, palavras)
    return when (dias) {
        null -> t.s(R.string.lido_guardei, destaque)
        1 -> t.s(R.string.lido_guardei_num_dia, destaque)
        else -> t.s(R.string.lido_guardei_em_dias, destaque, dias)
    } to destaque
}

/** As palavras que vão na imagem: as primeiras guardadas, pela ordem da leitura. */
internal fun palavrasParaImagem(palavras: List<PalavraGuardada>, quantas: Int = 4): List<PalavraGuardada> =
    palavras.sortedBy { it.guardadaEm }.take(quantas)

/**
 * O que vai na imagem do livro lido, da última leitura acabada (ou da mais
 * recente). `significados`: uma linha para cada palavra, vinda do dicionário
 * ou do significado escrito pelo próprio.
 */
internal fun dadosLivroLido(
    t: TextosLivros,
    livro: LivroCompleto,
    palavras: List<PalavraGuardada>,
    significados: Map<String, String?>,
    zona: ZoneId = ZoneId.systemDefault(),
): DadosLivroLido {
    val leitura = livro.lidas.lastOrNull() ?: livro.atual
    val (frase, destaque) = fraseDoLivroLido(
        t, palavras.size, diasDeLeitura(leitura?.iniciadaEm, leitura?.terminadaEm, zona),
    )
    return DadosLivroLido(
        titulo = livro.titulo,
        autor = livro.ficha.autor?.trim()?.takeIf { it.isNotEmpty() },
        periodo = periodoDaLeituraAcabada(t, leitura, zona),
        frase = frase,
        destaque = destaque,
        palavras = palavrasParaImagem(palavras).map { it.lemma to significados[it.lemma] },
    )
}

/**
 * Onde se vai no livro: a página escrita à mão na leitura ("Em que página
 * vais?") ou a da última palavra guardada com página, a mais recente das duas.
 * Com a leitura, só contam as palavras dela (guardadas desde que começou): ao
 * voltar a ler, a página da primeira leitura não manda na segunda.
 */
internal fun paginaOndeVou(palavras: List<PalavraGuardada>, leitura: Leitura? = null): Int? {
    val desde = leitura?.iniciadaEm ?: Long.MIN_VALUE
    val ultima = palavras.filter { it.page != null && it.guardadaEm >= desde }.maxByOrNull { it.guardadaEm }
    val manual = leitura?.pagina
    return when {
        manual == null -> ultima?.page
        ultima == null -> manual
        (leitura.paginaEm ?: 0L) >= ultima.guardadaEm -> manual
        else -> ultima.page
    }
}

/**
 * O progresso (L6): a página onde se vai (`paginaOndeVou`), sobre o total do
 * livro. Nulo sem total ou sem página.
 */
internal fun progressoDoLivro(
    palavras: List<PalavraGuardada>,
    paginas: Int?,
    leitura: Leitura? = null,
): Pair<Int, Int>? {
    val total = paginas?.takeIf { it > 0 } ?: return null
    val pagina = paginaOndeVou(palavras, leitura) ?: return null
    return minOf(pagina, total) to total
}

/** As palavras de um livro, a mais recente primeiro. */
internal fun palavrasDoLivro(todas: List<PalavraGuardada>, titulo: String): List<PalavraGuardada> =
    todas.filter { it.livro?.trim() == titulo }

// --- o separador "Livros" ------------------------------------------------------------

/**
 * O livro da página aberta: pelo título ou, enquanto o título novo não chega
 * (acabou de se mudar), pela ficha.
 */
internal fun livroAberto(
    livros: Map<String, LivroCompleto>,
    titulo: String?,
    fichaId: Long?,
): LivroCompleto? = titulo?.let { t ->
    livros[t] ?: fichaId?.let { id -> livros.values.firstOrNull { it.ficha.id == id } }
}

/**
 * Os livros: "A ler", "Em pausa", "Lidos" por ano e "Outros livros" (os que
 * têm palavras mas nenhuma leitura marcada). Tocar abre a página do livro.
 */
@Composable
fun EcraLivros(
    vm: PesquisaViewModel,
    /** Livro a abrir logo (tocado na estante ou na Coleção), ou nulo. */
    livroInicial: String? = null,
    aoUsarLivroInicial: () -> Unit = {},
    aoAbrirPalavra: (String) -> Unit,
    aoReverLivro: (String) -> Unit,
    /** Muda quando se toca outra vez no separador Livros: volta-se à lista. */
    voltarALista: Int = 0,
) {
    val livros by vm.livros.collectAsState()
    val carregadas by vm.colecao.collectAsState()
    val palavras = carregadas.orEmpty()
    var aberto by rememberSaveable { mutableStateOf<String?>(null) }
    // A ficha do livro aberto, para o seguir quando muda de título.
    var fichaAberta by rememberSaveable { mutableStateOf<Long?>(null) }
    var aCriar by remember { mutableStateOf(false) }

    LaunchedEffect(livroInicial) {
        if (livroInicial != null) {
            aberto = livroInicial.trim()
            fichaAberta = null
            aoUsarLivroInicial()
        }
    }
    val livroAberto = livroAberto(livros, aberto, fichaAberta)
    // Só com a página à vista: um livro ainda sem ficha (acabado de registar)
    // não abre, e o "retroceder" não fica preso a uma página invisível.
    BackHandler(enabled = livroAberto != null) { aberto = null }
    // Só um toque novo fecha o livro: ao voltar ao separador (de uma palavra,
    // de rever o livro), a página continua aberta.
    var toqueVisto by rememberSaveable { mutableStateOf(voltarALista) }
    LaunchedEffect(voltarALista) {
        if (voltarALista != toqueVisto) { toqueVisto = voltarALista; aberto = null }
    }
    // Um livro acabado de criar demora um instante a chegar a `livros`: só se
    // fecha o que já se viu e desapareceu (apagado).
    LaunchedEffect(aberto, livros) {
        when {
            aberto == null -> fichaAberta = null
            livroAberto != null -> fichaAberta = livroAberto.ficha.id
            fichaAberta != null && livros.isNotEmpty() -> aberto = null
        }
    }
    // Acabar um livro e partilhar a imagem: daqui, para servirem tanto a
    // estante ("Acabei" no cartão) como a página do livro.
    val ambito = rememberCoroutineScope()
    var resumoAoAcabar by remember { mutableStateOf<Pair<ResumoLivro, LivroCompleto>?>(null) }
    var aPartilhar by remember { mutableStateOf<DadosLivroLido?>(null) }
    val textos = textosLivros()
    val ctxLivros = LocalContext.current
    val partilhar: (LivroCompleto) -> Unit = { l ->
        ambito.launch {
            val doLivro = palavrasDoLivro(palavras, l.titulo)
            val significados = palavrasParaImagem(doLivro).associate { p -> p.lemma to significadoCurto(vm, p, ctxLivros.textos(), LinguaDaApp.emUso(ctxLivros)) }
            aPartilhar = dadosLivroLido(textos, l, doLivro, significados)
        }
    }
    val acabar: (LivroCompleto) -> Unit = { l ->
        val doLivro = palavrasDoLivro(palavras, l.titulo)
        val agora = System.currentTimeMillis()
        vm.terminarLivro(l.titulo)
        val lido = fecharLeitura(l, doLivro, agora)
        resumoAoAcabar = resumoDoLivro(doLivro, lido, agora) to lido
    }
    resumoAoAcabar?.let { (resumo, lido) ->
        DialogoResumoLivro(
            lido.titulo, resumo,
            aoFechar = { resumoAoAcabar = null },
            aoPartilhar = { resumoAoAcabar = null; partilhar(lido) },
        )
    }
    aPartilhar?.let { DialogoPartilharLivro(it, aoFechar = { aPartilhar = null }) }
    // "Em que página vais?" a partir do cartão da estante.
    var paginaDe by remember { mutableStateOf<LivroCompleto?>(null) }
    paginaDe?.let { l ->
        DialogoPagina(
            paginaAtual = paginaOndeVou(palavrasDoLivro(palavras, l.titulo), l.atual),
            paginasDoLivro = l.ficha.paginas,
            aoCancelar = { paginaDe = null },
            aoGuardar = { p, total -> vm.marcarPagina(l.titulo, p, total); paginaDe = null },
        )
    }

    if (livroAberto != null) {
        PaginaLivro(
            livro = livroAberto,
            palavras = palavrasDoLivro(palavras, livroAberto.titulo),
            todos = livros,
            vm = vm,
            aoVoltar = { aberto = null },
            aoMudarDeLivro = { aberto = it },
            aoAbrirPalavra = aoAbrirPalavra,
            aoRever = { aoReverLivro(livroAberto.titulo) },
            aoAcabar = { acabar(livroAberto) },
            aoPartilhar = { partilhar(livroAberto) },
        )
        return
    }

    if (aCriar) {
        DialogoFicha(
            livro = null,
            aoCancelar = { aCriar = false },
            aoCriar = { titulo, autor, paginas, comecar, lingua ->
                val ok = vm.criarLivro(titulo, autor, paginas, comecar, lingua)
                if (ok) { aCriar = false; aberto = titulo.trim() }
                ok
            },
        )
    }

    var filtro by rememberSaveable { mutableStateOf(FiltroLivros.TODOS) }
    val porEstado = livros.values.groupBy { it.estado }
    val contagem = remember(palavras) {
        palavras.mapNotNull { it.livro?.trim()?.takeIf(String::isNotEmpty) }.groupingBy { it }.eachCount()
    }
    val aLer = livrosALer(livros)

    Scaffold(containerColor = Cores.bg) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 18.dp, bottom = 28.dp),
        ) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.liv_titulo), style = Estilo.tituloEcra, color = Cores.ink)
                    Spacer(Modifier.height(4.dp))
                    val lidos = porEstado[EstadoLeitura.LIDO].orEmpty().size
                    val quantos = if (livros.size == 1) stringResource(R.string.liv_1_livro)
                        else stringResource(R.string.liv_n_livros, livros.size)
                    val quantosLidos = if (lidos == 1) stringResource(R.string.liv_1_lido)
                        else stringResource(R.string.liv_n_lidos, lidos)
                    Text(
                        if (lidos > 0) "$quantos · $quantosLidos" else quantos,
                        style = Estilo.texto.copy(fontSize = 14.sp),
                        color = Cores.ink2,
                    )
                }
                IconButton(
                    onClick = { aCriar = true },
                    modifier = Modifier.size(44.dp).border(1.dp, Cores.line, CircleShape),
                ) {
                    Icon(Icons.Rounded.Add, stringResource(R.string.liv_adicionar), tint = Cores.ink)
                }
            }

            if (livros.isEmpty()) {
                Text(
                    stringResource(R.string.liv_vazio),
                    style = Estilo.corpo,
                    color = Cores.ink2,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
                )
                return@Column
            }

            // A ler agora: um cartão por livro, lado a lado se houver vários.
            if (aLer.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Overline(stringResource(R.string.ini_a_ler), Modifier.padding(horizontal = 20.dp), cor = Cores.accentInk)
                Spacer(Modifier.height(10.dp))
                if (aLer.size == 1) {
                    val l = aLer.single()
                    CartaoALer(
                        l, palavrasDoLivro(palavras, l.titulo),
                        aoAbrir = { aberto = l.titulo },
                        modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
                        aoRever = { aoReverLivro(l.titulo) },
                        aoAcabar = { acabar(l) },
                        aoMarcarPagina = { paginaDe = l },
                    )
                } else {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        aLer.forEach { l ->
                            CartaoALer(
                                l, palavrasDoLivro(palavras, l.titulo),
                                aoAbrir = { aberto = l.titulo },
                                modifier = Modifier.width(300.dp),
                                aoRever = { aoReverLivro(l.titulo) },
                                aoAcabar = { acabar(l) },
                                aoMarcarPagina = { paginaDe = l },
                            )
                        }
                    }
                }
            }

            // A estante: os outros, em capas.
            val lidos = porEstado[EstadoLeitura.LIDO].orEmpty()
            val parados = porEstado[EstadoLeitura.PARADO].orEmpty()
            val outros = porEstado[EstadoLeitura.SEM_LEITURA].orEmpty()
            if (lidos.isNotEmpty() || parados.isNotEmpty() || outros.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FiltroLivros.entries.forEach { f ->
                        ChipFiltro(stringResource(f.rotulo), filtro == f) { filtro = f }
                    }
                }
                val abrir: (String) -> Unit = { aberto = it }
                if (filtro != FiltroLivros.PARADOS) {
                    lidos.groupBy { l -> l.ultimaVezLido?.let { diaDe(it).year } ?: 0 }
                        .toSortedMap(compareByDescending { it })
                        .forEach { (ano, lista) ->
                            GrelhaLivros(
                                if (ano == 0) stringResource(R.string.liv_lidos) else stringResource(R.string.liv_lidos_em, ano),
                                if (lista.size == 1) stringResource(R.string.liv_1_livro) else stringResource(R.string.liv_n_livros, lista.size),
                                lista.sortedByDescending { it.ultimaVezLido ?: 0L },
                                contagem, abrir,
                            )
                        }
                }
                if (filtro != FiltroLivros.LIDOS) {
                    GrelhaLivros(stringResource(R.string.liv_em_pausa), null, parados.sortedBy { it.titulo.lowercase() }, contagem, abrir)
                }
                if (filtro == FiltroLivros.TODOS) {
                    GrelhaLivros(
                        stringResource(R.string.liv_outros), stringResource(R.string.liv_sem_leitura),
                        outros.sortedByDescending { it.ficha.criadoEm }, contagem, abrir,
                    )
                }
                val vazio = when (filtro) {
                    FiltroLivros.LIDOS -> lidos.isEmpty()
                    FiltroLivros.PARADOS -> parados.isEmpty()
                    FiltroLivros.TODOS -> false
                }
                if (vazio) {
                    Text(
                        stringResource(if (filtro == FiltroLivros.LIDOS) R.string.liv_nenhum_lido else R.string.liv_nenhum_pausa),
                        style = Estilo.texto,
                        color = Cores.ink3,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp),
                    )
                }
            }
        }
    }
}

private enum class FiltroLivros(@StringRes val rotulo: Int) {
    TODOS(R.string.liv_todos), LIDOS(R.string.liv_lidos), PARADOS(R.string.liv_em_pausa)
}

/** Os livros a ler: o que vem escolhido ao registar primeiro, depois o começado mais tarde. */
internal fun livrosALer(livros: Map<String, LivroCompleto>): List<LivroCompleto> =
    livros.values.filter { it.estado == EstadoLeitura.A_LER }
        .sortedWith(
            compareByDescending<LivroCompleto> { it.ficha.emCurso }
                .thenByDescending { it.atual?.iniciadaEm ?: 0L }
        )

/** "Acabei este livro", visto daqui: a leitura em curso fecha hoje (ou nasce já fechada). */
private fun fecharLeitura(livro: LivroCompleto, palavras: List<PalavraGuardada>, agora: Long): LivroCompleto {
    val fechada = (livro.atual?.takeIf { it.terminadaEm == null }
        ?: Leitura(livroId = livro.ficha.id, iniciadaEm = palavras.minOfOrNull { it.guardadaEm }))
        .copy(terminadaEm = agora, parada = false)
    return LivroCompleto(livro.ficha, listOf(fechada))
}

/** Uma linha de significado: o do próprio, ou a primeira aceção do dicionário. */
private suspend fun significadoCurto(vm: PesquisaViewModel, p: PalavraGuardada, tx: Textos, lingua: String): String? =
    dadosPartilha(vm.entradaPara(p.lemma, p.lingua), p, tx, lingua)?.let { it.meuSignificado ?: it.acecoes.firstOrNull() }

@Composable
private fun textoPalavras(n: Int) =
    if (n == 1) stringResource(R.string.lido_1_palavra) else stringResource(R.string.lido_palavras, n)

/**
 * Um livro que se está a ler: capa, página, palavras e o progresso. Com
 * `aoRever` e `aoAcabar` leva os dois botões (na estante); sem eles é o
 * cartão pequeno do ecrã inicial, que só abre o livro.
 */
@Composable
internal fun CartaoALer(
    livro: LivroCompleto,
    palavras: List<PalavraGuardada>,
    aoAbrir: () -> Unit,
    modifier: Modifier = Modifier,
    aoRever: (() -> Unit)? = null,
    aoAcabar: (() -> Unit)? = null,
    /** "Em que página vais?", num toque, ao lado do progresso (na estante). */
    aoMarcarPagina: (() -> Unit)? = null,
) {
    val forma = RoundedCornerShape(18.dp)
    val comBotoes = aoRever != null || aoAcabar != null
    val ficha = livro.ficha
    Column(
        modifier
            .clip(forma)
            .background(Cores.card)
            .border(1.dp, Cores.line, forma)
            .clickable(onClick = aoAbrir)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CapaLivro(
                ficha.titulo, ficha.autor,
                largura = if (comBotoes) 70.dp else 48.dp,
                altura = if (comBotoes) 100.dp else 70.dp,
                compacta = true,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    ficha.titulo, style = Estilo.grupoTitulo, color = Cores.ink,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                ficha.autor?.let {
                    Text(it, style = Estilo.meta.copy(fontSize = 13.sp), color = Cores.ink2, maxLines = 1)
                }
                val progresso = progressoDoLivro(palavras, ficha.paginas, livro.atual)
                Spacer(Modifier.height(8.dp))
                Text(
                    listOfNotNull(
                        progresso?.let { (p, total) -> stringResource(R.string.liv_pagina_de, p, total) }
                            ?: paginaOndeVou(palavras, livro.atual)?.let { stringResource(R.string.liv_pagina, it) },
                        textoPalavras(palavras.size),
                    ).joinToString(" · "),
                    style = Estilo.meta.copy(fontSize = 13.sp),
                    color = Cores.ink2,
                )
                progresso?.let { (p, total) ->
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { p.toFloat() / total },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = Cores.accent,
                        trackColor = Cores.sunk,
                        drawStopIndicator = {},
                    )
                }
            }
            if (aoMarcarPagina != null) {
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = aoMarcarPagina, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.EditNote, stringResource(R.string.liv_atualizar_pagina), tint = Cores.ink3)
                }
            }
            if (!comBotoes) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Cores.ink3)
            }
        }
        if (comBotoes) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (aoRever != null && palavras.isNotEmpty()) {
                    BotaoPrincipal(stringResource(R.string.liv_rever), aoRever, Modifier.weight(1f), altura = 44.dp)
                }
                if (aoAcabar != null) {
                    BotaoContornado(stringResource(R.string.liv_acabei), aoAcabar, Modifier.weight(1f), altura = 44.dp)
                }
            }
        }
    }
}

@Composable
private fun ChipFiltro(texto: String, ativo: Boolean, aoTocar: () -> Unit) {
    val forma = RoundedCornerShape(percent = 50)
    Text(
        texto,
        style = Estilo.controloForte.copy(fontSize = 13.sp),
        color = if (ativo) Cores.bg else Cores.ink2,
        modifier = Modifier
            .clip(forma)
            .background(if (ativo) Cores.ink else Color.Transparent)
            .border(1.dp, if (ativo) Cores.ink else Cores.line, forma)
            .clickable(onClick = aoTocar)
            .padding(horizontal = 16.dp, vertical = 11.dp),
    )
}

/** Uma prateleira: o título, e as capas três a três, com as palavras de cada uma por baixo. */
@Composable
private fun GrelhaLivros(
    titulo: String,
    detalhe: String?,
    lista: List<LivroCompleto>,
    contagem: Map<String, Int>,
    aoAbrir: (String) -> Unit,
) {
    if (lista.isEmpty()) return
    Spacer(Modifier.height(24.dp))
    Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.Bottom) {
        Overline(titulo, cor = Cores.accentInk)
        detalhe?.let {
            Spacer(Modifier.width(8.dp))
            Text(it, style = Estilo.meta.copy(fontSize = 12.sp), color = Cores.ink3)
        }
    }
    Spacer(Modifier.height(12.dp))
    lista.chunked(3).forEach { linha ->
        Row(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            linha.forEach { l ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { aoAbrir(l.titulo) },
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        CapaLivro(l.titulo, l.ficha.autor, largura = maxWidth, altura = maxWidth * 1.45f, compacta = true)
                    }
                    Spacer(Modifier.height(6.dp))
                    val n = contagem[l.titulo] ?: 0
                    Text(
                        if (n == 0) stringResource(R.string.liv_sem_palavras) else textoPalavras(n),
                        style = Estilo.meta.copy(fontSize = 12.sp),
                        color = Cores.ink2,
                    )
                }
            }
            repeat(3 - linha.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(18.dp))
    }
}

// --- a página do livro -----------------------------------------------------------------

@Composable
private fun PaginaLivro(
    livro: LivroCompleto,
    palavras: List<PalavraGuardada>,
    todos: Map<String, LivroCompleto>,
    vm: PesquisaViewModel,
    aoVoltar: () -> Unit,
    aoMudarDeLivro: (String) -> Unit,
    aoAbrirPalavra: (String) -> Unit,
    aoRever: () -> Unit,
    aoAcabar: () -> Unit,
    aoPartilhar: () -> Unit,
) {
    val ficha = livro.ficha
    val ambito = rememberCoroutineScope()
    var editar by remember { mutableStateOf(false) }
    var juntar by remember { mutableStateOf(false) }
    var leituraAEditar by remember { mutableStateOf<Leitura?>(null) }
    var menu by remember { mutableStateOf(false) }
    var aMarcarPagina by remember { mutableStateOf(false) }
    val leituraAberta = livro.estado == EstadoLeitura.A_LER || livro.estado == EstadoLeitura.PARADO
    if (aMarcarPagina) {
        DialogoPagina(
            paginaAtual = paginaOndeVou(palavras, livro.atual),
            paginasDoLivro = ficha.paginas,
            aoCancelar = { aMarcarPagina = false },
            aoGuardar = { p, total -> vm.marcarPagina(ficha.titulo, p, total); aMarcarPagina = false },
        )
    }
    // Uma linha de significado por palavra, do dicionário (ou do próprio).
    val ctxPagina = LocalContext.current
    val significados by produceState(emptyMap<String, String?>(), palavras) {
        value = palavras.associate {
            it.lemma to significadoCurto(vm, it, ctxPagina.textos(), LinguaDaApp.emUso(ctxPagina))
        }
    }

    if (editar) {
        DialogoFicha(
            livro = livro,
            paginaAtual = paginaOndeVou(palavras, livro.atual),
            aoMarcarPagina = if (leituraAberta) { t, p -> vm.marcarPagina(t, p, null) } else null,
            aoCancelar = { editar = false },
            aoEditar = { titulo, autor, paginas, nota, lingua ->
                val r = vm.editarLivro(ficha.id, titulo, autor, paginas, nota, lingua)
                if (r == ResultadoFicha.FEITO) { editar = false; aoMudarDeLivro(titulo.trim()) }
                r
            },
            aoJuntarCom = { outro ->
                todos[outro]?.let { vm.juntarLivros(ficha.id, it.ficha.id) }
                editar = false
                aoMudarDeLivro(outro)
            },
        )
    }
    if (juntar) {
        DialogoJuntar(
            livro = livro,
            palavras = palavras.size,
            outros = todos.values.filter { it.ficha.id != ficha.id }.sortedBy { it.titulo.lowercase() },
            aoCancelar = { juntar = false },
            aoJuntar = { destino ->
                vm.juntarLivros(ficha.id, destino.ficha.id)
                juntar = false
                aoMudarDeLivro(destino.titulo)
            },
        )
    }
    leituraAEditar?.let { l ->
        DialogoLeitura(
            leitura = l,
            aoCancelar = { leituraAEditar = null },
            aoGuardar = { vm.gravarLeitura(it); leituraAEditar = null },
            aoApagar = if (l.id != 0L) { { vm.apagarLeitura(l.id); leituraAEditar = null } } else null,
        )
    }

    // A página do livro não está num Scaffold: sem isto, a barra com o
    // "voltar" ficava debaixo da barra de estado.
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        BarraVoltar(
            aoVoltar,
            direita = {
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.MoreVert, stringResource(R.string.liv_opcoes), tint = Cores.ink)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Cores.card) {
                        ItemLivro(stringResource(R.string.liv_editar_ficha), Icons.Rounded.EditNote) { menu = false; editar = true }
                        if (livro.estado == EstadoLeitura.A_LER) {
                            if (ficha.emCurso) {
                                ItemLivro(stringResource(R.string.liv_deixar_escolhido), Icons.Rounded.RadioButtonUnchecked) {
                                    menu = false; vm.escolherEmCurso(null)
                                }
                            } else {
                                ItemLivro(stringResource(R.string.liv_vir_escolhido), Icons.Rounded.AutoStories) {
                                    menu = false; vm.escolherEmCurso(ficha.titulo)
                                }
                            }
                        }
                        if (livro.estado == EstadoLeitura.LIDO) {
                            ItemLivro(stringResource(R.string.liv_partilhar_lido), Icons.Rounded.Share) {
                                menu = false; aoPartilhar()
                            }
                        }
                        if (todos.size > 1) {
                            ItemLivro(stringResource(R.string.liv_juntar), Icons.Rounded.Link) { menu = false; juntar = true }
                        }
                        if (palavras.isEmpty()) {
                            ItemLivro(stringResource(R.string.liv_apagar), Icons.Rounded.DeleteOutline, Cores.err) {
                                menu = false
                                ambito.launch { if (vm.apagarLivro(ficha.id)) aoVoltar() }
                            }
                        }
                    }
                }
            },
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 28.dp),
        ) {
            // A capa, o título e o estado.
            Row(verticalAlignment = Alignment.Bottom) {
                CapaLivro(ficha.titulo, ficha.autor, largura = 100.dp, altura = 144.dp, compacta = true)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(ficha.titulo, style = Estilo.grupoTitulo.copy(fontSize = 22.sp), color = Cores.ink)
                    ficha.autor?.let {
                        Spacer(Modifier.height(2.dp))
                        Text(it, style = Estilo.meta.copy(fontSize = 14.sp), color = Cores.ink2)
                    }
                    periodoDeLeitura(textosLivros(), livro)?.let {
                        Spacer(Modifier.height(8.dp))
                        Pilula(it, fundo = Cores.accentSoft, cor = Cores.accentInk)
                    }
                    if (ficha.emCurso) {
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.liv_vem_escolhido), style = Estilo.meta, color = Cores.ink3)
                    }
                }
            }

            // Onde vou: da última palavra ou escrito à mão, e atualiza-se num toque.
            if (leituraAberta) {
                val pagina = paginaOndeVou(palavras, livro.atual)
                val progresso = progressoDoLivro(palavras, ficha.paginas, livro.atual)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { aMarcarPagina = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                progresso != null -> stringResource(R.string.liv_pagina_de, progresso.first, progresso.second)
                                pagina != null -> stringResource(R.string.liv_pagina, pagina)
                                else -> stringResource(R.string.liv_que_pagina)
                            },
                            style = if (pagina == null) Estilo.controloForte.copy(fontSize = 14.sp)
                            else Estilo.meta.copy(fontSize = 13.sp),
                            color = if (pagina == null) Cores.accentInk else Cores.ink2,
                        )
                        progresso?.let { (p, total) ->
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { p.toFloat() / total },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                color = Cores.accent,
                                trackColor = Cores.sunk,
                                drawStopIndicator = {},
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Icon(Icons.Rounded.EditNote, stringResource(R.string.liv_atualizar_pagina), tint = Cores.ink3)
                }
            }

            // Os números: dias, palavras, sabidas.
            val resumo = resumoDoLivro(palavras, livro)
            Spacer(Modifier.height(18.dp))
            FaixaNumeros(
                listOfNotNull(
                    resumo.dias?.let { it.toString() to stringResource(if (resumo.lido) R.string.liv_dias else R.string.liv_dias_a_ler) },
                    palavras.size.toString() to stringResource(if (palavras.size == 1) R.string.prog_palavra else R.string.prog_palavras),
                    resumo.sabidas.toString() to stringResource(R.string.liv_ja_sabes),
                )
            )

            // O que fazer agora, conforme o estado.
            Spacer(Modifier.height(16.dp))
            val rever = if (palavras.size == 1) stringResource(R.string.liv_rever_1) else stringResource(R.string.liv_rever_n, palavras.size)
            when (livro.estado) {
                EstadoLeitura.SEM_LEITURA -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BotaoPrincipal(stringResource(R.string.liv_estou_a_ler), { vm.comecarLivro(ficha.titulo) }, Modifier.weight(1f), altura = 50.dp)
                    BotaoContornado(stringResource(R.string.liv_ja_o_li), aoAcabar, Modifier.weight(1f), altura = 50.dp)
                }
                // A ler: rever em destaque; pausar e acabar lado a lado, por baixo.
                EstadoLeitura.A_LER -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (palavras.isNotEmpty()) {
                        BotaoPrincipal(rever, aoRever, Modifier.fillMaxWidth(), altura = 50.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BotaoContornado(stringResource(R.string.liv_pausar), { vm.pararLivro(ficha.titulo) }, Modifier.weight(1f), altura = 48.dp)
                        BotaoContornado(stringResource(R.string.liv_acabei), aoAcabar, Modifier.weight(1f), altura = 48.dp)
                    }
                }
                EstadoLeitura.PARADO -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BotaoPrincipal(stringResource(R.string.liv_retomar), { vm.comecarLivro(ficha.titulo) }, Modifier.weight(1f), altura = 50.dp)
                    BotaoContornado(stringResource(R.string.liv_acabei), aoAcabar, Modifier.weight(1f), altura = 50.dp)
                }
                EstadoLeitura.LIDO -> Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (palavras.isNotEmpty()) {
                        BotaoPrincipal(rever, aoRever, Modifier.weight(1f), altura = 50.dp)
                    }
                    IconButton(
                        onClick = aoPartilhar,
                        modifier = Modifier.size(50.dp).border(1.dp, Cores.line, CircleShape),
                    ) {
                        Icon(Icons.Rounded.Share, stringResource(R.string.liv_partilhar_lido), tint = Cores.ink)
                    }
                }
            }

            // As palavras, logo a seguir: são o centro da página.
            Spacer(Modifier.height(26.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Overline(stringResource(R.string.liv_palavras), Modifier.weight(1f), cor = Cores.accentInk)
                if (palavras.size > 1) {
                    Text(stringResource(R.string.liv_mais_recente), style = Estilo.meta.copy(fontSize = 12.sp), color = Cores.ink3)
                }
            }
            Spacer(Modifier.height(4.dp))
            if (palavras.isEmpty()) {
                Text(
                    stringResource(R.string.liv_nenhuma_palavra),
                    style = Estilo.texto, color = Cores.ink3,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
            val custam = resumo.aCustar.toSet()
            palavras.forEach { p ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { aoAbrirPalavra(p.chave) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.lemma, style = Estilo.linhaLema.copy(fontSize = 18.sp), color = Cores.ink)
                            if (p.lemma in custam) {
                                Spacer(Modifier.width(8.dp))
                                Pilula(stringResource(R.string.liv_ainda_custa), fundo = Cores.sunk, cor = Cores.ink2)
                            }
                        }
                        significados[p.lemma]?.let {
                            Text(
                                it, style = Estilo.texto.copy(fontSize = 14.sp), color = Cores.ink2,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    p.page?.let {
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.liv_pagina, it), style = Estilo.meta, color = Cores.ink3)
                    }
                }
                HorizontalDivider(color = Cores.line.copy(alpha = 0.6f))
            }

            // Sobre a leitura: as leituras, a nota, e o resto das ações.
            Spacer(Modifier.height(26.dp))
            Overline(stringResource(R.string.liv_sobre_leitura), cor = Cores.accentInk)
            Spacer(Modifier.height(10.dp))
            val forma = RoundedCornerShape(16.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(forma)
                    .background(Cores.card)
                    .border(1.dp, Cores.line, forma),
            ) {
                val leituras = livro.leituras.sortedByDescending { it.iniciadaEm ?: it.terminadaEm ?: 0L }
                leituras.forEach { l ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { leituraAEditar = l }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(textoDaLeitura(textosLivros(), l), style = Estilo.texto, color = Cores.ink)
                            diasDeLeitura(l.iniciadaEm, l.terminadaEm)?.let {
                                Text(if (it == 1) stringResource(R.string.liv_1_dia) else stringResource(R.string.liv_n_dias, it), style = Estilo.meta, color = Cores.ink3)
                            }
                        }
                        Icon(Icons.Rounded.EditNote, stringResource(R.string.liv_corrigir_datas), tint = Cores.ink3)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Cores.line)
                }
                Text(
                    stringResource(if (leituras.isEmpty()) R.string.liv_acrescentar_leitura else R.string.liv_acrescentar_antiga),
                    style = Estilo.controloForte.copy(fontSize = 14.sp),
                    color = Cores.accentInk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { leituraAEditar = Leitura(livroId = ficha.id) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Cores.line)
                Text(
                    ficha.nota ?: stringResource(R.string.liv_escreve_nota),
                    style = if (ficha.nota != null) Estilo.texto.copy(lineHeight = 1.45.em)
                    else Estilo.texto.copy(fontStyle = FontStyle.Italic),
                    color = if (ficha.nota != null) Cores.ink else Cores.ink3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editar = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
            when (livro.estado) {
                EstadoLeitura.LIDO -> TextoAcao(stringResource(R.string.liv_voltar_a_ler)) { vm.comecarLivro(ficha.titulo) }
                else -> {}
            }
        }
    }
}

/** Os números do livro numa faixa: "98 dias · 11 palavras · 8 já sabes". */
@Composable
private fun FaixaNumeros(numeros: List<Pair<String, String>>) {
    val forma = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Cores.card)
            .border(1.dp, Cores.line, forma)
            .height(IntrinsicSize.Min),
    ) {
        numeros.forEachIndexed { i, (numero, rotulo) ->
            if (i > 0) VerticalDivider(color = Cores.line)
            Column(
                Modifier.weight(1f).padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(numero, style = Estilo.numeroEstat.copy(fontSize = 22.sp), color = Cores.accent)
                Text(rotulo, style = Estilo.meta.copy(fontSize = 12.sp), color = Cores.ink2)
            }
        }
    }
}

/** "Em que página vais?": a página onde se pousou o livro, e o total se faltar. */
@Composable
private fun DialogoPagina(
    paginaAtual: Int?,
    paginasDoLivro: Int?,
    aoCancelar: () -> Unit,
    aoGuardar: (pagina: Int, paginasDoLivro: Int?) -> Unit,
) {
    var pagina by rememberSaveable { mutableStateOf(paginaAtual?.toString().orEmpty()) }
    var total by rememberSaveable { mutableStateOf(paginasDoLivro?.toString().orEmpty()) }
    val p = pagina.toIntOrNull()?.takeIf { it > 0 }
    AlertDialog(
        onDismissRequest = aoCancelar,
        containerColor = Cores.card,
        title = { Text(stringResource(R.string.liv_que_pagina), style = Estilo.grupoTitulo.copy(fontSize = 22.sp), color = Cores.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.liv_para_saberes),
                    style = Estilo.ajuda, color = Cores.ink2,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoFormulario(
                        stringResource(R.string.liv_campo_pagina), pagina, { novo -> pagina = novo.filter { it.isDigit() }.take(5) },
                        modifier = Modifier.weight(1f), numerico = true,
                    )
                    CampoFormulario(
                        stringResource(R.string.liv_campo_de_quantas), total, { novo -> total = novo.filter { it.isDigit() }.take(5) },
                        modifier = Modifier.weight(1f), numerico = true,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { p?.let { aoGuardar(it, total.toIntOrNull()?.takeIf { t -> t > 0 }) } },
                enabled = p != null,
                colors = ButtonDefaults.textButtonColors(contentColor = Cores.accentInk),
            ) { Text(stringResource(R.string.comum_guardar), style = Estilo.controloForte) }
        },
        dismissButton = {
            TextButton(
                onClick = aoCancelar,
                colors = ButtonDefaults.textButtonColors(contentColor = Cores.ink2),
            ) { Text(stringResource(R.string.comum_cancelar), style = Estilo.controlo) }
        },
    )
}

@Composable
private fun TextoAcao(texto: String, aoTocar: () -> Unit) {
    Text(
        texto,
        style = Estilo.controloForte.copy(fontSize = 14.sp),
        color = Cores.accentInk,
        modifier = Modifier
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = aoTocar)
            .padding(vertical = 8.dp, horizontal = 2.dp),
    )
}

@Composable
private fun ItemLivro(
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

// --- diálogos ------------------------------------------------------------------------------

/**
 * A ficha do livro: criar ("Adicionar livro") ou editar. Ao editar, um título
 * que já é de outro livro não se aceita, mas oferece-se juntar os dois.
 */
@Composable
private fun DialogoFicha(
    livro: LivroCompleto?,
    aoCancelar: () -> Unit,
    aoCriar: suspend (titulo: String, autor: String?, paginas: Int?, comecar: Boolean, lingua: String) -> Boolean =
        { _, _, _, _, _ -> false },
    aoEditar: suspend (titulo: String, autor: String?, paginas: Int?, nota: String?, lingua: String) -> ResultadoFicha =
        { _, _, _, _, _ -> ResultadoFicha.FEITO },
    aoJuntarCom: (String) -> Unit = {},
    /** Onde se vai, para o campo "Página onde vais" (só com uma leitura aberta). */
    paginaAtual: Int? = null,
    aoMarcarPagina: ((titulo: String, pagina: Int) -> Unit)? = null,
) {
    val ambito = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalResources.current
    val f = livro?.ficha
    var ondeVou by rememberSaveable { mutableStateOf(paginaAtual?.toString().orEmpty()) }
    var titulo by rememberSaveable { mutableStateOf(f?.titulo.orEmpty()) }
    var autor by rememberSaveable { mutableStateOf(f?.autor.orEmpty()) }
    var paginas by rememberSaveable { mutableStateOf(f?.paginas?.toString().orEmpty()) }
    var nota by rememberSaveable { mutableStateOf(f?.nota.orEmpty()) }
    var comecar by rememberSaveable { mutableStateOf(true) }
    var lingua by rememberSaveable { mutableStateOf(f?.lingua ?: Lingua.PT) }
    var conflito by remember { mutableStateOf<String?>(null) }
    var erro by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = aoCancelar,
        containerColor = Cores.card,
        title = {
            Text(
                stringResource(if (livro == null) R.string.liv_adicionar else R.string.liv_ficha),
                style = Estilo.grupoTitulo.copy(fontSize = 22.sp),
                color = Cores.ink,
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CampoFormulario(
                    stringResource(R.string.liv_campo_titulo), titulo, { titulo = it; conflito = null; erro = null },
                    capitalizacao = KeyboardCapitalization.Words,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoFormulario(
                        stringResource(R.string.liv_campo_autor), autor, { autor = it },
                        modifier = Modifier.weight(1f),
                        capitalizacao = KeyboardCapitalization.Words,
                    )
                    CampoFormulario(
                        stringResource(R.string.liv_campo_paginas), paginas,
                        { novo -> paginas = novo.filter { it.isDigit() }.take(5) },
                        modifier = Modifier.width(90.dp),
                        numerico = true,
                    )
                }
                // Em que língua se lê: é a do dicionário em que a pesquisa abre
                // enquanto este for o livro em curso.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.liv_lingua_livro), style = Estilo.controlo.copy(fontSize = 15.sp),
                        color = Cores.ink, modifier = Modifier.weight(1f),
                    )
                    EscolhaLingua(lingua, Lingua.todas, { lingua = it })
                }
                if (livro != null && aoMarcarPagina != null) {
                    CampoFormulario(
                        stringResource(R.string.liv_campo_onde_vais), ondeVou,
                        { novo -> ondeVou = novo.filter { it.isDigit() }.take(5) },
                        modifier = Modifier.width(160.dp),
                        numerico = true,
                    )
                }
                if (livro != null) {
                    CampoFormulario(stringResource(R.string.liv_campo_nota), nota, { nota = it }, linhas = 3, placeholder = stringResource(R.string.liv_nota_placeholder))
                    Text(
                        stringResource(R.string.liv_titulo_muda),
                        style = Estilo.ajuda, color = Cores.ink2,
                    )
                } else {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { comecar = !comecar },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = comecar,
                            onCheckedChange = { comecar = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Cores.accent, uncheckedColor = Cores.ink3, checkmarkColor = Cores.bg,
                            ),
                        )
                        Text(stringResource(R.string.liv_estou_a_le_lo), style = Estilo.controlo.copy(fontSize = 15.sp), color = Cores.ink)
                    }
                }
                conflito?.let { outro ->
                    Text(
                        stringResource(R.string.liv_ja_tens_chamado, outro),
                        style = Estilo.ajuda, color = Cores.ink2,
                    )
                    TextoAcao(stringResource(R.string.liv_juntar_a, outro)) { aoJuntarCom(outro) }
                }
                erro?.let { Text(it, style = Estilo.ajuda, color = Cores.err) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val p = paginas.toIntOrNull()?.takeIf { it > 0 }
                    ambito.launch {
                        if (livro == null) {
                            if (titulo.isBlank()) { erro = ctx.getString(R.string.liv_falta_titulo); return@launch }
                            if (!aoCriar(titulo, autor, p, comecar, lingua)) erro = ctx.getString(R.string.liv_titulo_existe)
                        } else {
                            when (aoEditar(titulo, autor, p, nota, lingua)) {
                                ResultadoFicha.TITULO_EXISTE -> conflito = titulo.trim()
                                ResultadoFicha.TITULO_VAZIO -> erro = ctx.getString(R.string.liv_falta_titulo)
                                ResultadoFicha.FEITO -> {
                                    val novaPagina = ondeVou.toIntOrNull()?.takeIf { it > 0 }
                                    if (novaPagina != null && novaPagina != paginaAtual) {
                                        aoMarcarPagina?.invoke(titulo.trim(), novaPagina)
                                    }
                                }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.textButtonColors(contentColor = Cores.accentInk),
            ) { Text(stringResource(if (livro == null) R.string.comum_adicionar else R.string.comum_guardar), style = Estilo.controloForte) }
        },
        dismissButton = {
            TextButton(
                onClick = aoCancelar,
                colors = ButtonDefaults.textButtonColors(contentColor = Cores.ink2),
            ) { Text(stringResource(R.string.comum_cancelar), style = Estilo.controlo) }
        },
    )
}

/** Juntar este livro a outro: escolhe-se o destino e confirma-se. */
@Composable
private fun DialogoJuntar(
    livro: LivroCompleto,
    palavras: Int,
    outros: List<LivroCompleto>,
    aoCancelar: () -> Unit,
    aoJuntar: (LivroCompleto) -> Unit,
) {
    var destino by remember { mutableStateOf<LivroCompleto?>(null) }
    AlertDialog(
        onDismissRequest = aoCancelar,
        containerColor = Cores.card,
        title = {
            Text(stringResource(R.string.liv_juntar), style = Estilo.grupoTitulo.copy(fontSize = 22.sp), color = Cores.ink)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.liv_juntar_texto),
                    style = Estilo.ajuda, color = Cores.ink2,
                )
                Spacer(Modifier.height(8.dp))
                outros.forEach { o ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { destino = o },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = destino?.ficha?.id == o.ficha.id,
                            onClick = { destino = o },
                            colors = RadioButtonDefaults.colors(selectedColor = Cores.accent, unselectedColor = Cores.ink3),
                        )
                        Text(o.titulo, style = Estilo.texto, color = Cores.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                destino?.let { d ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (palavras == 1) stringResource(R.string.liv_juntar_1, livro.titulo, d.titulo)
                        else stringResource(R.string.liv_juntar_n, livro.titulo, d.titulo, palavras),
                        style = Estilo.ajuda, color = Cores.ink,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { destino?.let(aoJuntar) },
                enabled = destino != null,
                colors = ButtonDefaults.textButtonColors(contentColor = Cores.accentInk),
            ) { Text(stringResource(R.string.liv_juntar_botao), style = Estilo.controloForte) }
        },
        dismissButton = {
            TextButton(
                onClick = aoCancelar,
                colors = ButtonDefaults.textButtonColors(contentColor = Cores.ink2),
            ) { Text(stringResource(R.string.comum_cancelar), style = Estilo.controlo) }
        },
    )
}

/**
 * O resumo ao acabar um livro: em quantos dias se leu, quantas palavras se
 * guardaram, quantas já se sabem e as que ainda custam. Sem festa: um
 * registo. Um livro lido pode partilhar-se como imagem (`aoPartilhar`).
 */
@Composable
internal fun DialogoResumoLivro(
    titulo: String,
    resumo: ResumoLivro,
    aoFechar: () -> Unit,
    aoPartilhar: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = aoFechar,
        containerColor = Cores.card,
        title = {
            Text(
                stringResource(if (resumo.lido) R.string.liv_acabaste else R.string.liv_titulo_aspas, titulo),
                style = Estilo.grupoTitulo.copy(fontSize = 22.sp),
                color = Cores.ink,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(frasesDoResumo(textosLivros(), resumo), style = Estilo.texto.copy(lineHeight = 1.45.em), color = Cores.ink2)
                if (resumo.aCustar.isNotEmpty()) {
                    Column {
                        Text(stringResource(R.string.liv_ainda_custam), style = Estilo.rotulo.copy(fontSize = 13.sp), color = Cores.ink2)
                        Spacer(Modifier.height(4.dp))
                        Text(resumo.aCustar.joinToString(" · "), style = Estilo.corpo.copy(fontSize = 17.sp), color = Cores.ink)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = aoFechar,
                colors = ButtonDefaults.textButtonColors(contentColor = Cores.accentInk),
            ) { Text(stringResource(R.string.comum_fechar), style = Estilo.controloForte) }
        },
        dismissButton = if (resumo.lido && aoPartilhar != null) {
            {
                TextButton(
                    onClick = aoPartilhar,
                    colors = ButtonDefaults.textButtonColors(contentColor = Cores.ink2),
                ) { Text(stringResource(R.string.liv_partilhar_imagem), style = Estilo.controlo) }
            }
        } else null,
    )
}

private enum class QualData { INICIO, FIM }

/**
 * As datas de uma leitura. Sem fim, está a decorrer (ou parada); "Apagar esta
 * leitura" para uma marcada por engano.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogoLeitura(
    leitura: Leitura,
    aoCancelar: () -> Unit,
    aoGuardar: (Leitura) -> Unit,
    aoApagar: (() -> Unit)?,
) {
    var inicio by remember { mutableStateOf(leitura.iniciadaEm?.let { diaDe(it) }) }
    var fim by remember { mutableStateOf(leitura.terminadaEm?.let { diaDe(it) }) }
    var aEscolher by remember { mutableStateOf<QualData?>(null) }
    val i = inicio
    val f = fim
    val invalido = i != null && f != null && f.isBefore(i)

    AlertDialog(
        onDismissRequest = aoCancelar,
        containerColor = Cores.card,
        title = {
            Text(
                stringResource(if (leitura.id == 0L) R.string.liv_uma_leitura else R.string.liv_datas_leitura),
                style = Estilo.grupoTitulo.copy(fontSize = 22.sp),
                color = Cores.ink,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinhaData(stringResource(R.string.liv_comecei), inicio, stringResource(R.string.liv_sem_data)) { aEscolher = QualData.INICIO }
                LinhaData(stringResource(R.string.liv_acabei_data), fim, stringResource(R.string.liv_ainda_a_ler)) { aEscolher = QualData.FIM }
                if (fim != null) TextoAcao(stringResource(R.string.liv_ainda_nao_acabei)) { fim = null }
                if (invalido) {
                    Text(stringResource(R.string.liv_data_invalida), style = Estilo.ajuda, color = Cores.err)
                }
                aoApagar?.let { apagar ->
                    Text(
                        stringResource(R.string.liv_apagar_leitura),
                        style = Estilo.controloForte.copy(fontSize = 14.sp),
                        color = Cores.err,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = apagar)
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    aoGuardar(
                        leitura.copy(
                            iniciadaEm = inicio?.let { millisDoDia(it) },
                            terminadaEm = fim?.let { millisDoDia(it) },
                            parada = leitura.parada && fim == null,
                        )
                    )
                },
                enabled = !invalido && (inicio != null || fim != null),
                colors = ButtonDefaults.textButtonColors(contentColor = Cores.accentInk),
            ) { Text(stringResource(R.string.comum_guardar), style = Estilo.controloForte) }
        },
        dismissButton = {
            TextButton(
                onClick = aoCancelar,
                colors = ButtonDefaults.textButtonColors(contentColor = Cores.ink2),
            ) { Text(stringResource(R.string.comum_cancelar), style = Estilo.controlo) }
        },
    )

    aEscolher?.let { qual ->
        val atual = if (qual == QualData.INICIO) inicio else fim
        // O DatePicker trabalha em UTC: o dia escolhido é a meia-noite UTC.
        val estadoData = rememberDatePickerState(
            initialSelectedDateMillis = (atual ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { aEscolher = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        estadoData.selectedDateMillis?.let { ms ->
                            val dia = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                            if (qual == QualData.INICIO) inicio = dia else fim = dia
                        }
                        aEscolher = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Cores.accentInk),
                ) { Text(stringResource(R.string.liv_escolher), style = Estilo.controloForte) }
            },
            dismissButton = {
                TextButton(
                    onClick = { aEscolher = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = Cores.ink2),
                ) { Text(stringResource(R.string.comum_cancelar), style = Estilo.controlo) }
            },
        ) {
            DatePicker(state = estadoData, showModeToggle = false)
        }
    }
}

@Composable
private fun LinhaData(rotulo: String, dia: LocalDate?, semData: String, aoTocar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = aoTocar)
            .padding(vertical = 10.dp, horizontal = 2.dp),
    ) {
        Text(rotulo, style = Estilo.controlo.copy(fontSize = 15.sp), color = Cores.ink2, modifier = Modifier.width(80.dp))
        Text(
            dia?.format(textosLivros().diaMesAno) ?: semData,
            style = Estilo.controloForte.copy(fontSize = 15.sp),
            color = if (dia != null) Cores.ink else Cores.ink3,
        )
    }
}
