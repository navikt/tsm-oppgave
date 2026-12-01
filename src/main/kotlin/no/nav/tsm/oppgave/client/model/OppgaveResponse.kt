package no.nav.tsm.oppgave.client.model

import java.time.LocalDate
import java.time.OffsetDateTime

data class GetOppgaveResponse(val antallTreffTotalt: Int, val oppgaver: List<OppgaveResponse>)

data class OppgaveResponse(
    val id: Int,
    val versjon: Int? = null,
    val tildeltEnhetsnr: String? = null,
    val opprettetAvEnhetsnr: String? = null,
    val aktoerId: String? = null,
    val journalpostId: String? = null,
    val behandlesAvApplikasjon: String? = null,
    val saksreferanse: String? = null,
    val tilordnetRessurs: String? = null,
    val beskrivelse: String? = null,
    val tema: String? = null,
    val oppgavetype: String,
    val behandlingstype: String? = null,
    val aktivDato: LocalDate,
    val fristFerdigstillelse: LocalDate? = null,
    val prioritet: String,
    val status: String? = null,
    val mappeId: Int? = null,
    val opprettetTidspunkt: OffsetDateTime? = null,
)
