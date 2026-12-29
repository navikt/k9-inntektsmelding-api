package no.nav.k9.inntektsmelding.api.tjenester.eksterne.responses;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

import io.swagger.v3.oas.annotations.media.Schema;
import no.nav.k9.inntektsmelding.api.typer.InntektsmeldingStatus;

@Schema(description = "Svar på en innsendt inntektsmelding eller et innsendt refusjonskrav")
public record SendInntektsmeldingResponsDto(
    @Schema(description = "ID-en til inntektsmeldingen som ble mottatt. Samme verdi som inntektsmeldingId når du henter inntektsmeldingen.")
    @NotNull UUID inntektsmeldingId,
    @Schema(description = """
        Status for inntektsmeldingen.
        - `GODKJENT`: inntekten er kontrollert mot A-inntekt og godkjent.
        - `MOTTATT`: A-inntekt var utilgjengelig. Inntektsmeldingen er lagret og blir kontrollert når A-inntekt er tilgjengelig igjen.""")
    @NotNull InntektsmeldingStatus status) {
}
