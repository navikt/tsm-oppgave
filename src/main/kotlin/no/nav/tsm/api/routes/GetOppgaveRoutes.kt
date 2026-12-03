package no.nav.tsm.api.routes

import arrow.core.raise.either
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import no.nav.tsm.ktor.logger
import no.nav.tsm.oppgave.OppgaveService
import no.nav.tsm.oppgave.client.model.OppgaveClientErrors

fun Route.getOppgaveRoutes(oppgaveService: OppgaveService) {
    val log = logger()

    get("/api/oppgaver") {
        // TODO: Return not-implemented? Eventuelt ferdigstille implementasjon i Zara
        log.info("Henter oppgaver")
        val ident =
            call.request.headers["ident"]
                ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing ident-header")
        either { oppgaveService.getOppgaver(ident).bind() }
            .fold(
                ifLeft = { error ->
                    when {
                        error == OppgaveClientErrors.NotFound -> {
                            log.info("Did not find oppgave for ident")
                            call.respond(
                                status = HttpStatusCode.NotFound,
                                message = "Did not find oppgave for ident",
                            )
                        }

                        else -> {
                            log.error(
                                "Something went wrong when fetching oppgaver. Got error $error"
                            )
                            call.respond(
                                status = HttpStatusCode.InternalServerError,
                                message = "Internal Server Error",
                            )
                        }
                    }
                },
                ifRight = { call.respond(it) },
            )
    }
}
