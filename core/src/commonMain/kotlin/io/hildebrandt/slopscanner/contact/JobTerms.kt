package io.hildebrandt.slopscanner.contact

import io.hildebrandt.slopscanner.document.splitTerms

/** What people do in German, English and Spanish, written like the terms of tags. */
internal val JOB_TERMS: List<String> = splitTerms(
    "geschäftsführ|geschäftsleit|leiter |leiterin |leitung |inhaber|vorstand |vorständin |vorsitzende|prokurist|gesellschafter|" +
        "berater |beraterin |vertreter |vertreterin |referent|assisten| sekret|sachbearbeit|mitarbeiter|beauftragte|fachkraft |" +
        "meister |meisterin |techniker |technikerin |ingenieur|entwickler|architekt|designer|gestalter|fotograf|redakt|journalist|" +
        "anwalt |anwältin |notar |notarin |steuerberat|wirtschaftsprüf|makler |maklerin |facharzt|fachärztin|zahnarzt|zahnärztin|" +
        "tierarzt|tierärztin|heilpraktik|therapeut|trainer |trainerin |lehrer |lehrerin |dozent|kaufmann |kauffrau |verkäufer|" +
        "einkäufer|disponent|hausverwalter|" +
        " ceo | cto | cfo | coo | cio | cmo |chief |founder| owner |director |president |partner | head of |manager|engineer|" +
        "developer|consultant| advisor| analyst| officer|executive|representative|assistant|specialist|architect |photographer|" +
        " editor | lawyer | attorney | accountant| realtor | physician | therapist| coach | professor| researcher| scientist|" +
        " sales |software|" +
        " director| gerente| jefe | jefa | responsable| consultor| ingenier| desarrollador| arquitect| diseñador| fotógraf|" +
        " abogad| médic| asesor| comercial | técnic| fundador| socio | socia | propietari| administrador| representante|" +
        " profesor| periodista",
)
