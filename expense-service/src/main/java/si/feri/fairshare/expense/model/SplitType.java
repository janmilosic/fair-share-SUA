package si.feri.fairshare.expense.model;

/** Način delitve stroška. */
public enum SplitType {
    /** Znesek se razdeli enakomerno med udeležence. */
    EQUAL,
    /** Vsak udeleženec ima svoj znesek (vsota mora biti enaka celotnemu znesku). */
    CUSTOM
}
