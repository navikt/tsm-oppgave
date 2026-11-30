package no.nav.tsm.oppgave.client

import arrow.core.Either
import no.nav.tsm.oppgave.client.model.OppgaveClientErrors
import no.nav.tsm.oppgave.client.model.OppgaveResponse
import no.nav.tsm.oppgave.client.model.OpprettOppgaveRequest

sealed interface OppgaveClient {

    suspend fun getOppgaver(ident: String): Either<OppgaveClientErrors, List<OppgaveResponse>>

    suspend fun oppgaveExists(
        personident: String?,
        tema: String,
        journalpostId: String?,
        oppgavetype: String,
        sykmeldingId: String,
    ): Boolean

    suspend fun createOppgave(
        oppgave: OpprettOppgaveRequest,
        sykmeldingId: String,
    ): Either<OppgaveClientErrors, OppgaveResponse>
}
