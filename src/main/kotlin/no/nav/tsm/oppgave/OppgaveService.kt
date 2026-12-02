package no.nav.tsm.oppgave

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.right
import io.opentelemetry.instrumentation.annotations.WithSpan
import no.nav.tsm.api.model.OpprettOppgavePayload
import java.sql.SQLException
import java.time.OffsetDateTime
import java.util.UUID
import no.nav.tsm.core.db.dbQuery
import no.nav.tsm.core.model.Oppgave
import no.nav.tsm.core.model.TsmOppgaveType
import no.nav.tsm.ktor.logger
import no.nav.tsm.ktor.teamLogger
import no.nav.tsm.oppgave.client.OppgaveClient
import no.nav.tsm.oppgave.client.model.OppgaveClientErrors
import no.nav.tsm.oppgave.client.model.OppgaveResponse
import no.nav.tsm.oppgave.client.model.toOpprettOppgaveRequest
import no.nav.tsm.pdl.PdlArrowed
import no.nav.tsm.pdl.PdlClient
import no.nav.tsm.pdl.Person
import no.nav.tsm.pdl.getAktorId
import no.nav.tsm.saf.client.SafClient
import no.nav.tsm.saf.client.model.SafErrors
import no.nav.tsm.scheduled.oppgave.db.CreateOppgaveRepository

enum class OppgaveServiceErrors {
    NotFound,
    NotSupported,
    Duplicate,
    Error,
}

class OppgaveService(
    private val oppgaveClient: OppgaveClient,
    private val safClient: SafClient,
    private val pdlClient: PdlArrowed,
    private val oppgaveRepository: OppgaveRepository,
    private val createOppgaveRepository: CreateOppgaveRepository,
) {
    val logger = logger()
    val teamlogger = teamLogger()

    @WithSpan
    suspend fun getOppgaver(ident: String): Either<OppgaveClientErrors, List<OppgaveResponse>> {
        // TODO deal with errors? Gjelder kun for henting av oppgaver som foreløpig ikke er i prod
        // Map over til OppgaveServiceErrors
        return oppgaveClient.getOppgaver(ident)
    }

    @WithSpan
    suspend fun verifyPerson(oppgaveRequest: OpprettOppgavePayload): Either<OppgaveServiceErrors, Person?> {
        if (oppgaveRequest.type == TsmOppgaveType.FORDELING) {
            return null.right()
        }
        val ident = oppgaveRequest.personident ?: return OppgaveServiceErrors.NotSupported.left()

        return pdlClient.getPerson(ident).getOrElse { error ->
            if (error == PdlArrowed.PdlErrors.NotFound) {
                logger.error("Person for sykemdlingId ${oppgaveRequest.sykmeldingId} finnes ikke i PDL, se teamlogs")
                teamlogger.error("Person med ident ${ident} for sykemdlingId ${oppgaveRequest.sykmeldingId} finnes ikke i PDL")
                return OppgaveServiceErrors.NotFound.left()
            }
            logger.error("Unhandled error from tsm-pdl-cache for sykmeldingId: ${oppgaveRequest.sykmeldingId}")
            return OppgaveServiceErrors.Error.left()
        }.right()
    }

    @WithSpan
    suspend fun storeOppgave(oppgave: Oppgave): Either<OppgaveServiceErrors, UUID> {
        if (oppgave !is Oppgave.Behandlingsdager) {
            return OppgaveServiceErrors.NotSupported.left()
        }

        return try {
            val id = dbQuery {
                val createdId = oppgaveRepository.insert(oppgave)
                createOppgaveRepository.insert(createdId)
                createdId
            }
            id.right()
        } catch (e: SQLException) {
            if (e.isDuplicateOppgave()) {
                logger.warn(
                    "Oppgave for sykmeldingId ${oppgave.sykmeldingId} og oppgavetype ${oppgave.oppgaveFelles.oppgaveType} finnes allerede i databasen"
                )
                return OppgaveServiceErrors.Duplicate.left()
            }
            logger.error(
                "Failed to store oppgave and processing job for sykmeldingId ${oppgave.sykmeldingId}",
                e,
            )
            OppgaveServiceErrors.Error.left()
        }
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

        updateJournalpostIdForOppgave(
                id = id,
                sykmeldingId = oppgave.sykmeldingId,
                journalpostId = oppgave.journalpostId,
            )
            .mapLeft { error ->
                return error.left()
            }

        return createInOppgaveApiAndUpdate(id)
    }

    @WithSpan
    private suspend fun createInOppgaveApiAndUpdate(
        id: UUID
    ): Either<OppgaveServiceErrors, Oppgave> {
        val oppgave = checkNotNull(oppgaveRepository.byId(id)) { OppgaveServiceErrors.NotFound } as Oppgave.Behandlingsdager
        val opprettOppgaveRequest = oppgave.toOpprettOppgaveRequest()

        val existingOppgave =
            oppgaveClient
                .getOppgave(
                    aktoerId = oppgave.aktoerId,
                    tema = opprettOppgaveRequest.tema,
                    journalpostId = opprettOppgaveRequest.journalpostId,
                    oppgavetype = opprettOppgaveRequest.oppgavetype,
                    sykmeldingId = oppgave.sykmeldingId,
                )
                .getOrElse { error ->
                    when (error) {
                        OppgaveClientErrors.NotFound -> null
                        else -> {
                            logger.error(
                                "Feil ved henting av oppgave for sykmeldingId ${oppgave.sykmeldingId}. Fikk feil: $error"
                            )
                            return OppgaveServiceErrors.Error.left()
                        }
                    }
                }

        if (existingOppgave != null) {
            logger.warn(
                "Oppgave for id ${oppgave.sykmeldingId} already exists, got oppgaveId: ${existingOppgave.id}. Updating database with existing oppgave."
            )
            return updateOppgaveWithOppgaveIdAndCompletedTime(
                id = id,
                oppgaveId = existingOppgave.id.toString(),
                opprettetTidspunkt = existingOppgave.opprettetTidspunkt,
            )
        }

        val oppgaveResponse =
            oppgaveClient
                .createOppgave(oppgave = opprettOppgaveRequest, oppgave.sykmeldingId)
                .getOrElse { error ->
                    logger.error(
                        "Feil ved oppretting av oppgave for sykmeldingId ${oppgave.sykmeldingId}. Fikk feil: $error"
                    )
                    return OppgaveServiceErrors.Error.left()
                }

        return updateOppgaveWithOppgaveIdAndCompletedTime(
            id = id,
            oppgaveId = oppgaveResponse.id.toString(),
            opprettetTidspunkt = oppgaveResponse.opprettetTidspunkt,
        )
    }

    @WithSpan
    private suspend fun updateOppgaveWithOppgaveIdAndCompletedTime(
        id: UUID,
        oppgaveId: String,
        opprettetTidspunkt: OffsetDateTime?,
    ): Either<OppgaveServiceErrors, Oppgave> {
        if (opprettetTidspunkt == null) {
            logger.warn(
                "Oppgave ${id} er opprettet, men mangler opprettetTidspunkt. Bruker currentTime for opprettetTidspunkt"
            )
        }
        val oppgave =
            oppgaveRepository.updateCreatedOppgave(
                id,
                oppgaveId = oppgaveId,
                opprettetTidspunkt ?: OffsetDateTime.now(),
            )
        logger.info("created oppgave ok for sykmeldingId: ${oppgave.sykmeldingId}")
        return oppgave.right()
    }

    @WithSpan
    private suspend fun updateJournalpostIdForOppgave(
        id: UUID,
        sykmeldingId: String,
        journalpostId: String?,
    ): Either<OppgaveServiceErrors, Unit> {
        if (journalpostId != null) {
            return Unit.right()
        }

        val journalpost =
            safClient.getJournalpost(sykmeldingId).getOrElse { error ->
                when (error) {
                    SafErrors.NOT_FOUND -> {
                        logger.info("Journalpost for sykmeldingId ${sykmeldingId} ikke funnet")
                        return OppgaveServiceErrors.NotFound.left()
                    }

                    else -> {
                        logger.error(
                            "Feil ved henting av journalpost for sykmeldingId ${sykmeldingId}. Fikk feil: $error"
                        )
                        return OppgaveServiceErrors.Error.left()
                    }
                }
            }

        val updated = oppgaveRepository.updateJournalpostId(id, journalpost.journalpostId)
        if (!updated) {
            logger.error("Oppgave med id $id ikke funnet for oppdatering av journalpostId")
            return OppgaveServiceErrors.Error.left()
        }
        logger.info(
            "updated journalpost for oppgave with id $id and journalpostId: ${journalpost.journalpostId}"
        )
        return Unit.right()
    }
}
