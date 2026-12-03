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
        is Oppgave.Fordeling ->
            return OpprettOppgaveRequest(
                personident = null,
                tildeltEnhetsnr = null,
                journalpostId = null,
                beskrivelse = beskrivelse,
                behandlingstype = behandlingstype,
                behandlingstema = null,
                behandlesAvApplikasjon = oppgaveFelles.behandlesAvApplikasjon.name,
                aktivDato = aktivDato,
                fristFerdigstillelse = fristFerdigstillelse,
                oppgavetype = oppgaveFelles.oppgaveType.name,
                prioritet = oppgaveFelles.prioritet.name,
            )
        is Oppgave.Infotrygd ->
            return OpprettOppgaveRequest(
                personident = personident,
                tildeltEnhetsnr = null,
                journalpostId = journalpostId,
                beskrivelse = beskrivelse,
                behandlingstype = null,
                behandlingstema = null,
                behandlesAvApplikasjon = oppgaveFelles.behandlesAvApplikasjon.name,
                aktivDato = aktivDato,
                fristFerdigstillelse = fristFerdigstillelse,
                oppgavetype = oppgaveFelles.oppgaveType.name,
                prioritet = oppgaveFelles.prioritet.name,
            )
        is Oppgave.Nasjonal ->
            return OpprettOppgaveRequest(
                personident = personident,
                tildeltEnhetsnr = null,
                journalpostId = journalpostId,
                beskrivelse = beskrivelse,
                behandlingstype = null,
                behandlingstema = null,
                behandlesAvApplikasjon = oppgaveFelles.behandlesAvApplikasjon.name,
                aktivDato = aktivDato,
                fristFerdigstillelse = fristFerdigstillelse,
                oppgavetype = oppgaveFelles.oppgaveType.name,
                prioritet = oppgaveFelles.prioritet.name,
            )
        is Oppgave.Oppfolging ->
            return OpprettOppgaveRequest(
                personident = personident,
                tildeltEnhetsnr = tildeltEnhetsnr,
                journalpostId = journalpostId,
                beskrivelse = beskrivelse,
                behandlingstype = null,
                behandlingstema = null,
                behandlesAvApplikasjon = oppgaveFelles.behandlesAvApplikasjon.name,
                aktivDato = aktivDato,
                fristFerdigstillelse = fristFerdigstillelse,
                oppgavetype = oppgaveFelles.oppgaveType.name,
                prioritet = oppgaveFelles.prioritet.name,
            )
        is Oppgave.Tilbakedatering ->
            return OpprettOppgaveRequest(
                personident = personident,
                tildeltEnhetsnr = null,
                journalpostId = null,
                beskrivelse = beskrivelse,
                behandlingstype = behandlingsType,
                behandlingstema = null,
                behandlesAvApplikasjon = oppgaveFelles.behandlesAvApplikasjon.name,
                aktivDato = aktivDato,
                fristFerdigstillelse = fristFerdigstillelse,
                oppgavetype = oppgaveFelles.oppgaveType.name,
                prioritet = oppgaveFelles.prioritet.name,
            )
        is Oppgave.Utenlandsk ->
            return OpprettOppgaveRequest(
                personident = personident,
                tildeltEnhetsnr = tildeltEnhetsnr,
                journalpostId = null,
                beskrivelse = beskrivelse,
                behandlingstype = behandlingstype,
                behandlingstema = null,
                behandlesAvApplikasjon = oppgaveFelles.behandlesAvApplikasjon.name,
                aktivDato = aktivDato,
                fristFerdigstillelse = fristFerdigstillelse,
                oppgavetype = oppgaveFelles.oppgaveType.name,
                prioritet = oppgaveFelles.prioritet.name,
            )
    }
}
