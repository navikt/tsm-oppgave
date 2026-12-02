package no.nav.tsm.core.db

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object OppgaveTable : Table("oppgave") {
    val id = javaUUID("id")
    val created = timestampWithTimeZone("created")
    val oppgave_opprettet = timestampWithTimeZone("oppgave_opprettet").nullable()

    val personident = text("personident").nullable()
    val aktoer_id = text("aktoer_id").nullable()
    val tildelt_enhetsnr = text("tildelt_enhetsnr").nullable()
    val journalpost_id = text("journalpost_id").nullable()
    val behandles_av_applikasjon = text("behandles_av_applikasjon").nullable()
    val beskrivelse = text("beskrivelse").nullable()
    val behandlingstema = text("behandlingstema").nullable()
    val oppgavetype = text("oppgavetype")
    val behandlingstype = text("behandlingstype").nullable()
    val aktiv_dato = date("aktiv_dato")
    val status = text("status").nullable()
    val frist_ferdigstillelse = date("frist_ferdigstillelse").nullable()
    val prioritet = text("prioritet")
    val sykmeldingId = text("sykmelding_id")
    val oppgave_id = text("oppgave_id").nullable()
    val tsm_oppgavetype = text("tsm_oppgavetype")
}
