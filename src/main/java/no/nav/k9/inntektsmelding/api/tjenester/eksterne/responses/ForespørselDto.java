package no.nav.k9.inntektsmelding.api.tjenester.eksterne.responses;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import io.swagger.v3.oas.annotations.media.Schema;

import no.nav.k9.inntektsmelding.api.typer.StatusDto;
import no.nav.k9.inntektsmelding.api.typer.YtelseTypeDto;

public record ForespørselDto(@NotNull Long loepenr,
                             @NotNull UUID forespoerselId,
                             @NotNull @Pattern(regexp = "^\\d{9}$") String orgnr,
                             @NotNull @Pattern(regexp = "^\\d{11}$") String soekerFnr,
                             @Schema(description = "Startdato for ytelsen. Datoen bestemmer også hvilke måneder Nav henter og beregner gjennomsnittlig månedsinntekt fra.")
                             @NotNull LocalDate startdato,
                             @NotNull StatusDto status,
                             @NotNull YtelseTypeDto ytelseType,
                             @Schema(description = "Fraværsperiodene arbeidstakeren har søkt omsorgspenger for. Fylles bare ut for OMSORGSPENGER når arbeidstakeren har søkt selv, ellers tom liste. Forespørsler som Nav oppretter ved mottak av refusjonskrav, har tom liste. Fraværsdagene ligger da i omsorgspengerInfo på inntektsmeldingen.")
                             List<@Valid Periode> etterspurtePerioder,
                             @NotNull LocalDateTime opprettetTid) {

    public record Periode(@NotNull LocalDate fom,
                          @NotNull LocalDate tom) {
    }

}
