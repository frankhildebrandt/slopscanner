package io.hildebrandt.slopscanner.export

/** File formats the app writes itself. The newly formatted PDF is created by the system print service. */
enum class ExportFormat(val extension: String, val mimeType: String) {
    MARKDOWN("md", "text/markdown"),
    WORD("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    ORIGINAL_PDF("pdf", "application/pdf"),
    REBUILT_PDF("pdf", "application/pdf"),
}

/** A finished document that only has to be stored somewhere. */
class ExportFile(val name: String, val format: ExportFormat, val content: ByteArray)
