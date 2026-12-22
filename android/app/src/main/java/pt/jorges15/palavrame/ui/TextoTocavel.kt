package pt.jorges15.palavrame.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.withTimeoutOrNull
import pt.jorges15.palavrame.data.Lingua
import pt.jorges15.palavrame.ui.theme.Cores

/** Uma palavra dentro de um texto: onde está, e o que se procura ao tocar-lhe. */
internal data class PalavraTocada(val inicio: Int, val fim: Int, val termo: String)

/** Letras, com hífen ou apóstrofo pelo meio: "guarda-chuva", "d'água". */
private val PALAVRA = Regex("\\p{L}[\\p{L}\\p{M}]*(?:[-'’]\\p{L}[\\p{L}\\p{M}]*)*")

/** O pronome agarrado ao verbo: "diz-se", "dar-lhe", "fazê-lo". */
private val PRONOME = Regex("-(?:se|me|te|nos|vos|lhes?|[ln]?[oa]s?)$", RegexOption.IGNORE_CASE)

/** Mais curtas do que isto ("a", "de") são quase sempre toques por engano. */
private const val MINIMO_DE_LETRAS = 3

/**
 * A palavra de `texto` que está na posição `posicao`, ou nula (um espaço, um
 * número, uma palavra curta demais).
 *
 * Em português tira-se o pronome do verbo: as definições estão cheias de
 * "diz-se" e "refere-se", que o dicionário não tem, e "diz" e "refere" tem.
 */
internal fun palavraTocada(texto: String, posicao: Int, lingua: String): PalavraTocada? {
    // `posicao` é um cursor entre letras: tocar na metade direita da última
    // letra dá a posição a seguir a ela, e ainda é a mesma palavra.
    val achada = PALAVRA.findAll(texto)
        .firstOrNull { posicao >= it.range.first && posicao <= it.range.last + 1 } ?: return null
    val termo = if (lingua == Lingua.PT) achada.value.replace(PRONOME, "") else achada.value
    if (termo.length < MINIMO_DE_LETRAS) return null
    return PalavraTocada(achada.range.first, achada.range.last + 1, termo)
}

/** A palavra debaixo do dedo. Fora das linhas do texto não há nenhuma. */
private fun TextLayoutResult.palavraEm(onde: Offset, lingua: String): PalavraTocada? {
    if (onde.y < 0 || onde.y > size.height) return null
    val linha = getLineForVerticalPosition(onde.y)
    if (onde.x < getLineLeft(linha) || onde.x > getLineRight(linha)) return null
    return palavraTocada(layoutInput.text.text, getOffsetForPosition(onde), lingua)
}

/**
 * Um texto em que cada palavra se abre com um toque.
 *
 * Um só detetor para o texto todo, e não uma ligação por palavra: uma
 * `LinkAnnotation` em cada uma criava dezenas de elementos por definição, e o
 * leitor de ecrã anunciava-os todos. As ligações que o texto já traga (as
 * remissões) continuam a funcionar e têm prioridade.
 */
@Composable
internal fun TextoTocavel(
    texto: AnnotatedString,
    lingua: String,
    estilo: TextStyle,
    cor: Color,
    aoTocar: (String) -> Unit,
) {
    var medidas by remember { mutableStateOf<TextLayoutResult?>(null) }
    var premida by remember(texto) { mutableStateOf<PalavraTocada?>(null) }
    val tocar by rememberUpdatedState(aoTocar)
    val marca = Cores.accentSoft
    val mostrado = remember(texto, premida, marca) {
        premida?.let { p ->
            AnnotatedString.Builder(texto).apply {
                addStyle(SpanStyle(background = marca), p.inicio, p.fim)
            }.toAnnotatedString()
        } ?: texto
    }
    Text(
        mostrado,
        style = estilo,
        color = cor,
        onTextLayout = { medidas = it },
        modifier = Modifier.pointerInput(texto, lingua) {
            detectTapGestures(
                onPress = { onde ->
                    // Só marca a palavra se o dedo ficar: senão piscava uma de
                    // cada vez que se rola a página.
                    if (withTimeoutOrNull(120) { tryAwaitRelease() } == null) {
                        premida = medidas?.palavraEm(onde, lingua)
                        try {
                            tryAwaitRelease()
                        } finally {
                            premida = null
                        }
                    }
                },
                onTap = { onde -> medidas?.palavraEm(onde, lingua)?.let { tocar(it.termo) } },
            )
        },
    )
}
