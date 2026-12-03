package no.nav.tsm.api.routes

import arrow.core.getOrElse
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import no.nav.tsm.api.model.OpprettOppgavePayload
import no.nav.tsm.api.model.toOppgave
import no.nav.tsm.ktor.logger
import no.nav.tsm.oppgave.OppgaveService
import no.nav.tsm.oppgave.OppgaveServiceErrors

fun Route.postOppgaveRoutes(oppgaveService: OppgaveService) {
    val logger = logger()
    post("/api/oppgave") {
        logger.info("Routing POST /api/oppgave")
        val oppgaveRequest: OpprettOppgavePayload = call.receive()

        val person =
            oppgaveService.verifyPerson(oppgaveRequest).getOrElse { error ->
                when (error) {
                    OppgaveServiceErrors.NotFound ->
                        return@post call.respond(
                            HttpStatusCode.BadRequest,
                            "Person for sykemeldingId ${oppgaveRequest.sykmeldingId} finnes ikke i PDL",
                        )
                    OppgaveServiceErrors.NotSupported ->
                        return@post call.respond(
                            HttpStatusCode.BadRequest,
                            "Ikke mulig å opprette oppgave for type ${oppgaveRequest.type} uten personident. SykmeldingId: ${oppgaveRequest.sykmeldingId}",
                        )
                    else -> {
                        logger.error("Something went really wrong, check logs")
                        return@post call.respond(HttpStatusCode.InternalServerError)
                    }
                }
            }

        val oppgave = oppgaveRequest.toOppgave(person)
        oppgaveService
            .storeOppgave(oppgave)
            .fold(
                ifLeft = { error ->
                    when (error) {
                        OppgaveServiceErrors.NotSupported ->
                            call.respond(
                                HttpStatusCode.BadRequest,
                                "Ikke mulig å opprette oppgave for type ${oppgaveRequest.type}. SykmeldingId: ${oppgaveRequest.sykmeldingId}",
                            )
                        OppgaveServiceErrors.Duplicate ->
                            call.respond(
                                HttpStatusCode.Conflict,
                                "Oppgave finnes allerede for type ${oppgaveRequest.type}. SykmeldingId: ${oppgaveRequest.sykmeldingId}",
                            )
                        OppgaveServiceErrors.NotFound ->
                            call.respond(
                                HttpStatusCode.BadRequest,
                                "Person for sykemeldingId ${oppgaveRequest.sykmeldingId} finnes ikke i PDL",
                            )
                        else -> {
                            logger.error("Something went really wrong, check logs")
                            call.respond(HttpStatusCode.InternalServerError)
                        }
                    }
                },
                ifRight = { call.respond(HttpStatusCode.Accepted) },
            )
    }
}
