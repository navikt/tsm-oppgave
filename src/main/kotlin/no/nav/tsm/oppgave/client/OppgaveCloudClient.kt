package no.nav.tsm.oppgave.client

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.serialization.jackson3.*
import io.ktor.server.plugins.di.annotations.*
import io.opentelemetry.api.trace.Span
import io.opentelemetry.instrumentation.annotations.WithSpan
import java.util.*
import no.nav.tsm.core.Environment
import no.nav.tsm.core.toFssCluster
import no.nav.tsm.ktor.auth.texas.Texas
import no.nav.tsm.ktor.logger
import no.nav.tsm.ktor.teamLogger
import no.nav.tsm.oppgave.client.model.GetOppgaveResponse
import no.nav.tsm.oppgave.client.model.OppgaveClientErrors
import no.nav.tsm.oppgave.client.model.OppgaveResponse
import no.nav.tsm.oppgave.client.model.OpprettOppgaveRequest

class OppgaveCloudClient(
    @Named("RetryHttpClient") httpClient: HttpClient,
    private val texasClient: Texas,
    private val environment: Environment,
) : OppgaveClient {
    private val logger = logger()
    private val teamlogger = teamLogger()

    private val httpClient: HttpClient = httpClient.config {
        install(ContentNegotiation) { jackson {} }
    }

    // TODO: kanskje vi må sende med en liste med identer
    @WithSpan
    override suspend fun getOppgaver(
        ident: String
    ): Either<OppgaveClientErrors, List<OppgaveResponse>> {
        val span = Span.current()
        val (accessToken) = this.getToken()
        val xCorrelationId = UUID.randomUUID().toString()

        val response =
            httpClient.get("${environment.external().oppgaveApi.url}/api/v1/oppgaver") {
                header("Authorization", "Bearer $accessToken")
                header("X-Correlation-ID", xCorrelationId)
                parameter("aktoerId", ident)
                contentType(ContentType.Application.Json)
            }

        if (!response.status.isSuccess()) {
            logger.error("oppgave-api responded with status ${response.status}")
            teamlogger.error("oppgave-api error response: ${response.bodyAsText()}")
        }

        return when {
            response.status.isSuccess() -> {
                span.setAttribute("client.outcome", "ok")
                response.body<GetOppgaveResponse>().oppgaver.right()
            }

            response.status == HttpStatusCode.NotFound -> {
                span.setAttribute("client.outcome", "not-found")
                OppgaveClientErrors.NotFound.left()
            }

            response.status == HttpStatusCode.Unauthorized -> {
                span.setAttribute("client.outcome", "Unauthorized")
                OppgaveClientErrors.Unauthorized.left()
            }

            response.status == HttpStatusCode.BadRequest -> {
                span.setAttribute("client.outcome", "BadRequest")
                OppgaveClientErrors.BadRequest.left()
            }

            else -> {
                span.setAttribute("client.outcome", response.status.toString())
                OppgaveClientErrors.Unknown.left()
            }
        }
    }

    @WithSpan
    override suspend fun getOppgave(
        personident: String?,
        tema: String,
        journalpostId: String?,
        oppgavetype: String,
        sykmeldingId: String,
    ): Either<OppgaveClientErrors, OppgaveResponse> {
        val span = Span.current()
        val (accessToken) = this.getToken()
        val response =
            httpClient.get("${environment.external().oppgaveApi.url}/api/v1/oppgaver") {
                header("Authorization", "Bearer $accessToken")
                header("X-Correlation-ID", sykmeldingId)
                parameter(
                    "aktoerId",
                    personident,
                ) // TODO: Kan vi ha personident i URL her? TRENGER vi den? TODO: Hent aktørId fra
                // PDL cache og sett på sealed interface
                parameter("tema", tema)
                parameter("oppgavetype", oppgavetype)
                parameter("journalpostId", journalpostId)
                parameter("statuskategori", "AAPEN")
                parameter("sorteringsrekkefolge", "ASC")
                parameter("sorteringsfelt", "FRIST")
                parameter("limit", "10")
                contentType(ContentType.Application.Json)
            }

        if (!response.status.isSuccess()) {
            logger.error("oppgave-api responded with status ${response.status}")
            teamlogger.error("oppgave-api error response: ${response.bodyAsText()}")
        }

        return when {
            response.status.isSuccess() -> {
                span.setAttribute("client.outcome", "ok")
                response.body<GetOppgaveResponse>().oppgaver.first().right()
            }

            response.status == HttpStatusCode.NotFound -> {
                span.setAttribute("client.outcome", "not-found")
                OppgaveClientErrors.NotFound.left()
            }

            response.status == HttpStatusCode.Unauthorized -> {
                span.setAttribute("client.outcome", "Unauthorized")
                OppgaveClientErrors.Unauthorized.left()
            }

            response.status == HttpStatusCode.BadRequest -> {
                span.setAttribute("client.outcome", "BadRequest")
                OppgaveClientErrors.BadRequest.left()
            }

            else -> {
                span.setAttribute("client.outcome", response.status.toString())
                OppgaveClientErrors.Unknown.left()
            }
        }
    }

    @WithSpan
    override suspend fun createOppgave(
        oppgave: OpprettOppgaveRequest,
        sykmeldingId: String,
    ): Either<OppgaveClientErrors, OppgaveResponse> {
        val span = Span.current()
        val (accessToken) = this.getToken()

        val response =
            httpClient.post("${environment.external().oppgaveApi.url}/api/v1/oppgaver") {
                header("Authorization", "Bearer $accessToken")
                header("X-Correlation-ID", sykmeldingId)
                contentType(ContentType.Application.Json)
                setBody(oppgave)
            }

        if (!response.status.isSuccess()) {
            logger.error("oppgave-api responded with status ${response.status}")
            teamlogger.error("oppgave-api error response: ${response.bodyAsText()}")
        }

        return when {
            response.status.isSuccess() -> {
                span.setAttribute("client.outcome", "ok")
                logger.info(
                    "Oppgave created for sykmeldingId $sykmeldingId, oppgaveId: ${response.body<OppgaveResponse>().id}"
                )
                response.body<OppgaveResponse>().right()
            }

            response.status == HttpStatusCode.Unauthorized -> {
                span.setAttribute("client.outcome", "Unauthorized")
                OppgaveClientErrors.Unauthorized.left()
            }

            response.status == HttpStatusCode.BadRequest -> {
                span.setAttribute("client.outcome", "BadRequest")
                OppgaveClientErrors.BadRequest.left()
            }

            response.status == HttpStatusCode.Forbidden -> {
                span.setAttribute("client.outcome", "Forbidden")
                OppgaveClientErrors.Forbidden.left()
            }

            else -> {
                span.setAttribute("client.outcome", response.status.toString())
                OppgaveClientErrors.Unknown.left()
            }
        }
    }

    private suspend fun getToken() =
        texasClient.entraIdToken(
            "oppgavehandtering",
            "oppgave",
            cluster = environment.runtime.cluster.toFssCluster(),
        )
}
