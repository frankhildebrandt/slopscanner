package io.hildebrandt.slopscanner.recognition

/** Both apps install the same model. Keep the name of the verified file across app updates. */
const val MODEL_FILE_NAME = "gemma-4-E2B-it.litertlm"
private const val REVISION = "c6a1202a829ddd234650c1adaebfa7215c935c8b"
const val MODEL_URL = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/$REVISION/$MODEL_FILE_NAME"
const val MODEL_SHA256 = "3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415"

/** The prompt, its input and the complete answer share this many tokens. */
const val MODEL_CONTEXT_TOKENS = 4096

/** The system may not know the total yet, especially after resuming an interrupted transfer. */
fun modelProgress(received: Long, total: Long): Double =
    if (total > 0) (received.toDouble() / total).coerceIn(0.0, 1.0) else 0.0
