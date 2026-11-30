package no.nav.tsm.oppgave

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import arrow.core.right
import io.opentelemetry.instrumentation.annotations.WithSpan
import java.time.LocalDateTime
import java.util.UUID
import no.nav.tsm.core.model.Oppgave
import no.nav.tsm.core.model.TsmOppgaveType
import no.nav.tsm.ktor.logger
import no.nav.tsm.oppgave.client.OppgaveClient
import no.nav.tsm.oppgave.client.model.OppgaveClientErrors
import no.nav.tsm.oppgave.client.model.OppgaveResponse
import no.nav.tsm.oppgave.client.model.toOpprettOppgaveRequest
import no.nav.tsm.saf.client.SafClient
import no.nav.tsm.saf.client.model.SafErrors
import no.nav.tsm.scheduled.oppgave.db.CreateOppgaveRepository

enum class OppgaveServiceErrors {
    Conflict,
    NotFound,
    NotSupported,
    Error,
}

class OppgaveService(
    private val oppgaveClient: OppgaveClient,
    private val safClient: SafClient,
    private val oppgaveRepository: OppgaveRepository,
    private val createOppgaveRepository: CreateOppgaveRepository,
) {
    val logger = logger()

    @WithSpan
    suspend fun getOppgaver(ident: String): Either<OppgaveClientErrors, List<OppgaveResponse>> {
        // TODO deal with errors? Gjelder kun for henting av oppgaver som foreløpig ikke er i prod
        // Map over til OppgaveServiceErrors
        return oppgaveClient.getOppgaver(ident)
    }

    @WithSpan
    suspend fun storeOppgave(oppgave: Oppgave): Either<OppgaveServiceErrors, UUID> {
        if (oppgave.type != TsmOppgaveType.BEHANDLINGSDAGER) {
            return OppgaveServiceErrors.NotSupported.left()
        }
        // TODO: Karldreas kan vi gjøre inserts bedre? Feilhåndtering, logging etc
        val createdOppgave =
            oppgaveRepository.insert(oppgave) ?: return OppgaveServiceErrors.Error.left()
        createOppgaveRepository.insert(createdOppgave)
        return createdOppgave.right()
    }

    @WithSpan
    suspend fun createOppgave(id: UUID): Either<OppgaveServiceErrors, Oppgave> {
        val oppgave = oppgaveRepository.byId(id)
        if (oppgave == null) {
            logger.warn("Oppgave med id $id ikke funnet")
            return OppgaveServiceErrors.NotFound.left()
        }
        logger.info("found oppggave with sykmeldingId: ${oppgave.sykmeldingId}")

        if (oppgave !is Oppgave.Behandlingsdager) {
            logger.info("Oppgave med id $id er ikke av typen BEHANDLINGSDAGER")
            return OppgaveServiceErrors.NotSupported.left()
        }

        if (oppgave.journalpostId == null) {
            safClient
                .getJournalpost(oppgave.sykmeldingId)
                .fold(
                    ifLeft = { error ->
                        if (error == SafErrors.BAD_REQUEST || error == SafErrors.FORBIDDEN) {
                            return OppgaveServiceErrors.NotSupported.left()
                        } else {
                            return OppgaveServiceErrors.Error.left()
                        }
                    },
                    ifRight = { journalpost ->
                        logger.info(
                            "updating journalpost for oppgave with id $id and journalpostId: ${journalpost.journalpostId}"
                        )
                        updateJournalpostIdForOppgave(
                            id = id,
                            journalpostId = journalpost.journalpostId,
                        )
                    },
                )
        }
        return createInOppgaveApiAndUpdate(id)
    }

    @WithSpan
    suspend fun createInOppgaveApiAndUpdate(id: UUID): Either<OppgaveServiceErrors, Oppgave> =
        either {
            val oppgave =
                ensureNotNull(oppgaveRepository.byId(id)) { OppgaveServiceErrors.NotFound }
            val opprettOppgaveRequest = oppgave.toOpprettOppgaveRequest()
            if (
                oppgaveClient.oppgaveExists(
                    personident = opprettOppgaveRequest.personident,
                    tema = opprettOppgaveRequest.tema,
                    journalpostId = opprettOppgaveRequest.journalpostId,
                    oppgavetype = opprettOppgaveRequest.oppgavetype,
                    sykmeldingId = oppgave.sykmeldingId,
                )
            ) {
                return TODO("Avklare med Karldreas hva vi skal gjøre med duplikater")
            }

            // TODO: dersom en feil: badrequest, forbidden etccc.. istedenfor å sette statur til
            // not_processable, sette til failed, følge med i loggene og fikse det. da vil den
            // kjøres på nytt ved neste jobb og vi slipper å manuelt oppdatere db
            // TODO: Karldreas
            val oppgaveResponse =
                oppgaveClient
                    .createOppgave(oppgave = opprettOppgaveRequest, oppgave.sykmeldingId)
                    .mapLeft { OppgaveServiceErrors.Error }
                    .bind()

            if (oppgaveResponse.opprettetTidspunkt == null) {
                logger.warn(
                    "Oppgave ${oppgaveResponse.id} er opprettet, men mangler opprettetTidspunkt. Bruker currentTime for opprettetTidspunkt"
                )
            }

            logger.info("created oppgave ok for sykmeldingId: $id")

            oppgaveRepository.updateCreatedOppgave(
                id,
                oppgaveResponse.id.toString(),
                oppgaveResponse.opprettetTidspunkt?.toLocalDateTime() ?: LocalDateTime.now(),
            )
        }

    @WithSpan
    suspend fun updateJournalpostIdForOppgave(id: UUID, journalpostId: String): Int {
        return oppgaveRepository.updateJournalpostId(id, journalpostId)
    }
}
