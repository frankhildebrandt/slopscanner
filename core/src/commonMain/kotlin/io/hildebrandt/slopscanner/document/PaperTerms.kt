package io.hildebrandt.slopscanner.document

/** What documents call themselves in German, English and Spanish. */
internal val PAPER_TERMS: Map<DocumentTag, TagTerms> = mapOf(
    DocumentTag.RECEIPT to TagTerms(
        titles = " quittung| kassenbon|kassenbeleg|kassenzettel|kundenbeleg|bewirtungsbeleg| receipt | recibo ",
    ),
    DocumentTag.INVOICE to TagTerms(
        titles = " rechnung | rechnungsnummer| rechnungsnr| rechnungsdatum|stromrechnung|gasrechnung|wasserrechnung|" +
            "telefonrechnung|mobilfunkrechnung|jahresrechnung|jahresabrechnung|beitragsrechnung|schlussrechnung|tankrechnung|" +
            " invoice | factura ",
    ),
    DocumentTag.REMINDER to TagTerms(
        titles = " mahnung|zahlungserinnerung|payment reminder|overdue notice|final notice|recordatorio de pago|requerimiento de pago",
        hints = "mahngebühr|verzugszinsen|zahlungsverzug|überfällig|outstanding balance|overdue|late fee|intereses de demora|factura vencida",
    ),
    DocumentTag.OFFER to TagTerms(
        titles = " angebotsnummer| angebotsdatum| angebot nr|unser angebot|ihr angebot| angebot für| angebot über| angebot vom|" +
            "kostenvoranschlag| quotation |cost estimate| presupuesto ",
        hints = " angebot | freibleibend|bindefrist|gültig bis|valid until|válido hasta",
    ),
    DocumentTag.ORDER to TagTerms(
        titles = "auftragsbestätigung|bestellbestätigung|bestellübersicht|order confirmation|purchase order|confirmación de pedido",
    ),
    DocumentTag.DELIVERY to TagTerms(
        titles = "lieferschein|paketschein|einlieferungsbeleg|sendungsnummer|sendungsverfolgung|retourenschein|delivery note|packing slip|" +
            "tracking number|return label| albarán |número de seguimiento",
    ),
    DocumentTag.CONTRACT to TagTerms(
        titles = "kaufvertrag|mietvertrag|arbeitsvertrag|dienstvertrag|werkvertrag|leihvertrag|darlehensvertrag|rahmenvertrag|" +
            " vertrag über| vertrag zwischen|contract between|agreement between|purchase agreement|service agreement|" +
            "tenancy agreement|employment contract|contrato de ",
        hints = "vertragsparteien|vertragspartner|vertragsgegenstand|vertragslaufzeit|kündigungsfrist|the parties|hereinafter|" +
            "las partes|cláusula",
    ),
    DocumentTag.CANCELLATION to TagTerms(
        titles = "kündigungsbestätigung|kündigungsschreiben|ordentliche kündigung|kündigung des |kündigung der |kündigung meine|" +
            "kündigung ihre|kündigung zum |notice of termination|termination letter|cancellation of |carta de despido|baja del contrato",
        hints = "kündige |fristgerecht|nächstmöglich|terminate my|cancel my|doy de baja|dar de baja",
    ),
    DocumentTag.WARRANTY to TagTerms(
        titles = "garantiekarte|garantieschein|garantieurkunde|garantiebedingungen|warranty card|limited warranty|certificado de garantía",
    ),
    DocumentTag.FORM to TagTerms(
        titles = " antrag auf |antragsformular|anmeldeformular|application form|registration form|formulario de |solicitud de ",
        hints = "zutreffendes|bitte ankreuzen|druckbuchstaben|antragsteller|please tick|block capitals|marque con|firma del solicitante",
    ),
    DocumentTag.CERTIFICATE to TagTerms(
        titles = "urkunde |zertifikat |teilnahmebescheinigung|teilnahmebestätigung|meldebescheinigung|certificate of |" +
            "this is to certify| diploma |certificado de ",
    ),
    DocumentTag.IDENTITY to TagTerms(
        titles = "personalausweis|reisepass|führerschein|aufenthaltstitel| passport |driving licence|driver s license|driver license|" +
            "identity card| pasaporte |documento nacional de identidad|permiso de conducir",
    ),
    DocumentTag.INVITATION to TagTerms(
        titles = " einladung |save the date|wir laden euch|wir laden dich|wir laden sie|you are invited|you re invited| invitation |" +
            " invitación |te invitamos",
        hints = " u a w g |um antwort|wir feiern|lade ich|laden wir| rsvp |celebrate|celebramos|confirmar asistencia",
    ),
    DocumentTag.MINUTES to TagTerms(
        titles = " protokoll |sitzungsprotokoll|ergebnisprotokoll|besprechungsprotokoll|meeting minutes|minutes of |acta de la reunión|" +
            "acta de reunión",
        hints = "protokollführ|tagesordnung|anwesende|beschlossen|attendees| agenda |orden del día|asistentes",
    ),
    DocumentTag.APPLICATION to TagTerms(
        titles = "lebenslauf| bewerbung |bewerbung als|bewerbung um|curriculum vitae|cover letter|currículum",
        hints = "beruflicher werdegang|schulbildung|work experience|employment history|experiencia laboral|formación académica",
    ),
    DocumentTag.SHOPPING_LIST to TagTerms(
        titles = "einkaufszettel|einkaufsliste|shopping list|grocery list|lista de la compra|lista de compras",
    ),
    DocumentTag.TODO_LIST to TagTerms(
        titles = "to do liste|todo liste|aufgabenliste|to do list|todo list| to dos |lista de tareas|" +
            "zu erledigen",
    ),
    DocumentTag.MENU to TagTerms(
        titles = "speisekarte|getränkekarte|mittagskarte|tageskarte|wochenkarte|menú del día|la carta ",
        hints = "vorspeisen|hauptgericht|nachspeisen|desserts|alkoholfrei|starters|main courses|side dishes|entrantes|" +
            "platos principales|postres|bebidas",
    ),
    DocumentTag.MANUAL to TagTerms(
        titles = "bedienungsanleitung|gebrauchsanleitung|gebrauchsanweisung|betriebsanleitung|montageanleitung|aufbauanleitung|" +
            "user manual|user guide|owner s manual|instruction manual|quick start guide|manual de instrucciones|manual de usuario|" +
            "manual del usuario",
        hints = "sicherheitshinweise|inbetriebnahme|technische daten|safety instructions|troubleshooting|instrucciones de seguridad",
    ),
    DocumentTag.TICKET to TagTerms(
        titles = "fahrkarte|fahrschein|bordkarte|eintrittskarte|online ticket|handyticket|flugticket|boarding pass|e ticket |" +
            "admission ticket|tarjeta de embarque| billete ",
    ),
)
