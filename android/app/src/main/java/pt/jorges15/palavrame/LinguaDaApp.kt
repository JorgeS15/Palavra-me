package pt.jorges15.palavrame

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import java.util.Locale

/**
 * A língua da app (1.32): português ou inglês.
 *
 * Por omissão segue a do telemóvel: português para quem o tem em português (de
 * Portugal, do Brasil ou outro), inglês para todas as outras. Em Definições
 * pode escolher-se uma das duas.
 *
 * - **Android 13 e seguintes:** a escolha é a "língua da app" do próprio
 *   sistema (`LocaleManager`), que também aparece nas definições do Android, e
 *   o sistema aplica-a a tudo, notificações incluídas.
 * - **Antes:** guarda-se nas preferências e aplica-se à mão, ao contexto da
 *   atividade e da app (`contexto`), e muda-se recriando a atividade.
 *
 * Não confundir com `Lingua`, que é a língua do **dicionário** em que se
 * procura (PT ou EN, na caixa de pesquisa): são independentes.
 */
object LinguaDaApp {

    /** Seguir o telemóvel. */
    const val SISTEMA = ""
    const val PT = "pt"
    const val EN = "en"
    val opcoes = listOf(SISTEMA, PT, EN)

    private const val CHAVE = "lingua_app"

    private fun prefs(context: Context) =
        context.getSharedPreferences("palavrame", Context.MODE_PRIVATE)

    /** A escolhida: `SISTEMA`, `PT` ou `EN`. */
    fun escolhida(context: Context): String {
        if (Build.VERSION.SDK_INT >= 33) {
            val l = context.getSystemService(LocaleManager::class.java).applicationLocales
            return if (l.isEmpty) SISTEMA else codigo(l[0])
        }
        return prefs(context).getString(CHAVE, SISTEMA) ?: SISTEMA
    }

    fun definir(activity: Activity, codigo: String) {
        prefs(activity).edit().putString(CHAVE, codigo).apply()
        if (Build.VERSION.SDK_INT >= 33) {
            // O sistema guarda-a e recria a atividade sozinho.
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (codigo == SISTEMA) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(codigo)
        } else {
            activity.recreate()
        }
    }

    /** Para o `attachBaseContext` (antes do Android 13): o contexto na língua escolhida. */
    fun contexto(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val codigo = prefs(base).getString(CHAVE, SISTEMA).orEmpty()
        if (codigo == SISTEMA) return base
        val conf = Configuration(base.resources.configuration)
        conf.setLocale(Locale.forLanguageTag(codigo))
        return base.createConfigurationContext(conf)
    }

    /** A língua dos textos em uso: `PT` ou `EN` (a de values/, para todas as outras). */
    fun emUso(context: Context): String = codigo(locale(context))

    /** O `Locale` em uso, para as datas ("3 de março" / "March 3"). */
    fun locale(context: Context): Locale {
        val l = context.resources.configuration.locales[0]
        return if (l.language == PT) l else Locale.ENGLISH
    }

    private fun codigo(l: Locale) = if (l.language == PT) PT else EN
}

/**
 * Textos fora do Compose, nas funções que montam frases (resumos, mensagens).
 * No Android é o `getString` do contexto; nos testes da JVM lê os
 * `strings.xml` (ver `TextosDeTeste`), e assim essas funções continuam
 * testáveis sem Android.
 */
fun interface Textos {
    fun s(@StringRes id: Int, vararg args: Any): String
}

fun Context.textos(): Textos = Textos { id, args -> getString(id, *args) }

/**
 * A língua dos textos em uso, num ecrã: `LinguaDaApp.PT` ou `EN`. Lê a
 * `LocalConfiguration` para voltar a ser chamada quando a língua muda (a
 * atividade já não se recria).
 */
@androidx.compose.runtime.Composable
fun linguaDaAppAgora(): String {
    androidx.compose.ui.platform.LocalConfiguration.current
    return LinguaDaApp.emUso(androidx.compose.ui.platform.LocalContext.current)
}
