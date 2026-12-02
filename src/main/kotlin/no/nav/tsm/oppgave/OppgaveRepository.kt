package no.nav.tsm.oppgave

import java.sql.SQLException
import java.time.OffsetDateTime
import java.util.UUID
import no.nav.tsm.core.db.OppgaveTable
import no.nav.tsm.core.db.dbQuery
import no.nav.tsm.core.model.Oppgave
import no.nav.tsm.core.model.TsmOppgaveType
import no.nav.tsm.pdl.Person
import no.nav.tsm.pdl.getAktorId
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insertReturning
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.updateReturning
import org.postgresql.util.PSQLException

class OppgaveRepository {

    suspend fun insert(oppgave: Oppgave) = dbQuery {
        with(OppgaveTable) {
            insertReturning(returning = listOf(id)) {
                    it[id] = UUID.randomUUID()
                    it[personident] =
                        when (oppgave) {
                            is Oppgave.Nasjonal -> oppgave.personident
                            is Oppgave.Behandlingsdager -> oppgave.personident
                            is Oppgave.Oppfolging -> oppgave.personident
                            is Oppgave.Infotrygd -> oppgave.personident
                            is Oppgave.Utenlandsk -> oppgave.personident
                            is Oppgave.Tilbakedatering -> oppgave.personident
                            else -> null
                        }
                    it[aktoer_id] =
                        when (oppgave) {
                            is Oppgave.Behandlingsdager -> oppgave.aktoerId
                            else -> null
                        }
                    it[tildelt_enhetsnr] =
                        when (oppgave) {
                            is Oppgave.Utenlandsk -> oppgave.tildeltEnhetsnr
                            is Oppgave.Oppfolging -> oppgave.tildeltEnhetsnr
                            else -> null
                        }
                    it[journalpost_id] =
                        when (oppgave) {
                            is Oppgave.Nasjonal -> oppgave.journalpostId
                            is Oppgave.Behandlingsdager -> oppgave.journalpostId
                            is Oppgave.Oppfolging -> oppgave.journalpostId
                            is Oppgave.Infotrygd -> oppgave.journalpostId
                            else -> null
                        }
                    it[behandles_av_applikasjon] = oppgave.oppgaveFelles.behandlesAvApplikasjon.name
                    it[beskrivelse] = oppgave.beskrivelse
                    it[behandlingstema] =
                        when (oppgave) {
                            is Oppgave.Behandlingsdager -> oppgave.behandlingstema
                            else -> null
                        }
                    it[oppgavetype] = oppgave.oppgaveFelles.oppgaveType.name
                    it[behandlingstype] =
                        when (oppgave) {
                            is Oppgave.Utenlandsk -> oppgave.behandlingstype
                            is Oppgave.Tilbakedatering -> oppgave.behandlingsType
                            is Oppgave.Fordeling -> oppgave.behandlingstype
                            else -> null
                        }
                    it[aktiv_dato] = oppgave.aktivDato
                    it[frist_ferdigstillelse] = oppgave.fristFerdigstillelse
                    it[prioritet] = oppgave.oppgaveFelles.prioritet.name
                    it[sykmeldingId] = oppgave.sykmeldingId
                    it[created] = OffsetDateTime.now()
                    it[oppgave_opprettet] = null
                    it[oppgave_id] = null
                    it[tsm_oppgavetype] = oppgave.type.name
                }
                .single()[OppgaveTable.id]
        }
    }

    suspend fun updateJournalpostId(id: UUID, journalpostId: String): Boolean = dbQuery {
        OppgaveTable.update(where = { OppgaveTable.id eq id }) {
            it[journalpost_id] = journalpostId
        } == 1
    }

    suspend fun updateCreatedOppgave(
        id: UUID,
        oppgaveId: String,
        opprettetTidspunkt: OffsetDateTime,
    ) = dbQuery {
        OppgaveTable.updateReturning(where = { OppgaveTable.id eq id }) {
                it[oppgave_id] = oppgaveId
                it[oppgave_opprettet] = opprettetTidspunkt
            }
            .first()
            .toOppgave()
    }

    suspend fun listByIdent(ident: String): List<Oppgave> = dbQuery {
        OppgaveTable.selectAll().where { OppgaveTable.personident eq ident }.map { it.toOppgave() }
    }

    suspend fun byId(id: UUID): Oppgave? = dbQuery {
        OppgaveTable.selectAll().where { OppgaveTable.id eq id }.firstOrNull()?.toOppgave()
    }

    suspend fun listBySykmeldingId(sykmeldingId: String): List<Oppgave> = dbQuery {
        OppgaveTable.selectAll()
            .where { OppgaveTable.sykmeldingId eq sykmeldingId }
            .map { it.toOppgave() }
    }

    fun ResultRow.toOppgave(): Oppgave {
        val type = TsmOppgaveType.valueOf(this[OppgaveTable.tsm_oppgavetype])
        val personident = this[OppgaveTable.personident]
        val sykmeldingId = this[OppgaveTable.sykmeldingId]
        val beskrivelse = this[OppgaveTable.beskrivelse]
        val oppgaveId = this[OppgaveTable.oppgave_id]
        val aktivDato = this[OppgaveTable.aktiv_dato]
        val fristFerdigstillelse = this[OppgaveTable.frist_ferdigstillelse]
        val journalpostId = this[OppgaveTable.journalpost_id]
        return when (type) {
            TsmOppgaveType.UTENLANDSK ->
                Oppgave.Utenlandsk(
                    sykmeldingId = sykmeldingId,
                    personident = requireNotNull(personident),
                    beskrivelse = beskrivelse,
                    oppgaveId = oppgaveId,
                    aktivDato = aktivDato,
                    journalpostId = journalpostId,
                    fristFerdigstillelse = fristFerdigstillelse,
                )

            TsmOppgaveType.NASJONAL ->
                Oppgave.Nasjonal(
                    sykmeldingId = sykmeldingId,
                    personident = requireNotNull(personident),
                    beskrivelse = beskrivelse,
                    journalpostId = this[OppgaveTable.journalpost_id],
                    oppgaveId = oppgaveId,
                    aktivDato = aktivDato,
                    fristFerdigstillelse = fristFerdigstillelse,
                )

            TsmOppgaveType.TILBAKEDATERING ->
                Oppgave.Tilbakedatering(
                    sykmeldingId = sykmeldingId,
                    personident = requireNotNull(personident),
                    beskrivelse = beskrivelse,
                    oppgaveId = oppgaveId,
                    aktivDato = aktivDato,
                    fristFerdigstillelse = fristFerdigstillelse,
                )

            TsmOppgaveType.FORDELING ->
                Oppgave.Fordeling(
                    sykmeldingId = sykmeldingId,
                    beskrivelse = beskrivelse,
                    behandlingstype = this[OppgaveTable.behandlingstype],
                    oppgaveId = oppgaveId,
                    aktivDato = aktivDato,
                    fristFerdigstillelse = fristFerdigstillelse,
                    journalpostId = journalpostId,
                )

            TsmOppgaveType.BEHANDLINGSDAGER ->
                Oppgave.Behandlingsdager(
                    sykmeldingId = sykmeldingId,
                    personident = requireNotNull(personident),
                    aktoerId = requireNotNull(this[OppgaveTable.aktoer_id]),
                    beskrivelse = beskrivelse,
                    journalpostId = this[OppgaveTable.journalpost_id],
                    oppgaveId = oppgaveId,
                    aktivDato = aktivDato,
                    fristFerdigstillelse = fristFerdigstillelse,
                )

            TsmOppgaveType.OPPFOLGING ->
                Oppgave.Oppfolging(
                    sykmeldingId = sykmeldingId,
                    personident = requireNotNull(personident),
                    beskrivelse = beskrivelse,
                    tildeltEnhetsnr = this[OppgaveTable.tildelt_enhetsnr],
                    journalpostId = this[OppgaveTable.journalpost_id],
                    oppgaveId = oppgaveId,
                    aktivDato = aktivDato,
                    fristFerdigstillelse = fristFerdigstillelse,
                )

            TsmOppgaveType.INFOTRYGD ->
                Oppgave.Infotrygd(
                    sykmeldingId = sykmeldingId,
                    personident = requireNotNull(personident),
                    beskrivelse = beskrivelse,
                    journalpostId = this[OppgaveTable.journalpost_id],
                    oppgaveId = oppgaveId,
                    aktivDato = aktivDato,
                    fristFerdigstillelse = fristFerdigstillelse,
                )
        }
    }
}

// TODO test
private const val UNIQUE_VIOLATION_SQL_STATE = "23505"
private const val OPPGAVE_DUPLICATE_CONSTRAINT = "oppgave_dedup_unique"

fun SQLException.isDuplicateOppgave(): Boolean {
    val postgresError =
        generateSequence<Throwable>(this) { it.cause }
            .filterIsInstance<PSQLException>()
            .firstOrNull() ?: return false

    return postgresError.sqlState == UNIQUE_VIOLATION_SQL_STATE &&
        postgresError.serverErrorMessage?.constraint == OPPGAVE_DUPLICATE_CONSTRAINT
}
