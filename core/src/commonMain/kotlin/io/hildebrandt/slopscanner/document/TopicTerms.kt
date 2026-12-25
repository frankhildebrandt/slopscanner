package io.hildebrandt.slopscanner.document

/**
 * What documents are about in German, English and Spanish. Left out is whatever stands at the bottom of other letters as
 * well, like the bank, the tax office and the court of a company.
 */
internal val TOPIC_TERMS: Map<DocumentTag, TagTerms> = mapOf(
    DocumentTag.FUEL to TagTerms(
        titles = "tankstelle|tankrechnung|tankbeleg|tankquittung| aral | shell | esso | totalenergies | agip | repsol | cepsa |" +
            "petrol station|gas station|filling station|gasolinera|estación de servicio",
        hints = " diesel | super | e10 |zapfsäule| säule |kraftstoff| liter | eur l |unleaded|gallons|gasolina|gasóleo|" +
            "surtidor| litros ",
    ),
    DocumentTag.GROCERIES to TagTerms(
        titles = "supermarkt| rewe | edeka | aldi | lidl | kaufland | penny markt |netto marken discount|biomarkt|alnatura| denns |" +
            "supermarket|supermercado| tesco | sainsbury| walmart | mercadona | carrefour ",
        hints = " pfand |leergut|bananen|milch |joghurt|gemüse |toilettenpapier|bananas| milk |yoghurt| leche |plátano| yogur",
    ),
    DocumentTag.RESTAURANT to TagTerms(
        titles = "restaurant|gasthaus|gasthof|gaststätte|pizzeria|trattoria|ristorante|bistro| café |bewirtungsbeleg|bewirtungsaufwendung|" +
            "steakhouse| taberna |tapas bar",
        hints = "trinkgeld| tisch |bedienung| kellner|gratuity| waiter | table | server | mesa |camarero|propina",
    ),
    DocumentTag.TRAVEL to TagTerms(
        titles = " hotel |jugendherberge|ferienwohnung|übernachtung|reisebestätigung|reiseplan|flugticket|bordkarte|boarding pass|" +
            "deutsche bahn|itinerary|tarjeta de embarque| hostal |alojamiento",
        hints = "anreise|abreise|kurtaxe| flug |abflug| gate |check in|check out| flight |departure|arrival| vuelo | noches ",
    ),
    DocumentTag.EVENT to TagTerms(
        titles = "konzert|festival|ausstellung |flohmarkt|sommerfest|weihnachtsmarkt|theater |veranstaltungsprogramm| concert |" +
            "exhibition| concierto |exposición",
        hints = " einlass|vorverkauf|abendkasse| bühne |doors open|box office|taquilla|apertura de puertas",
    ),
    DocumentTag.HIKING to TagTerms(
        titles = "wanderung|wanderweg|wanderkarte|wanderroute|wandertour|hiking trail|hiking route|senderismo",
        hints = "höhenmeter|gehzeit|wanderzeit|aufstieg|abstieg|rundweg|elevation gain|trailhead| hike |desnivel| sendero ",
    ),
    DocumentTag.CAR to TagTerms(
        titles = " kfz |autohaus|autowerkstatt|hauptuntersuchung|zulassungsbescheinigung|fahrzeugschein|fahrzeugbrief|parkschein|" +
            "parkhaus|kraftfahrzeugsteuer|car repair|vehicle registration|mot test|parking ticket|taller mecánico|" +
            "permiso de circulación|inspección técnica de vehículos",
        hints = "kennzeichen|fahrgestellnummer|kilometerstand|fahrzeug|ölwechsel|reifen|inspektion|number plate|mileage|oil change|" +
            "matrícula|vehículo|neumáticos",
    ),
    DocumentTag.HOME to TagTerms(
        titles = "mietvertrag|mieterhöhung|nebenkostenabrechnung|betriebskostenabrechnung|heizkostenabrechnung|hausgeldabrechnung|" +
            "hausverwaltung|wohnungsgeberbestätigung|wohnungsübergabe|eigentümerversammlung|tenancy agreement|" +
            "contrato de alquiler|contrato de arrendamiento|comunidad de propietarios",
        hints = " vermieter| mieter|kaltmiete|warmmiete|mietkaution|wohnfläche|landlord| tenant|arrendador|arrendatario",
    ),
    DocumentTag.ENERGY to TagTerms(
        titles = "stadtwerke|stromrechnung|gasrechnung|wasserrechnung|stromvertrag|energieversorg|zählerstand|energieausweis|" +
            "electricity bill|gas bill|water bill|factura de la luz|factura de electricidad|factura del agua",
        hints = " kwh |zählernummer|abschlag|arbeitspreis|grundpreis|stromverbrauch|gasverbrauch|wasserverbrauch|meter reading|" +
            "standing charge|potencia contratada|lectura del contador",
    ),
    DocumentTag.TELECOM to TagTerms(
        titles = "telefonrechnung|mobilfunkrechnung|mobilfunkvertrag|internetanschluss|telekom deutschland| vodafone | 1 1 telecom |" +
            "phone bill|broadband| movistar |factura de teléfono",
        hints = "datenvolumen|rufnummer| flatrate|roaming|glasfaser| dsl |mobile data|data allowance|línea móvil|fibra óptica",
    ),
    DocumentTag.REPAIRS to TagTerms(
        titles = "handwerker|malerbetrieb|elektroinstallation|sanitär|dachdecker|schreinerei|tischlerei|schornsteinfeger|schlüsseldienst|" +
            "plumber|plumbing|electrician|fontanería|fontanero|electricista",
        hints = "arbeitslohn|arbeitszeit|anfahrt|montage |monteur|materialkosten|meisterbetrieb|call out fee| labour |mano de obra|" +
            "desplazamiento",
    ),
    DocumentTag.BANK to TagTerms(
        titles = "kontoauszug|depotauszug|kreditkartenabrechnung|wertpapierabrechnung|rechnungsabschluss|darlehensvertrag|kreditvertrag|" +
            "freistellungsauftrag|kontoeröffnung|bank statement|account statement|credit card statement|extracto bancario|" +
            "extracto de cuenta",
        hints = "kontostand|buchungstag|wertstellung|sollzins|dispokredit|opening balance|closing balance|overdraft|saldo anterior|" +
            "saldo final",
    ),
    DocumentTag.INSURANCE to TagTerms(
        titles = "versicherungsschein|versicherungspolice|versicherungsbeitrag|haftpflichtversicherung|hausratversicherung|" +
            "gebäudeversicherung|kfz versicherung|lebensversicherung|rechtsschutzversicherung|reiseversicherung|zahnzusatzversicherung|" +
            "versicherungs ag |versicherung ag | versicherungen |huk coburg|insurance policy|insurance certificate|" +
            "car insurance|home insurance|travel insurance|health insurance|insurance company|póliza de seguro|seguro de coche|" +
            "seguro de hogar|seguro de vida|seguro de salud|compañía de seguros",
        hints = "versicherungsnehmer|versicherungsschutz|versicherungssumme|versicherungsvertrag|schadennummer|selbstbeteiligung|" +
            "policyholder|policy number|insured|asegurado|tomador del seguro|siniestro",
    ),
    DocumentTag.TAX to TagTerms(
        titles = "steuerbescheid|steuererklärung|einkommensteuer|umsatzsteuervoranmeldung|umsatzsteuer voranmeldung|grundsteuer|" +
            "gewerbesteuer|kraftfahrzeugsteuer|hundesteuer|lohnsteuerbescheinigung|steuerberat|tax return|tax assessment|income tax|" +
            "council tax|agencia tributaria|declaración de la renta| irpf ",
        hints = "finanzamt|festsetzung|abgabenordnung| elster |veranlagung|taxable income|tax year|base imponible del ahorro|" +
            "ejercicio fiscal",
    ),
    DocumentTag.DONATION to TagTerms(
        titles = "zuwendungsbestätigung|spendenbescheinigung|spendenbestätigung|spendenquittung|geldzuwendung|donation receipt|" +
            "recibo de donación|certificado de donación",
        hints = " spende |steuerbegünstigt|gemeinnützig|freistellungsbescheid| donation |charity| donación |sin ánimo de lucro",
    ),
    DocumentTag.SALARY to TagTerms(
        titles = "gehaltsabrechnung|lohnabrechnung|entgeltabrechnung|verdienstabrechnung|bezügemitteilung|gehaltserhöhung|payslip|pay slip|" +
            "wage slip| nómina |recibo de salario",
        hints = "gesamtbrutto|bruttolohn|nettolohn|bruttogehalt|steuerklasse|auszahlungsbetrag|gross pay|net pay|salario base|" +
            "líquido a percibir",
    ),
    DocumentTag.WORK to TagTerms(
        titles = "arbeitsvertrag|arbeitszeugnis|arbeitsbescheinigung|dienstplan|schichtplan|urlaubsantrag|stundenzettel|" +
            "stellenbeschreibung|employment contract|timesheet|contrato de trabajo",
        hints = "arbeitgeber|arbeitnehmer|probezeit|personalnummer|wochenarbeitszeit|employer|employee|probation period|" +
            " trabajador|empleador",
    ),
    DocumentTag.PENSION to TagTerms(
        titles = "renteninformation|rentenbescheid|rentenanpassung|rentenauskunft|deutsche rentenversicherung|altersvorsorge|" +
            "pension statement|state pension|pensión de jubilación",
        hints = "altersrente|entgeltpunkte|rentenpunkte|regelaltersgrenze|rentenbeginn|retirement age|edad de jubilación",
    ),
    DocumentTag.HEALTH to TagTerms(
        titles = "arztbrief|arztpraxis|zahnarzt|gemeinschaftspraxis|krankenhaus|klinikum| klinik |apotheke|überweisungsschein|" +
            "arbeitsunfähigkeitsbescheinigung|laborbefund|impfpass|impfausweis|medikationsplan|heil und kostenplan|packungsbeilage|" +
            "pharmacy| hospital |medical report|farmacia|centro de salud|informe médico|receta médica",
        hints = " patient|diagnose| befund|krankenkasse|dosierung|medikament|anamnese|diagnosis|prescription|symptoms| paciente |" +
            "diagnóstico|tratamiento",
    ),
    DocumentTag.PET to TagTerms(
        titles = "tierarzt|tierärzt|tierklinik|tierheim|heimtierausweis|hundesteuer|hundeschule|fressnapf|veterinar|veterinary|" +
            "pet passport",
        hints = "entwurmung|tollwut|hundefutter|katzenfutter|dog food|cat food|microchip|rabies|mascota|vacuna antirrábica",
    ),
    DocumentTag.CHILDREN to TagTerms(
        titles = "kindergarten|kindertagesstätte| kita |kindergeld|elterngeld|kinderbetreuung|geburtsurkunde|mutterpass| nursery |" +
            "child benefit|birth certificate|guardería|partida de nacimiento",
    ),
    DocumentTag.SCHOOL to TagTerms(
        titles = " zeugnis |halbjahreszeugnis|schulzeugnis|grundschule|realschule|gesamtschule|gymnasium|elternbrief|elternabend|" +
            "stundenplan|klassenarbeit|klassenfahrt|school report|report card|primary school|high school|boletín de notas|" +
            "boletín de calificaciones| colegio ",
        hints = "klassenlehrer|schuljahr|schüler|unterricht|hausaufgaben|pupils|homework|curso escolar| alumno",
    ),
    DocumentTag.UNIVERSITY to TagTerms(
        titles = "universität |hochschule |immatrikulation|studienbescheinigung|semesterbeitrag|vorlesung|bachelorarbeit|masterarbeit|" +
            "seminararbeit| university |universidad ",
        hints = "matrikelnummer| semester |wintersemester|sommersemester|studiengang| ects |undergraduate|lecture|asignatura",
    ),
    DocumentTag.CLUB to TagTerms(
        titles = "verein |vereins| e v |mitgliedsbeitrag|mitgliederversammlung|membership fee|asociación |club deportivo",
        hints = " vorstand | mitglieder |satzung|kassenwart|trainingszeiten|club members|cuota de socio| socios ",
    ),
    DocumentTag.AUTHORITY to TagTerms(
        titles = "stadtverwaltung|gemeindeverwaltung|kreisverwaltung|landratsamt|bezirksamt|bürgeramt|bürgerbüro|ordnungsamt|standesamt|" +
            "einwohnermeldeamt|ausländerbehörde|jobcenter|agentur für arbeit|familienkasse|bundesamt|oberbürgermeister|ministerium|" +
            "city council|county council|ministry of|home office|ayuntamiento|ministerio de|jefatura",
        hints = "rechtsbehelfsbelehrung| bescheid |widerspruch|verwaltungsgebühr|verwaltungsakt|right of appeal|recurso de alzada|" +
            "notificación|resolución",
    ),
    DocumentTag.FINE to TagTerms(
        titles = "bußgeld|verwarnungsgeld|anhörungsbogen|verkehrsordnungswidrigkeit|penalty charge notice|parking fine|speeding ticket|" +
            " multa |denuncia de tráfico",
        hints = "ordnungswidrigkeit|höchstgeschwindigkeit|tatzeit|tatort|speed limit|offence|infracción|exceso de velocidad",
    ),
    DocumentTag.LEGAL to TagTerms(
        titles = "rechtsanwalt|rechtsanwält|anwaltskanzlei| notar |notariat|vollmacht|testament |mahnbescheid|klageschrift|" +
            "patientenverfügung|solicitor|attorney at law|power of attorney|last will| abogado|notaría|poder notarial|juzgado",
        hints = " kläger|beklagte|streitwert|rechtsstreit| mandant|plaintiff|defendant|demandante|demandado",
    ),
)
