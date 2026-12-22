package no.nav.k9.inntektsmelding.api.tjenester.eksterne;

import jakarta.ws.rs.core.Response;

import no.nav.k9.inntektsmelding.api.forespørsel.Forespørsel;
import no.nav.k9.inntektsmelding.api.inntektsmelding.Inntektsmelding;
import no.nav.k9.inntektsmelding.api.integrasjoner.K9inntektsmeldingTjeneste;
import no.nav.k9.inntektsmelding.api.server.auth.Tilgang;
import no.nav.k9.inntektsmelding.api.server.exceptions.EksponertFeilmelding;
import no.nav.k9.inntektsmelding.api.server.exceptions.ErrorResponse;
import no.nav.k9.inntektsmelding.api.server.exceptions.InntektsmeldingAPIException;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.responses.InntektsmeldingDto;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.responses.SendInntektsmeldingResponsDto;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.requests.Avsender;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.requests.InntektInfo;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.requests.InntektsmeldingFilter;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.requests.InntektsmeldingRequest;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.requests.Kontaktinformasjon;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.requests.OmsorgspengerInfo;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.requests.Refusjon;
import no.nav.k9.inntektsmelding.api.tjenester.eksterne.requests.RefusjonskravOmsorgspengerRequest;
import no.nav.k9.inntektsmelding.api.typer.ForespørselStatus;
import no.nav.k9.inntektsmelding.api.typer.InnsendingstypeDto;
import no.nav.k9.inntektsmelding.api.typer.InntektsmeldingStatus;
import no.nav.k9.inntektsmelding.api.typer.Organisasjonsnummer;
import no.nav.k9.inntektsmelding.api.typer.YtelseType;
import no.nav.k9.inntektsmelding.api.typer.YtelseTypeDto;
import no.nav.k9.inntektsmelding.felles.FeilInfo;
import no.nav.k9.inntektsmelding.felles.FeilkodeDto;
import no.nav.k9.inntektsmelding.felles.InntektsmeldingStatusDto;
import no.nav.k9.inntektsmelding.imapi.inntektsmelding.SendInntektsmeldingResponse;
import no.nav.k9.inntektsmelding.imapi.inntektsmelding.SendRefusjonOmsorgspengerResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InntektsmeldingRestTest {
    @Mock
    private K9inntektsmeldingTjeneste k9inntektsmeldingTjeneste;
    @Mock
    private Tilgang tilgang;

    private InntektsmeldingRest inntektsmeldingRest;

    @BeforeEach
    void setUp() {
        inntektsmeldingRest = restPåDato(InntektsmeldingRest.NYTT_SVARFORMAT_FOM);
    }

    private InntektsmeldingRest restPåDato(LocalDate dato) {
        var oslo = ZoneId.of("Europe/Oslo");
        return new InntektsmeldingRest(k9inntektsmeldingTjeneste, tilgang, Clock.fixed(dato.atStartOfDay(oslo).toInstant(), oslo));
    }

    @Test
    void skal_returnere_bare_uuid_for_refusjonskrav_før_nytt_svarformat() {
        var orgnummer = "999999999";
        var responseUuid = UUID.randomUUID();
        when(k9inntektsmeldingTjeneste.sendRefusjonOmsorgspenger(any()))
            .thenReturn(new SendRefusjonOmsorgspengerResponse(true, responseUuid, InntektsmeldingStatusDto.GODKJENT, null));

        var response = restPåDato(InntektsmeldingRest.NYTT_SVARFORMAT_FOM.minusDays(1))
            .sendRefusjonskravOmsorgspenger(lagRefusjonskravOmsorgspengerRequest(orgnummer, gyldigOmsorgspengerInfo()));

        assertThat(response.getStatus()).isEqualTo(Response.Status.OK.getStatusCode());
        assertThat(response.getEntity()).isEqualTo(responseUuid);
    }

    @Test
    void skal_returnere_bare_uuid_for_send_inn_før_nytt_svarformat() {
        var forespørselUuid = UUID.randomUUID();
        var responseUuid = UUID.randomUUID();
        var forespørsel = new Forespørsel(1L, forespørselUuid, new Organisasjonsnummer("999999999"), "12345678901",
            LocalDate.now(), ForespørselStatus.UNDER_BEHANDLING, YtelseType.PLEIEPENGER_SYKT_BARN,
            List.of(), LocalDateTime.now());
        var request = new InntektsmeldingRequest(
            forespørselUuid,
            "12345678901",
            LocalDate.now(),
            YtelseType.PLEIEPENGER_SYKT_BARN,
            new InntektInfo(BigDecimal.valueOf(25000.00), List.of()),
            new Refusjon(BigDecimal.valueOf(25000.00), List.of()),
            List.of(),
            new Kontaktinformasjon("Kontaktperson", "12345678"),
            new Avsender("TestSystem", "1.0.0")
        );
        when(k9inntektsmeldingTjeneste.hentForespørsel(forespørselUuid)).thenReturn(forespørsel);
        when(k9inntektsmeldingTjeneste.sendInntektsmelding(any(), any()))
            .thenReturn(new SendInntektsmeldingResponse(true, responseUuid, InntektsmeldingStatusDto.GODKJENT, null));

        var response = restPåDato(InntektsmeldingRest.NYTT_SVARFORMAT_FOM.minusDays(1)).sendInntektsmelding(request);

        assertThat(response.getStatus()).isEqualTo(Response.Status.OK.getStatusCode());
        assertThat(response.getEntity()).isEqualTo(responseUuid);
    }

    @Test
    void skal_sende_inntektsmelding_med_success() {
        // Arrange
        var orgnummer = "999999999";
        var fødselsnummer = "12345678901";
        var forespørselUuid = UUID.randomUUID();
        var responseUuid = UUID.randomUUID();

        var forespørsel = new Forespørsel(1L, forespørselUuid, new Organisasjonsnummer(orgnummer), fødselsnummer,
            LocalDate.now(), ForespørselStatus.UNDER_BEHANDLING, YtelseType.PLEIEPENGER_SYKT_BARN,
            List.of(), LocalDateTime.now());

        var inntektsmeldingRequest = new InntektsmeldingRequest(
            forespørselUuid,
            fødselsnummer,
            LocalDate.now(),
            YtelseType.PLEIEPENGER_SYKT_BARN,
            new InntektInfo(BigDecimal.valueOf(25000.00), List.of()),
            new Refusjon(BigDecimal.valueOf(25000.00), List.of()),
            List.of(),
            new Kontaktinformasjon("Kontaktperson","12345678"),
            new Avsender("TestSystem", "1.0.0")
        );
        when(k9inntektsmeldingTjeneste.hentForespørsel(forespørselUuid)).thenReturn(forespørsel);
        when(k9inntektsmeldingTjeneste.sendInntektsmelding(any(), any()))
            .thenReturn(new SendInntektsmeldingResponse(true, responseUuid, InntektsmeldingStatusDto.GODKJENT, null));

        // Act
        var response = inntektsmeldingRest.sendInntektsmelding(inntektsmeldingRequest);

        // Assert
        assertThat(response.getStatus()).isEqualTo(Response.Status.OK.getStatusCode());
        assertThat(response.getEntity()).isEqualTo(new SendInntektsmeldingResponsDto(responseUuid, InntektsmeldingStatus.GODKJENT));
    }

    @Test
    void skal_returnere_feil_når_forespørsel_ikke_finnes() {
        // Arrange
        var forespørselUuid = UUID.randomUUID();

        var inntektsmeldingRequest = new InntektsmeldingRequest(
            forespørselUuid,
            "12345678901",
            LocalDate.now(),
            YtelseType.PLEIEPENGER_SYKT_BARN,
            new InntektInfo(BigDecimal.valueOf(25000.00), List.of()),
            new Refusjon(BigDecimal.valueOf(25000.00), List.of()),
            List.of(),
            new Kontaktinformasjon("Kontaktperson", "12345678"),
            new Avsender("TestSystem", "1.0.0")
        );

        when(k9inntektsmeldingTjeneste.hentForespørsel(forespørselUuid)).thenReturn(null);

        // Act
        var response = inntektsmeldingRest.sendInntektsmelding(inntektsmeldingRequest);

        // Assert
        assertThat(response.getStatus()).isEqualTo(Response.Status.NOT_FOUND.getStatusCode());
        var errorResponse = (ErrorResponse) response.getEntity();
        assertThat(errorResponse.feilmelding()).isEqualTo(EksponertFeilmelding.TOM_FORESPOERSEL.getTekst() + ": " + forespørselUuid);
    }

    @Test
    void skal_sende_refusjonskrav_omsorgspenger_med_success() {
        // Arrange
        var orgnummer = "999999999";
        var responseUuid = UUID.randomUUID();
        var refusjonskravRequest = lagRefusjonskravOmsorgspengerRequest(orgnummer, gyldigOmsorgspengerInfo());

        when(k9inntektsmeldingTjeneste.sendRefusjonOmsorgspenger(any()))
            .thenReturn(new SendRefusjonOmsorgspengerResponse(true, responseUuid, InntektsmeldingStatusDto.MOTTATT, null));

        // Act
        var response = inntektsmeldingRest.sendRefusjonskravOmsorgspenger(refusjonskravRequest);

        // Assert
        assertThat(response.getStatus()).isEqualTo(Response.Status.OK.getStatusCode());
        assertThat(response.getEntity()).isEqualTo(new SendInntektsmeldingResponsDto(responseUuid, InntektsmeldingStatus.MOTTATT));
        verify(tilgang).sjekkAtSystemHarTilgangTilOrganisasjon(new Organisasjonsnummer(orgnummer));
    }

    @Test
    void skal_returnere_bad_request_når_omsorgspenger_info_mangler_fraværsperioder() {
        // Arrange
        var orgnummer = "999999999";
        var omsorgspengerInfoUtenFravær = new OmsorgspengerInfo(false, List.of(), List.of(), List.of());
        var refusjonskravRequest = lagRefusjonskravOmsorgspengerRequest(orgnummer, omsorgspengerInfoUtenFravær);

        // Act
        var response = inntektsmeldingRest.sendRefusjonskravOmsorgspenger(refusjonskravRequest);

        // Assert
        assertThat(response.getStatus()).isEqualTo(Response.Status.BAD_REQUEST.getStatusCode());
        var errorResponse = (ErrorResponse) response.getEntity();
        assertThat(errorResponse.feilmelding()).isEqualTo(EksponertFeilmelding.OMSORGSPENGER_MANGLER_FRAVÆRSPERIODER.getTekst());
    }

    @Test
    void skal_returnere_conflict_når_refusjonskrav_omsorgspenger_er_duplikat() {
        // Arrange
        var orgnummer = "999999999";
        var refusjonskravRequest = lagRefusjonskravOmsorgspengerRequest(orgnummer, gyldigOmsorgspengerInfo());

        when(k9inntektsmeldingTjeneste.sendRefusjonOmsorgspenger(any()))
            .thenReturn(new SendRefusjonOmsorgspengerResponse(false, null, null,
                new FeilInfo(FeilkodeDto.DUPLIKAT, "Duplikat innsending", "ref-1")));

        // Act
        var response = inntektsmeldingRest.sendRefusjonskravOmsorgspenger(refusjonskravRequest);

        // Assert
        assertThat(response.getStatus()).isEqualTo(Response.Status.CONFLICT.getStatusCode());
    }

    @Test
    void skal_returnere_service_unavailable_når_nedetid_ainntekt_for_refusjonskrav_omsorgspenger() {
        // Arrange
        var orgnummer = "999999999";
        var refusjonskravRequest = lagRefusjonskravOmsorgspengerRequest(orgnummer, gyldigOmsorgspengerInfo());

        when(k9inntektsmeldingTjeneste.sendRefusjonOmsorgspenger(any()))
            .thenReturn(new SendRefusjonOmsorgspengerResponse(false, null, null,
                new FeilInfo(FeilkodeDto.NEDETID_AINNTEKT, "A-inntekt nede", "ref-2")));

        // Act
        var response = inntektsmeldingRest.sendRefusjonskravOmsorgspenger(refusjonskravRequest);

        // Assert
        assertThat(response.getStatus()).isEqualTo(Response.Status.SERVICE_UNAVAILABLE.getStatusCode());
    }

    @Test
    void skal_returnere_forbidden_når_arbeidstaker_mangler_arbeidsforhold_for_inntektsmelding() {
        // Arrange
        var orgnummer = "999999999";
        var fødselsnummer = "12345678901";
        var forespørselUuid = UUID.randomUUID();
        var forespørsel = new Forespørsel(1L, forespørselUuid, new Organisasjonsnummer(orgnummer), fødselsnummer,
            LocalDate.now(), ForespørselStatus.UNDER_BEHANDLING, YtelseType.PLEIEPENGER_SYKT_BARN,
            List.of(), LocalDateTime.now());
        var inntektsmeldingRequest = new InntektsmeldingRequest(
            forespørselUuid,
            fødselsnummer,
            LocalDate.now(),
            YtelseType.PLEIEPENGER_SYKT_BARN,
            new InntektInfo(BigDecimal.valueOf(25000.00), List.of()),
            new Refusjon(BigDecimal.valueOf(25000.00), List.of()),
            List.of(),
            new Kontaktinformasjon("Kontaktperson", "12345678"),
            new Avsender("TestSystem", "1.0.0")
        );
        when(k9inntektsmeldingTjeneste.hentForespørsel(forespørselUuid)).thenReturn(forespørsel);
        when(k9inntektsmeldingTjeneste.sendInntektsmelding(any(), any()))
            .thenReturn(new SendInntektsmeldingResponse(false, null, null,
                new FeilInfo(FeilkodeDto.MANGLER_ARBEIDSFORHOLD, "Mangler arbeidsforhold", forespørselUuid.toString())));

        // Act
        var response = inntektsmeldingRest.sendInntektsmelding(inntektsmeldingRequest);

        // Assert
        assertThat(response.getStatus()).isEqualTo(Response.Status.FORBIDDEN.getStatusCode());
        var errorResponse = (ErrorResponse) response.getEntity();
        assertThat(errorResponse.feilkode()).isEqualTo(FeilkodeDto.MANGLER_ARBEIDSFORHOLD.name());
    }

    @Test
    void skal_returnere_forbidden_når_arbeidstaker_mangler_arbeidsforhold_for_refusjonskrav_omsorgspenger() {
        // Arrange
        var refusjonskravRequest = lagRefusjonskravOmsorgspengerRequest("999999999", gyldigOmsorgspengerInfo());

        when(k9inntektsmeldingTjeneste.sendRefusjonOmsorgspenger(any()))
            .thenReturn(new SendRefusjonOmsorgspengerResponse(false, null, null,
                new FeilInfo(FeilkodeDto.MANGLER_ARBEIDSFORHOLD, "Mangler arbeidsforhold", null)));

        // Act
        var response = inntektsmeldingRest.sendRefusjonskravOmsorgspenger(refusjonskravRequest);

        // Assert
        assertThat(response.getStatus()).isEqualTo(Response.Status.FORBIDDEN.getStatusCode());
        var errorResponse = (ErrorResponse) response.getEntity();
        assertThat(errorResponse.feilkode()).isEqualTo(FeilkodeDto.MANGLER_ARBEIDSFORHOLD.name());
    }

    private RefusjonskravOmsorgspengerRequest lagRefusjonskravOmsorgspengerRequest(String orgnummer, OmsorgspengerInfo omsorgspengerInfo) {
        return new RefusjonskravOmsorgspengerRequest(
            "12345678901",
            orgnummer,
            LocalDate.now(),
            new InntektInfo(BigDecimal.valueOf(25000.00), List.of()),
            new Kontaktinformasjon("Kontaktperson", "12345678"),
            new Avsender("TestSystem", "1.0.0"),
            omsorgspengerInfo
        );
    }

    private OmsorgspengerInfo gyldigOmsorgspengerInfo() {
        return new OmsorgspengerInfo(false,
            List.of(new OmsorgspengerInfo.Periode(LocalDate.now(), LocalDate.now().plusDays(2))),
            List.of(),
            List.of());
    }

    @Test
    void skal_hente_inntektsmeldinger_med_filter_uten_innsendingId() {
        var orgnr = "999999999";
        var fnr = "12345678901";
        var forespørselId = UUID.randomUUID();
        var filter = new InntektsmeldingFilter(orgnr, fnr, forespørselId, null, YtelseType.PLEIEPENGER_SYKT_BARN, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), null, null);

        var inntektsmelding = lagInntektsmelding(orgnr);
        when(k9inntektsmeldingTjeneste.hentInntektsmeldinger(orgnr, fnr, forespørselId, YtelseType.PLEIEPENGER_SYKT_BARN, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), null, null))
            .thenReturn(List.of(inntektsmelding));

        var response = inntektsmeldingRest.hentInntektsmeldinger(filter);

        assertThat(response.getStatus()).isEqualTo(Response.Status.OK.getStatusCode());
        @SuppressWarnings("unchecked")
        var dtoList = (List<InntektsmeldingDto>) response.getEntity();
        assertThat(dtoList).hasSize(1);
        verify(tilgang).sjekkAtSystemHarTilgangTilOrganisasjon(new Organisasjonsnummer(orgnr));
    }

    @Test
    void skal_avvise_innsendingId_for_annen_organisasjon_enn_filteret() {
        var orgnr = "999999999";
        var inntektsmelding = lagInntektsmelding("888888888");
        var filter = new InntektsmeldingFilter(orgnr, null, null, inntektsmelding.inntektsmeldingUuid(),
            null, null, null, null, null);
        when(k9inntektsmeldingTjeneste.hentInntektsmelding(inntektsmelding.inntektsmeldingUuid())).thenReturn(inntektsmelding);

        var ex = assertThrows(InntektsmeldingAPIException.class, () -> inntektsmeldingRest.hentInntektsmeldinger(filter));

        assertThat(ex.getFeilmelding()).isEqualTo(EksponertFeilmelding.IKKE_TILGANG_ALTINN);
        assertThat(ex.getStatus()).isEqualTo(Response.Status.UNAUTHORIZED);
        verify(tilgang).sjekkAtSystemHarTilgangTilOrganisasjon(new Organisasjonsnummer(orgnr));
        verifyNoMoreInteractions(tilgang);
    }

    @Test
    void skal_hente_innsendingId_for_samme_organisasjon_som_filteret() {
        var orgnr = "999999999";
        var inntektsmelding = lagInntektsmelding(orgnr);
        var filter = new InntektsmeldingFilter(orgnr, null, null, inntektsmelding.inntektsmeldingUuid(),
            null, null, null, null, null);
        when(k9inntektsmeldingTjeneste.hentInntektsmelding(inntektsmelding.inntektsmeldingUuid())).thenReturn(inntektsmelding);

        var response = inntektsmeldingRest.hentInntektsmeldinger(filter);

        assertThat(response.getStatus()).isEqualTo(Response.Status.OK.getStatusCode());
        var dto = (InntektsmeldingDto) response.getEntity();
        assertThat(dto.inntektsmeldingId()).isEqualTo(inntektsmelding.inntektsmeldingUuid());
        assertThat(dto.arbeidsgiver().orgnr()).isEqualTo(orgnr);
        verify(tilgang).sjekkAtSystemHarTilgangTilOrganisasjon(new Organisasjonsnummer(orgnr));
        verifyNoMoreInteractions(tilgang);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void skal_avvise_hele_forespørseloppslaget_når_en_inntektsmelding_tilhører_annen_organisasjon(boolean inkluderEgenOrganisasjon) {
        var orgnr = "999999999";
        var forespørselId = UUID.randomUUID();
        var filter = new InntektsmeldingFilter(orgnr, null, forespørselId, null, null, null, null, null, null);
        var fremmedInntektsmelding = lagInntektsmelding("888888888");
        var inntektsmeldinger = inkluderEgenOrganisasjon
            ? List.of(lagInntektsmelding(orgnr), fremmedInntektsmelding)
            : List.of(fremmedInntektsmelding);
        when(k9inntektsmeldingTjeneste.hentInntektsmeldinger(orgnr, null, forespørselId, null, null, null, null, null))
            .thenReturn(inntektsmeldinger);

        var ex = assertThrows(InntektsmeldingAPIException.class, () -> inntektsmeldingRest.hentInntektsmeldinger(filter));

        assertThat(ex.getFeilmelding()).isEqualTo(EksponertFeilmelding.IKKE_TILGANG_ALTINN);
        assertThat(ex.getStatus()).isEqualTo(Response.Status.UNAUTHORIZED);
        verify(tilgang).sjekkAtSystemHarTilgangTilOrganisasjon(new Organisasjonsnummer(orgnr));
        verifyNoMoreInteractions(tilgang);
    }

    @Test
    void skal_returnere_tom_liste_når_forespørseloppslaget_ikke_har_inntektsmeldinger() {
        var orgnr = "999999999";
        var forespørselId = UUID.randomUUID();
        var filter = new InntektsmeldingFilter(orgnr, null, forespørselId, null, null, null, null, null, null);
        when(k9inntektsmeldingTjeneste.hentInntektsmeldinger(orgnr, null, forespørselId, null, null, null, null, null))
            .thenReturn(List.of());

        var response = inntektsmeldingRest.hentInntektsmeldinger(filter);

        assertThat(response.getStatus()).isEqualTo(Response.Status.OK.getStatusCode());
        assertThat(response.getEntity()).isEqualTo(List.of());
        verify(tilgang).sjekkAtSystemHarTilgangTilOrganisasjon(new Organisasjonsnummer(orgnr));
    }

    @Test
    void skal_beholde_feilrespons_når_innsendingId_ikke_finnes() {
        var orgnr = "999999999";
        var innsendingId = UUID.randomUUID();
        var filter = new InntektsmeldingFilter(orgnr, null, null, innsendingId, null, null, null, null, null);
        when(k9inntektsmeldingTjeneste.hentInntektsmelding(innsendingId)).thenReturn(null);

        var response = inntektsmeldingRest.hentInntektsmeldinger(filter);

        assertThat(response.getStatus()).isEqualTo(Response.Status.OK.getStatusCode());
        assertThat(response.getEntity()).isEqualTo(new ErrorResponse(EksponertFeilmelding.TOM_INNTEKTSMELDING.name(),
            EksponertFeilmelding.TOM_INNTEKTSMELDING.getTekst(), innsendingId.toString()));
        verify(tilgang).sjekkAtSystemHarTilgangTilOrganisasjon(new Organisasjonsnummer(orgnr));
    }

    @Test
    void skal_returnere_bad_request_når_fom_er_etter_tom_med_innsendingId() {
        var orgnr = "999999999";
        var innsendingId = UUID.randomUUID();
        var filter = new InntektsmeldingFilter(orgnr, null, null, innsendingId, null, LocalDate.of(2025, 12, 31), LocalDate.of(2025, 1, 1), null, null);

        var inntektsmelding = lagInntektsmelding(orgnr);
        when(k9inntektsmeldingTjeneste.hentInntektsmelding(innsendingId)).thenReturn(inntektsmelding);

        var response = inntektsmeldingRest.hentInntektsmeldinger(filter);

        assertThat(response.getStatus()).isEqualTo(Response.Status.BAD_REQUEST.getStatusCode());
        var errorResponse = (ErrorResponse) response.getEntity();
        assertThat(errorResponse.feilmelding()).isEqualTo(EksponertFeilmelding.UGYLDIG_PERIODE.getTekst());
    }

    private Inntektsmelding lagInntektsmelding(String orgnr) {
        return new Inntektsmelding(
            1L,
            UUID.randomUUID(),
            UUID.randomUUID(),
            "12345678901",
            YtelseTypeDto.PLEIEPENGER_SYKT_BARN,
            new Organisasjonsnummer(orgnr),
            new Inntektsmelding.Kontaktperson("Test", "12345678"),
            LocalDate.now(),
            BigDecimal.valueOf(50000),
            LocalDate.now(),
            LocalDateTime.now(),
            new Inntektsmelding.AvsenderSystem("Test", "1.0"),
            null,
            null,
            List.of(),
            List.of(),
            List.of(),
            InntektsmeldingStatus.GODKJENT,
            null,
            InnsendingstypeDto.FORESPURT_EKSTERN
        );
    }
}
