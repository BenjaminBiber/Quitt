package io.github.benjaminbiber.quitt.core.loan

/** Wer wem etwas geliehen hat. Wird als Name gespeichert: Namen nicht ändern. */
public enum class LoanDirection {
    /** Ich habe der Person etwas geliehen, sie gibt es mir zurück. */
    LENT,

    /** Die Person hat mir etwas geliehen, ich gebe es ihr zurück. */
    BORROWED,
}
