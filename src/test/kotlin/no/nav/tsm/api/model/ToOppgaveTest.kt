package no.nav.tsm.api.model

import io.kotest.matchers.shouldBe
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import no.nav.tsm.core.model.Behandlingstema
import no.nav.tsm.core.model.Behandlingstype
import no.nav.tsm.core.model.Oppgave
import no.nav.tsm.core.model.TildeltEnhetsnr
import no.nav.tsm.core.model.TsmOppgaveType
import no.nav.tsm.ktor.core.SimpleNavn
import no.nav.tsm.pdl.Ident
import no.nav.tsm.pdl.IdentGruppe
import no.nav.tsm.pdl.Person
import org.junit.Test

class ToOppgaveTest {
    val IDENT = "11111111111"
    val AKTOERID = "22222222222"
    val SYKMELDING_ID = "SYKMELDING_ID"

    val person =
        Person(
            navn = SimpleNavn("Test", null, "Testesen"),
            foedselsdato = LocalDate.now(),
            identer =
                listOf(
                    Ident(IDENT, IdentGruppe.FOLKEREGISTERIDENT, false),
                    Ident(AKTOERID, IdentGruppe.AKTORID, false),
                ),
            falskIdent = false,
            doed = false,
            doedsdato = null,
        )

    @Test
    fun `map Utenlandsk request to Oppgave`() = runTest {
        val utenlandskRequest =
            OpprettOppgavePayload(
                personident = IDENT,
                sykmeldingId = SYKMELDING_ID,
                fristFerdigstillelse = LocalDate.now(),
                beskrivelse = null,
                tildeltEnhetsnr = null,
                journalpostId = null,
                behandlingstype = null,
                type = TsmOppgaveType.UTENLANDSK,
            )
        val oppgave = utenlandskRequest.toOppgave(null) as Oppgave.Utenlandsk
        oppgave.type shouldBe TsmOppgaveType.UTENLANDSK
        oppgave.personident shouldBe utenlandskRequest.personident
        oppgave.sykmeldingId shouldBe utenlandskRequest.sykmeldingId
        oppgave.journalpostId shouldBe utenlandskRequest.journalpostId
        oppgave.tildeltEnhetsnr shouldBe TildeltEnhetsnr.UTLAND.verdi
        oppgave.behandlingstype shouldBe Behandlingstype.UTLAND.verdi
    }

    @Test
    fun `map Nasjonal request to Oppgave`() = runTest {
        val nasjonalOppgaveRequest =
            OpprettOppgavePayload(
                personident = IDENT,
                sykmeldingId = SYKMELDING_ID,
                fristFerdigstillelse = LocalDate.now(),
                beskrivelse = null,
                tildeltEnhetsnr = null,
                journalpostId = null,
                behandlingstype = null,
                type = TsmOppgaveType.NASJONAL,
            )
        val oppgave = nasjonalOppgaveRequest.toOppgave(null) as Oppgave.Nasjonal
        oppgave.type shouldBe TsmOppgaveType.NASJONAL
        oppgave.personident shouldBe nasjonalOppgaveRequest.personident
        oppgave.sykmeldingId shouldBe nasjonalOppgaveRequest.sykmeldingId
        oppgave.journalpostId shouldBe nasjonalOppgaveRequest.journalpostId
    }

    @Test
    fun `map Tilbakedatering request to Oppgave`() = runTest {
        val tilbakedateringRequest =
            OpprettOppgavePayload(
                personident = IDENT,
                sykmeldingId = SYKMELDING_ID,
                fristFerdigstillelse = LocalDate.now(),
                beskrivelse = null,
                tildeltEnhetsnr = null,
                journalpostId = null,
                behandlingstype = null,
                type = TsmOppgaveType.TILBAKEDATERING,
            )
        val oppgave = tilbakedateringRequest.toOppgave(null) as Oppgave.Tilbakedatering
        oppgave.type shouldBe TsmOppgaveType.TILBAKEDATERING
        oppgave.personident shouldBe tilbakedateringRequest.personident
        oppgave.sykmeldingId shouldBe tilbakedateringRequest.sykmeldingId
        oppgave.behandlingsType shouldBe Behandlingstype.TILBAKEDATERING.verdi
    }

    @Test
    fun `map Fordeling request to Oppgave`() = runTest {
        val fordelingsRequest =
            OpprettOppgavePayload(
                personident = IDENT,
                sykmeldingId = SYKMELDING_ID,
                fristFerdigstillelse = LocalDate.now(),
                beskrivelse = null,
                tildeltEnhetsnr = null,
                journalpostId = null,
                behandlingstype = "test",
                type = TsmOppgaveType.FORDELING,
            )
        val oppgave = fordelingsRequest.toOppgave(null) as Oppgave.Fordeling
        oppgave.type shouldBe TsmOppgaveType.FORDELING
        oppgave.sykmeldingId shouldBe fordelingsRequest.sykmeldingId
        oppgave.behandlingstype shouldBe "test"
    }

    @Test
    fun `map Behandlingsdager request to Oppgave`() = runTest {
        val behandlingsdagerRequest =
            OpprettOppgavePayload(
                personident = IDENT,
                sykmeldingId = SYKMELDING_ID,
                fristFerdigstillelse = LocalDate.now(),
                beskrivelse = null,
                tildeltEnhetsnr = null,
                journalpostId = null,
                behandlingstype = null,
                type = TsmOppgaveType.BEHANDLINGSDAGER,
            )
        val oppgave = behandlingsdagerRequest.toOppgave(person) as Oppgave.Behandlingsdager
        oppgave.type shouldBe TsmOppgaveType.BEHANDLINGSDAGER
        oppgave.sykmeldingId shouldBe behandlingsdagerRequest.sykmeldingId
        oppgave.behandlingstema shouldBe Behandlingstema.BEHANDLINGSDAGER.verdi
    }

    @Test
    fun `map Oppfolging request to Oppgave`() = runTest {
        val oppfolgingRequest =
            OpprettOppgavePayload(
                personident = IDENT,
                sykmeldingId = SYKMELDING_ID,
                fristFerdigstillelse = LocalDate.now(),
                beskrivelse = null,
                tildeltEnhetsnr = null,
                journalpostId = null,
                behandlingstype = null,
                type = TsmOppgaveType.OPPFOLGING,
            )
        val oppgave = oppfolgingRequest.toOppgave(null) as Oppgave.Oppfolging
        oppgave.type shouldBe TsmOppgaveType.OPPFOLGING
        oppgave.sykmeldingId shouldBe oppfolgingRequest.sykmeldingId
    }

    @Test
    fun `map Infotrygd request to Oppgave`() = runTest {
        val infotrygdRequest =
            OpprettOppgavePayload(
                personident = IDENT,
                sykmeldingId = SYKMELDING_ID,
                fristFerdigstillelse = LocalDate.now(),
                beskrivelse = null,
                tildeltEnhetsnr = null,
                journalpostId = null,
                behandlingstype = null,
                type = TsmOppgaveType.INFOTRYGD,
            )
        val oppgave = infotrygdRequest.toOppgave(null) as Oppgave.Infotrygd
        oppgave.type shouldBe TsmOppgaveType.INFOTRYGD
        oppgave.sykmeldingId shouldBe infotrygdRequest.sykmeldingId
    }
}
