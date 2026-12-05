package pt.jorges15.palavrame.jogo

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import pt.jorges15.palavrame.data.Lingua
import pt.jorges15.palavrame.MainActivity
import pt.jorges15.palavrame.PalavrameApp
import pt.jorges15.palavrame.R
import pt.jorges15.palavrame.data.Preferencias
import pt.jorges15.palavrame.data.UtilizadorDb
import java.util.concurrent.TimeUnit

/**
 * O lembrete diário.
 *
 * Três decisões que se explicam melhor juntas:
 *
 * * **`WorkManager` e não alarmes exatos.** A hora não precisa de ser ao
 *   segundo, e desde o Android 12 um alarme exato exige uma permissão
 *   especial que o utilizador vê e que esta app não tem como justificar.
 * * **Sem botões de resposta na notificação.** Com definições longas o
 *   Android trunca-as, e uma resposta truncada é uma pergunta injusta.
 * * **Não se notifica se não houver nada vencido.** É o comportamento
 *   honesto: a repetição espaçada existe precisamente para não perguntar o
 *   que já está sabido. Uma app que avisa todos os dias mesmo sem ter nada a
 *   dizer ensina a ignorar o aviso.
 *
 * Continua a **não haver permissão de rede**. Tudo isto acontece no
 * dispositivo.
 */
object Lembrete {

    const val CANAL = "revisao"
    const val EXTRA_ABRIR_JOGO = "abrir_jogo"

    /** A palavra que a notificação anunciou — é essa que o jogo tem de fazer. */
    const val EXTRA_LEMA = "lema"
    private const val TRABALHO = "lembrete-diario"
    private const val ETIQUETA = "lembretes"
    private const val ID_NOTIFICACAO = 1

    /**
     * (Re)agenda os lembretes do dia. Chamar sempre que a preferência mudar.
     *
     * Um trabalho periódico por hora, cada um de 24 em 24 horas e com o seu
     * próprio atraso inicial. É mais simples e mais robusto do que um
     * trabalho único que se reagenda a si próprio depois de cada disparo:
     * se o sistema matar um, os outros continuam, e reconfigurar é só voltar
     * a chamar isto.
     *
     * Cancelam-se as horas que deixam de existir, senão ficavam a tocar ao
     * lado das novas. As que se mantêm são atualizadas e não canceladas:
     * cancelar tudo antes de agendar podia matar o próprio lembrete que
     * estivesse a correr nesse momento (o reagendamento ao arrancar pode
     * acontecer dentro do processo aberto pelo lembrete).
     */
    fun agendar(context: Context, quantos: Int, inicio: Int, fim: Int) {
        val gestor = WorkManager.getInstance(context)
        val horas = horasDosLembretes(quantos, inicio, fim)
        (0..23).filter { it !in horas }.forEach { gestor.cancelUniqueWork("$TRABALHO-$it") }

        horas.forEach { hora ->
            val pedido = pedidoPara(hora)
                .setInitialDelay(minutosAte(hora), TimeUnit.MINUTES)
                .build()
            gestor.enqueueUniquePeriodicWork(
                "$TRABALHO-$hora", ExistingPeriodicWorkPolicy.UPDATE, pedido
            )
        }
        preferenciasInternas(context).edit()
            .putString(CHAVE_AGENDADO, assinatura(quantos, inicio, fim)).apply()
    }

    /**
     * Volta a pôr o lembrete de uma hora à hora certa. O worker chama isto ao
     * acabar cada execução.
     *
     * O trabalho periódico conta as 24 h a partir da última execução, não da
     * hora marcada. Se o sistema atrasava o das 9h para as 11h (Doze, bateria
     * fraca), passava a correr às 11h daí em diante, e a mudança da hora
     * deslocava tudo uma hora; nada o corrigia. Aqui marca-se a execução
     * seguinte para a próxima ocorrência da hora escolhida
     * (`setNextScheduleTimeOverride`, WorkManager 2.9 em diante).
     *
     * Com `UPDATE`, como em `agendar`: não se cancela o trabalho que está a
     * correr (é o próprio que chama isto). E continua sem alarmes exatos.
     */
    fun realinhar(context: Context, hora: Int) {
        val pedido = pedidoPara(hora)
            .setNextScheduleTimeOverride(proximaOcorrencia(hora, System.currentTimeMillis()))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "$TRABALHO-$hora", ExistingPeriodicWorkPolicy.UPDATE, pedido
        )
    }

    /** O pedido periódico de uma hora, com a hora nos dados (para o realinhar). */
    private fun pedidoPara(hora: Int) =
        PeriodicWorkRequestBuilder<LembreteWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    // Só quando a bateria não está em apuros. Um jogo de
                    // vocabulário não vale a última percentagem de ninguém.
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .setInputData(workDataOf(DADO_HORA to hora))
            .addTag(ETIQUETA)

    /** A hora de cada trabalho, nos dados do pedido. */
    const val DADO_HORA = "hora"

    fun cancelar(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(ETIQUETA)
        preferenciasInternas(context).edit().remove(CHAVE_AGENDADO).apply()
    }

    /**
     * Garante que o que está agendado corresponde às preferências. Chamar ao
     * arrancar a app.
     *
     * Só as Definições agendavam. Quem ligou os lembretes com a predefinição
     * antiga (1 por dia, às 21h) e nunca mexeu no número ficava com esse
     * agendamento para sempre, enquanto o ecrã — que lê as preferências, com a
     * predefinição nova — dizia "9h, 13h, 17h, 21h". Compara-se a assinatura do
     * que foi agendado com a das preferências e reagenda-se só se divergirem:
     * reagendar a cada arranque reiniciaria os atrasos sem necessidade.
     */
    fun garantirAgendamento(context: Context, ligado: Boolean, quantos: Int, inicio: Int, fim: Int) {
        if (!ligado) return
        val agendado = preferenciasInternas(context).getString(CHAVE_AGENDADO, null)
        if (agendado != assinatura(quantos, inicio, fim)) {
            agendar(context, quantos, inicio, fim)
        }
    }

    // O "v2:" força um reagendamento único em quem atualiza: os trabalhos
    // agendados pelas versões anteriores não levam a hora nos dados, e sem
    // ela o worker não se consegue realinhar.
    private fun assinatura(quantos: Int, inicio: Int, fim: Int) =
        "v2:" + horasDosLembretes(quantos, inicio, fim).joinToString(",")

    private fun preferenciasInternas(context: Context) =
        context.getSharedPreferences("palavrame", Context.MODE_PRIVATE)

    private const val CHAVE_AGENDADO = "lembretes_agendados"

    fun criarCanal(context: Context) {
        // Sem verificar a versão: o minSdk é 26, e os canais existem desde aí.
        // O nome do canal é o do sistema: muda de língua quando se volta a
        // criar o canal (a cada lembrete), como o Android permite.
        val canal = NotificationChannel(
            CANAL, context.getString(R.string.lembrete_canal), NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.lembrete_canal_desc)
        }
        context.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(canal)
    }

    /**
     * As notificações da app chegam mesmo: há autorização e não estão
     * desligadas nas definições do sistema (o que também pode acontecer em
     * versões do Android sem pedido de autorização).
     */
    fun notificacoesAtivas(context: Context): Boolean =
        temPermissao(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun temPermissao(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    fun mostrar(context: Context, lemma: String, lingua: String = Lingua.PT) {
        if (!temPermissao(context)) return
        // O que viaja é a chave (`chaveDe`): o lema, com a língua à frente se
        // não for português. O título mostra só a palavra.
        val chave = chaveDe(lemma, lingua)
        criarCanal(context)

        val abrir = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_ABRIR_JOGO, true)
            // A palavra viaja com o *intent*. Sem isto, a app voltava a
            // escolher ao abrir, e bastava registares uma palavra nova entre
            // a notificação e o toque para o jogo perguntar outra coisa — as
            // palavras acabadas de registar são as primeiras da fila.
            putExtra(EXTRA_LEMA, chave)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendente = PendingIntent.getActivity(
            context, 0, abrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Sem a palavra: a versão do ecrã bloqueado, sempre, e a de toda a
        // parte para quem desligou "Mostrar a palavra nas notificações".
        fun base() = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setContentIntent(pendente)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        val semPalavra = base()
            .setContentTitle(context.getString(R.string.lembrete_titulo_sem_palavra))
            .setContentText(context.getString(R.string.lembrete_texto))
            .build()

        val notificacao = if (Preferencias.palavraNasNotificacoes(context)) {
            base()
                // A palavra aparece; a definição não. Se a notificação
                // respondesse à pergunta, não valia a pena abrir a app.
                .setContentTitle(context.getString(R.string.lembrete_titulo, lemma))
                .setContentText(context.getString(R.string.lembrete_texto))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(semPalavra)
                .build()
        } else {
            semPalavra
        }

        // A autorização confirmou-se no início (`temPermissao`), mas pode ser
        // retirada nas definições do sistema entretanto: sem ela, não se
        // notifica e não se marca nada como anunciado.
        try {
            NotificationManagerCompat.from(context).notify(ID_NOTIFICACAO, notificacao)
        } catch (e: SecurityException) {
            return
        }
        preferenciasInternas(context).edit().putString(CHAVE_ANUNCIADA, chave).apply()
    }

    /**
     * Tira a notificação da barra se anunciava a palavra `chave` (ver `chaveDe`). O jogo chama isto a
     * cada resposta.
     *
     * Sem isto, quem revia em "Rever" a palavra que a notificação anunciava
     * ficava com o aviso lá, e tocar-lhe abria outra palavra (ou "Nada a
     * rever"): a notificação prometia uma coisa que já não existia. Só se tira
     * a da mesma palavra; uma notificação de outra continua a ser verdade.
     */
    fun esquecerSeAnunciou(context: Context, chave: String) {
        val prefs = preferenciasInternas(context)
        if (prefs.getString(CHAVE_ANUNCIADA, null) != chave) return
        NotificationManagerCompat.from(context).cancel(ID_NOTIFICACAO)
        prefs.edit().remove(CHAVE_ANUNCIADA).apply()
    }

    /** A palavra da última notificação mostrada. */
    private const val CHAVE_ANUNCIADA = "lembrete_anunciado"
}

/**
 * Corre uma vez por dia e decide se há alguma coisa a dizer.
 *
 * Toda a decisão está na `utilizador.db`: se não há palavras vencidas, não há
 * notificação. O dicionário nem sequer é aberto.
 */
class LembreteWorker(
    context: Context,
    parametros: WorkerParameters,
) : CoroutineWorker(context, parametros) {

    override suspend fun doWork(): Result = try {
        lembrar()
    } finally {
        // Haja ou não palavra para anunciar, a execução seguinte volta à hora
        // escolhida (ver `Lembrete.realinhar`).
        val hora = inputData.getInt(Lembrete.DADO_HORA, -1)
        if (hora >= 0) Lembrete.realinhar(applicationContext, hora)
    }

    private suspend fun lembrar(): Result {
        // O dicionário é preciso para saber se a palavra é **jogável** — sem
        // isso, o lembrete anunciava palavras que o jogo depois descartava.
        // Ver `escolherPalavra`.
        val app = applicationContext as? PalavrameApp
        // Num processo iniciado só para o worker, o dicionário pode ainda não
        // estar aberto. Sem ele, NENHUMA palavra conta como jogável e o
        // lembrete ficava mudo mesmo havendo palavras vencidas. Abre-se aqui.
        if (app != null) Lingua.todas.filter { app.dicionario(it) == null }.forEach { app.abrirDicionario(it) }

        val palavra = escolherPalavra(
            dicionarios = { l -> app?.dicionario(l) },
            utilizador = UtilizadorDb.obter(applicationContext),
            agora = System.currentTimeMillis(),
        ) ?: return Result.success()

        Lembrete.mostrar(applicationContext, palavra.lemma, palavra.lingua)
        return Result.success()
    }
}
