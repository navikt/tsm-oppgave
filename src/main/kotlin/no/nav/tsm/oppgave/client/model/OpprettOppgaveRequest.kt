package no.nav.tsm.oppgave.client.model

import java.time.LocalDate
import no.nav.tsm.core.model.Oppgave

data class OpprettOppgaveRequest(
    val personident: String?,
    val tildeltEnhetsnr: String?,
    val journalpostId: String?,
    val beskrivelse: String?,
    val behandlingstype: String?,
    val behandlingstema: String?,
    val behandlesAvApplikasjon: String,
    val aktivDato: LocalDate,
    val fristFerdigstillelse: LocalDate?,
    val oppgavetype: String,
    val prioritet: String,
) {
    val opprettetAvEnhetsnr: String = "9999"
    val tema: String = "SYM"
}

// TODO: test denne
fun Oppgave.toOpprettOppgaveRequest(): OpprettOppgaveRequest {
    when (this) {
        is Oppgave.Behandlingsdager ->
            return OpprettOppgaveRequest(
                personident = personident,
                tildeltEnhetsnr = null,
                journalpostId = checkNotNull(journalpostId),
                beskrivelse = beskrivelse,
                behandlingstype = null,
                behandlingstema = behandlingstema,
                behandlesAvApplikasjon = oppgaveFelles.behandlesAvApplikasjon.name,
                aktivDato = aktivDato,
                fristFerdigstillelse = fristFerdigstillelse,
                oppgavetype = oppgaveFelles.oppgaveType.name,
                prioritet = oppgaveFelles.prioritet.name,
            )
        is Oppgave.Fordeling -> TODO()
        is Oppgave.Infotrygd -> TODO()
        is Oppgave.Nasjonal -> TODO()
        is Oppgave.Oppfolging -> TODO()
        is Oppgave.Tilbakedatering -> TODO()
        is Oppgave.Utenlandsk -> TODO()
    }

    /*
    return OpprettOppgaveRequest(
        personident =
            when (this) {
                is Oppgave.Nasjonal -> personident
                is Oppgave.Oppfolging -> personident
                is Oppgave.Infotrygd -> personident
                is Oppgave.Utenlandsk -> personident
                is Oppgave.Tilbakedatering -> personident
                else -> null
            },
        tildeltEnhetsnr =
            when (this) {
                is Oppgave.Utenlandsk -> tildeltEnhetsnr
                is Oppgave.Oppfolging -> tildeltEnhetsnr
                else -> null
            },
        journalpostId =
            when (this) {
                is Oppgave.Nasjonal -> journalpostId
                is Oppgave.Oppfolging -> journalpostId
                is Oppgave.Infotrygd -> journalpostId
                else -> null
            },
        beskrivelse = beskrivelse,
        behandlingstype =
            when (this) {
                is Oppgave.Utenlandsk -> behandlingstype
                is Oppgave.Tilbakedatering -> behandlingsType
                is Oppgave.Fordeling -> behandlingstype
                else -> null
            },
        behandlingstema =
            when (this) {
                else -> null
            },
        behandlesAvApplikasjon = oppgaveFelles.behandlesAvApplikasjon.name,
        aktivDato = aktivDato,
        fristFerdigstillelse = fristFerdigstillelse,
        oppgavetype = oppgaveFelles.oppgaveType.name,
        prioritet = oppgaveFelles.prioritet.name,
    )*/
}
